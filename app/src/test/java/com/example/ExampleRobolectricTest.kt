package com.example

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GlassNoteDatabase
import com.example.data.local.WidgetPreferencesStore
import com.example.data.repository.HabitRepository
import com.example.data.repository.TaskRepository
import com.example.model.CalendarMarkStyle
import com.example.model.GlassThemePreset
import com.example.model.StrikeoutStyle
import com.example.model.TaskTag
import com.example.model.WidgetCornerStyle
import com.example.ui.celebration.CelebrationOverlayActivity
import com.example.ui.components.CelebrationEvent
import com.example.ui.components.buildMotivationalWinCopy
import com.example.ui.quickadd.QuickAddActivity
import com.example.reminder.HabitReminderScheduler
import com.example.util.HabitDateUtils
import com.example.util.LauncherIconManager
import com.example.util.SoundEffectPlayer
import com.example.util.StrikeoutHaptics
import com.example.widget.GlassNoteHabitWidgetReceiver
import java.util.Calendar
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: GlassNoteDatabase
    private lateinit var repository: TaskRepository
    private var syncCount = 0

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, GlassNoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        syncCount = 0
        repository = TaskRepository(
            appContext = context,
            taskDao = database.todoTaskDao(),
            preferencesStore = WidgetPreferencesStore(context),
            onWidgetSyncRequested = { syncCount++ },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app name matches GlassSpace`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("GlassSpace", appName)
    }

    @Test
    fun `adding, editing, toggling, and clearing tasks syncs widget`() = runTest {
        assertFalse(repository.addTask("   "))
        assertTrue(repository.addTask("Buy espresso beans"))
        assertTrue(repository.addTask("Review design spec"))

        val tasks = repository.getAllTasksOnce()
        assertEquals(2, tasks.size)
        assertEquals(2, syncCount)

        val targetId = tasks.first().id
        assertTrue(repository.updateTask(targetId, "Buy dark roast beans", true))
        val afterEdit = repository.getTaskById(targetId)
        assertEquals("Buy dark roast beans", afterEdit?.title)
        assertTrue(afterEdit?.isCompleted == true)

        repository.toggleTask(targetId)
        assertFalse(repository.getTaskById(targetId)?.isCompleted == true)

        repository.toggleTask(targetId)
        repository.clearCompletedTasks()
        val afterClear = repository.getAllTasksOnce()
        assertEquals(1, afterClear.size)
        assertEquals(6, syncCount)
    }

    @Test
    fun `task category tags persist, update inline, and resolve defaults safely`() = runTest {
        assertTrue(repository.addTask("Pay tuition", TaskTag.FINANCE))
        assertTrue(repository.addTask("Ship release", TaskTag.WORK))
        assertTrue(repository.addTask("General note"))

        val tasks = repository.getAllTasksOnce()
        assertEquals(3, tasks.size)
        assertEquals(TaskTag.FINANCE, tasks.first { it.title == "Pay tuition" }.tag)
        assertEquals(TaskTag.WORK, tasks.first { it.title == "Ship release" }.tag)
        assertEquals(TaskTag.NONE, tasks.first { it.title == "General note" }.tag)

        val workId = tasks.first { it.title == "Ship release" }.id
        repository.updateTaskTag(workId, TaskTag.URGENT)
        assertEquals(TaskTag.URGENT, repository.getTaskById(workId)?.tag)

        assertTrue(repository.updateTask(workId, "Ship release ASAP", false, TaskTag.PERSONAL))
        val updated = repository.getTaskById(workId)
        assertEquals("Ship release ASAP", updated?.title)
        assertEquals(TaskTag.PERSONAL, updated?.tag)
        assertEquals(TaskTag.NONE, TaskTag.fromId("unknown_tag_id"))
        assertEquals(5, syncCount)
    }

    @Test
    fun `database migration 1 to 2 preserves tasks with default none tag`() {
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `todo_tasks` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `title` TEXT NOT NULL,
                            `isCompleted` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val db = helper.writableDatabase
        db.execSQL("INSERT INTO todo_tasks (id, title, isCompleted, createdAt) VALUES (1, 'Legacy note', 0, 1000)")
        GlassNoteDatabase.MIGRATION_1_2.migrate(db)

        db.query("SELECT title, tagId FROM todo_tasks WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Legacy note", cursor.getString(0))
            assertEquals(TaskTag.NONE.id, cursor.getString(1))
        }
        helper.close()
    }

    @Test
    fun `theme selection and widget minimize toggle persist and sync`() = runTest {
        repository.setTheme(GlassThemePreset.CRIMSON_EMBER)
        val prefsAfterTheme = repository.getPreferencesOnce()
        assertEquals(GlassThemePreset.CRIMSON_EMBER, prefsAfterTheme.themePreset)

        val firstMinimize = repository.toggleWidgetMinimized()
        assertTrue(firstMinimize)
        assertTrue(repository.getPreferencesOnce().isWidgetMinimized)

        val secondMinimize = repository.toggleWidgetMinimized()
        assertFalse(secondMinimize)
        assertFalse(repository.getPreferencesOnce().isWidgetMinimized)
        assertEquals(3, syncCount)
    }

    @Test
    fun `customize preferences persist transparency, edge sharpness, and strikeout styles`() = runTest {
        repository.setWidgetTransparency(80)
        repository.setMinimizedCornerStyle(WidgetCornerStyle.SHARP)
        repository.setExpandedCornerStyle(WidgetCornerStyle.SOFT)
        repository.setStrikeoutStyle(StrikeoutStyle.SQUIGGLY)

        val prefs = repository.getPreferencesOnce()
        assertEquals(80, prefs.widgetTransparency)
        assertEquals(WidgetCornerStyle.SHARP, prefs.minimizedCornerStyle)
        assertEquals(WidgetCornerStyle.SOFT, prefs.expandedCornerStyle)
        assertEquals(StrikeoutStyle.SQUIGGLY, prefs.strikeoutStyle)

        repository.setWidgetTransparency(100)
        repository.setStrikeoutStyle(StrikeoutStyle.ZIGZAG)
        val updated = repository.getPreferencesOnce()
        assertEquals(100, updated.widgetTransparency)
        assertEquals(StrikeoutStyle.ZIGZAG, updated.strikeoutStyle)
        assertEquals(6, syncCount)
    }

    @Test
    fun `launcher icon manager enables target alias and disables others`() {
        LauncherIconManager.applyThemeIcon(context, GlassThemePreset.SKY_FROST)
        val pm = context.packageManager
        val skyState = pm.getComponentEnabledSetting(
            ComponentName(context.packageName, GlassThemePreset.SKY_FROST.launcherAliasClassName)
        )
        val amberState = pm.getComponentEnabledSetting(
            ComponentName(context.packageName, GlassThemePreset.AMBER_STICKY.launcherAliasClassName)
        )
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, skyState)
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, amberState)
    }

    @Test
    fun `quick add activity launches cleanly in add and edit modes`() {
        ActivityScenario.launch(QuickAddActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }

        val editIntent = Intent(context, QuickAddActivity::class.java).apply {
            putExtra(QuickAddActivity.EXTRA_TASK_ID, 42L)
        }
        ActivityScenario.launch<QuickAddActivity>(editIntent).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun `completion celebration toggle persists and completeTask stays idempotent`() = runTest {
        assertTrue(repository.getPreferencesOnce().completionCelebrationEnabled)

        repository.setCompletionCelebrationEnabled(false)
        assertFalse(repository.getPreferencesOnce().completionCelebrationEnabled)
        assertEquals(1, syncCount)

        repository.setCompletionCelebrationEnabled(true)
        assertTrue(repository.getPreferencesOnce().completionCelebrationEnabled)
        assertEquals(2, syncCount)

        assertTrue(repository.addTask("College fees payment", TaskTag.FINANCE))
        val taskId = repository.getAllTasksOnce().first().id
        val completed = repository.completeTask(taskId)
        assertTrue(completed?.isCompleted == true)
        assertTrue(repository.getTaskById(taskId)?.isCompleted == true)
        assertEquals(4, syncCount)

        // Calling completeTask on an already-completed task leaves it completed without redundant sync
        val alreadyDone = repository.completeTask(taskId)
        assertTrue(alreadyDone?.isCompleted == true)
        assertEquals(4, syncCount)
    }

    @Test
    fun `motivational win copy reflects remaining tasks and all-clear state and overlay launches`() {
        val partialWin = buildMotivationalWinCopy(
            CelebrationEvent(
                eventId = 101L,
                taskTitle = "College fees payment",
                tag = TaskTag.FINANCE,
                remainingActiveCount = 2,
            )
        )
        assertFalse(partialWin.allClear)
        assertTrue(partialWin.message.contains("College fees payment"))
        assertTrue(partialWin.message.contains("2"))

        val finalWin = buildMotivationalWinCopy(
            CelebrationEvent(
                eventId = 102L,
                taskTitle = "College fees payment",
                tag = TaskTag.FINANCE,
                remainingActiveCount = 0,
            )
        )
        assertTrue(finalWin.allClear)
        assertTrue(finalWin.message.contains("College fees payment"))

        val overlayIntent = Intent(context, CelebrationOverlayActivity::class.java).apply {
            putExtra(CelebrationOverlayActivity.EXTRA_TASK_ID, 42L)
        }
        ActivityScenario.launch<CelebrationOverlayActivity>(overlayIntent).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun `strikeout vibration preference persists and haptics trigger safely`() = runTest {
        assertTrue(repository.getPreferencesOnce().strikeoutVibrationEnabled)

        repository.setStrikeoutVibrationEnabled(false)
        assertFalse(repository.getPreferencesOnce().strikeoutVibrationEnabled)

        repository.setStrikeoutVibrationEnabled(true)
        assertTrue(repository.getPreferencesOnce().strikeoutVibrationEnabled)

        StrikeoutHaptics.playStrikeoutFeel(context)
    }

    @Test
    fun `completion sound preference persists mute state and sound player runs safely`() = runTest {
        assertTrue(repository.getPreferencesOnce().completionSoundEnabled)

        repository.setCompletionSoundEnabled(false)
        assertFalse(repository.getPreferencesOnce().completionSoundEnabled)

        repository.setCompletionSoundEnabled(true)
        assertTrue(repository.getPreferencesOnce().completionSoundEnabled)

        SoundEffectPlayer.playCheckOffChime(context)
        SoundEffectPlayer.playUncheckTap(context)
    }

    @Test
    fun `light mode preference syncs widget and resolves light mode resources and colors`() = runTest {
        assertFalse(repository.getPreferencesOnce().isLightMode)

        repository.setLightMode(true)
        assertTrue(repository.getPreferencesOnce().isLightMode)
        assertEquals(1, syncCount)

        repository.setLightMode(false)
        assertFalse(repository.getPreferencesOnce().isLightMode)
        assertEquals(2, syncCount)

        assertNotEquals(
            GlassThemePreset.widgetFillRes(WidgetCornerStyle.ROUND, 20, isLightMode = false),
            GlassThemePreset.widgetFillRes(WidgetCornerStyle.ROUND, 20, isLightMode = true),
        )
        assertNotEquals(
            GlassThemePreset.widgetItemRes(WidgetCornerStyle.CRISP, isLightMode = false),
            GlassThemePreset.widgetItemRes(WidgetCornerStyle.CRISP, isLightMode = true),
        )
        assertNotEquals(
            GlassThemePreset.widgetAddBarRes(WidgetCornerStyle.SOFT, isLightMode = false),
            GlassThemePreset.widgetAddBarRes(WidgetCornerStyle.SOFT, isLightMode = true),
        )
        assertNotEquals(
            GlassThemePreset.widgetIconPillRes(isLightMode = false),
            GlassThemePreset.widgetIconPillRes(isLightMode = true),
        )
        assertNotEquals(
            GlassThemePreset.AMBER_STICKY.accentColor(isLightMode = false),
            GlassThemePreset.AMBER_STICKY.accentColor(isLightMode = true),
        )
        assertNotEquals(
            TaskTag.WORK.displayColor(isLightMode = false),
            TaskTag.WORK.displayColor(isLightMode = true),
        )
    }

    @Test
    fun `main activity launches cleanly and continuous transparency values clamp and persist`() = runTest {
        repository.setWidgetTransparency(43)
        assertEquals(43, repository.getPreferencesOnce().widgetTransparency)

        repository.setWidgetTransparency(150)
        assertEquals(100, repository.getPreferencesOnce().widgetTransparency)

        repository.setWidgetTransparency(-12)
        assertEquals(0, repository.getPreferencesOnce().widgetTransparency)

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun `database migration 2 to 3 preserves tasks and creates habit tables`() {
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `todo_tasks` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `title` TEXT NOT NULL,
                            `isCompleted` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL,
                            `tagId` TEXT NOT NULL DEFAULT 'none'
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val db = helper.writableDatabase
        db.execSQL("INSERT INTO todo_tasks (id, title, isCompleted, createdAt, tagId) VALUES (1, 'Keep me', 0, 1000, 'work')")
        GlassNoteDatabase.MIGRATION_2_3.migrate(db)

        db.query("SELECT title, tagId FROM todo_tasks WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Keep me", cursor.getString(0))
            assertEquals("work", cursor.getString(1))
        }
        db.execSQL("INSERT INTO habits (id, title, createdAt) VALUES (10, 'Drink water', 2000)")
        db.execSQL("INSERT INTO habit_logs (habitId, dateKey, completedAt) VALUES (10, 20261219, 3000)")
        db.query("SELECT COUNT(*) FROM habit_logs WHERE habitId = 10").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        helper.close()
    }

    @Test
    fun `habit repository supports CRUD, daily toggling, calendar mark styles, and cascade delete`() = runTest {
        var habitSyncs = 0
        val habitRepository = HabitRepository(
            appContext = context,
            habitDao = database.habitDao(),
            preferencesStore = WidgetPreferencesStore(context),
            onHabitWidgetSyncRequested = { habitSyncs++ },
        )

        assertFalse(habitRepository.addHabit("   "))
        assertTrue(habitRepository.addHabit("Read 20 pages"))
        val habit = habitRepository.getAllHabitsOnce().first()
        assertEquals("Read 20 pages", habit.title)
        assertEquals(1, habitSyncs)

        val today = HabitDateUtils.todayDateKey()
        assertTrue(habitRepository.toggleHabitForDate(habit.id, today))
        assertTrue(habitRepository.isHabitCompletedForDate(habit.id, today))
        assertEquals(2, habitSyncs)

        assertFalse(habitRepository.toggleHabitForDate(habit.id, today))
        assertFalse(habitRepository.isHabitCompletedForDate(habit.id, today))
        assertEquals(3, habitSyncs)

        assertTrue(habitRepository.updateHabitTitle(habit.id, "Read 30 pages"))
        assertEquals("Read 30 pages", habitRepository.getHabitById(habit.id)?.title)
        assertEquals(4, habitSyncs)

        assertEquals(CalendarMarkStyle.GREEN_FILL, habitRepository.getPreferencesOnce().calendarMarkStyle)
        habitRepository.setCalendarMarkStyle(CalendarMarkStyle.CROSSED_OUT)
        assertEquals(CalendarMarkStyle.CROSSED_OUT, habitRepository.getPreferencesOnce().calendarMarkStyle)
        habitRepository.setCalendarMarkStyle(CalendarMarkStyle.BOTH)
        assertEquals(CalendarMarkStyle.BOTH, habitRepository.getPreferencesOnce().calendarMarkStyle)
        assertEquals(CalendarMarkStyle.GREEN_FILL, CalendarMarkStyle.fromId("unknown_style"))

        assertTrue(habitRepository.toggleHabitWidgetMinimized())
        assertTrue(habitRepository.getPreferencesOnce().isHabitWidgetMinimized)

        habitRepository.toggleHabitForDate(habit.id, today)
        habitRepository.deleteHabit(habit.id)
        assertTrue(habitRepository.getAllHabitsOnce().isEmpty())
        assertTrue(habitRepository.getAllLogsOnce().isEmpty())
    }

    @Test
    fun `habit date utilities compute streaks, monthly totals, and month shifts accurately`() {
        val today = 20261219
        val completed = setOf(
            20261219,
            20261218,
            20261217,
            20261210,
            20261130,
        )
        assertEquals(3, HabitDateUtils.currentStreak(completed, today))
        assertEquals(4, HabitDateUtils.monthlyCompletionCount(completed, 2026, 12))
        assertEquals(1, HabitDateUtils.monthlyCompletionCount(completed, 2026, 11))
        assertEquals(2027 to 1, HabitDateUtils.shiftMonth(2026, 12, 1))
        assertEquals(2025 to 12, HabitDateUtils.shiftMonth(2026, 1, -1))
        assertEquals(2026, HabitDateUtils.yearOf(today))
        assertEquals(12, HabitDateUtils.monthOf(today))
        assertEquals(19, HabitDateUtils.dayOf(today))

        // Streak remains active if yesterday is completed even before today is checked off
        val yesterdayOnly = setOf(20261218, 20261217)
        assertEquals(2, HabitDateUtils.currentStreak(yesterdayOnly, today))
    }

    @Test
    fun `habit widget receiver is registered and habit activities launch cleanly`() {
        val receiverInfo = context.packageManager.getReceiverInfo(
            ComponentName(context, GlassNoteHabitWidgetReceiver::class.java),
            PackageManager.GET_META_DATA,
        )
        val tasksReceiverInfo = context.packageManager.getReceiverInfo(
            ComponentName(context, com.example.widget.GlassNoteWidgetReceiver::class.java),
            PackageManager.GET_META_DATA,
        )
        assertTrue(tasksReceiverInfo.exported)
        assertTrue(tasksReceiverInfo.metaData?.containsKey("android.appwidget.provider") == true)

        assertTrue(receiverInfo.exported)
        assertTrue(receiverInfo.metaData?.containsKey("android.appwidget.provider") == true)

        val quickAddHabitIntent = Intent(context, QuickAddActivity::class.java).apply {
            putExtra(QuickAddActivity.EXTRA_IS_HABIT, true)
        }
        ActivityScenario.launch<QuickAddActivity>(quickAddHabitIntent).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }

        val habitsTabIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_START_TAB, MainActivity.TAB_HABITS)
            putExtra(MainActivity.EXTRA_SELECT_HABIT_ID, 7L)
        }
        ActivityScenario.launch<MainActivity>(habitsTabIntent).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun `habit cheer message, idempotent completeHabitForToday, and habit celebration overlay work`() = runTest {
        var habitSyncs = 0
        val habitRepository = HabitRepository(
            appContext = context,
            habitDao = database.habitDao(),
            preferencesStore = WidgetPreferencesStore(context),
            onHabitWidgetSyncRequested = { habitSyncs++ },
        )
        assertTrue(habitRepository.addHabit("Morning run"))
        val habitId = habitRepository.getAllHabitsOnce().first().id

        val first = habitRepository.completeHabitForToday(habitId)
        assertTrue(first?.second == true)
        assertEquals(2, habitSyncs)

        val second = habitRepository.completeHabitForToday(habitId)
        assertFalse(second?.second == true)
        assertEquals(2, habitSyncs)

        val partialCheer = buildMotivationalWinCopy(
            CelebrationEvent(
                eventId = 201L,
                taskTitle = "Morning run",
                tag = TaskTag.NONE,
                remainingActiveCount = 1,
                isHabit = true,
                streakDays = 5,
            )
        )
        assertFalse(partialCheer.allClear)
        assertTrue(partialCheer.message.contains("Morning run"))

        val allDoneCheer = buildMotivationalWinCopy(
            CelebrationEvent(
                eventId = 202L,
                taskTitle = "Morning run",
                tag = TaskTag.NONE,
                remainingActiveCount = 0,
                isHabit = true,
                streakDays = 5,
            )
        )
        assertTrue(allDoneCheer.allClear)
        assertTrue(allDoneCheer.message.contains("5-day streak"))

        val habitOverlayIntent = Intent(context, CelebrationOverlayActivity::class.java).apply {
            putExtra(CelebrationOverlayActivity.EXTRA_IS_HABIT, true)
            putExtra(CelebrationOverlayActivity.EXTRA_HABIT_ID, 12L)
        }
        ActivityScenario.launch<CelebrationOverlayActivity>(habitOverlayIntent).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun `habit celebration toggle is independent from task celebration and habit customize syncs`() = runTest {
        var habitSyncs = 0
        val habitRepository = HabitRepository(
            appContext = context,
            habitDao = database.habitDao(),
            preferencesStore = WidgetPreferencesStore(context),
            onHabitWidgetSyncRequested = { habitSyncs++ },
        )

        assertTrue(repository.getPreferencesOnce().completionCelebrationEnabled)
        assertTrue(habitRepository.getPreferencesOnce().habitCelebrationEnabled)

        repository.setCompletionCelebrationEnabled(false)
        assertFalse(repository.getPreferencesOnce().completionCelebrationEnabled)
        assertTrue(habitRepository.getPreferencesOnce().habitCelebrationEnabled)

        habitRepository.setHabitCelebrationEnabled(false)
        assertFalse(habitRepository.getPreferencesOnce().habitCelebrationEnabled)
        assertEquals(1, habitSyncs)

        repository.setCompletionCelebrationEnabled(true)
        assertTrue(repository.getPreferencesOnce().completionCelebrationEnabled)
        assertFalse(habitRepository.getPreferencesOnce().habitCelebrationEnabled)

        habitRepository.setWidgetTransparency(135)
        assertEquals(100, habitRepository.getPreferencesOnce().widgetTransparency)
        habitRepository.setWidgetTransparency(-5)
        assertEquals(0, habitRepository.getPreferencesOnce().widgetTransparency)
        habitRepository.setStrikeoutStyle(StrikeoutStyle.ZIGZAG)
        assertEquals(StrikeoutStyle.ZIGZAG, habitRepository.getPreferencesOnce().strikeoutStyle)
        assertEquals(4, habitSyncs)
    }

    @Test
    fun `task and habit titles strip control characters and enforce max length`() = runTest {
        val habitRepository = HabitRepository(
            appContext = context,
            habitDao = database.habitDao(),
            preferencesStore = WidgetPreferencesStore(context),
            onHabitWidgetSyncRequested = {},
        )

        val noisyTask = "  Pay\trent\u0000\nnow  " + "x".repeat(TaskRepository.MAX_TITLE_LENGTH + 50)
        assertTrue(repository.addTask(noisyTask))
        val savedTask = repository.getAllTasksOnce().first().title
        assertTrue(savedTask.startsWith("Pay rent now "))
        assertEquals(TaskRepository.MAX_TITLE_LENGTH, savedTask.length)
        assertFalse(savedTask.contains('\u0000'))
        assertFalse(savedTask.contains('\n'))

        val noisyHabit = "  Stretch\u0007\rdaily   " + "y".repeat(TaskRepository.MAX_TITLE_LENGTH + 30)
        assertTrue(habitRepository.addHabit(noisyHabit))
        val savedHabit = habitRepository.getAllHabitsOnce().first().title
        assertTrue(savedHabit.startsWith("Stretch daily "))
        assertEquals(TaskRepository.MAX_TITLE_LENGTH, savedHabit.length)
        assertFalse(savedHabit.contains('\u0007'))
        assertFalse(savedHabit.contains('\r'))
    }

    @Test
    fun `database migration 3 to 4 preserves existing habits with disabled reminders`() {
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `habits` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `title` TEXT NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        val db = helper.writableDatabase
        db.execSQL("INSERT INTO habits (id, title, createdAt) VALUES (5, 'Evening run', 1000)")
        GlassNoteDatabase.MIGRATION_3_4.migrate(db)

        db.query("SELECT title, reminderEnabled, reminderHour, reminderMinute FROM habits WHERE id = 5").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Evening run", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
            assertTrue(cursor.isNull(2))
            assertTrue(cursor.isNull(3))
        }
        helper.close()
    }

    @Test
    fun `habit reminder scheduler picks today when future, tomorrow when past, and honors forceTomorrow`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 27, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMillis = nowCal.timeInMillis

        // 18:00 today is in the future
        val todayTrigger = HabitReminderScheduler.computeNextTriggerMillis(18, 0, nowMillis)
        val todayResult = Calendar.getInstance().apply { timeInMillis = todayTrigger }
        assertEquals(27, todayResult.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, todayResult.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, todayResult.get(Calendar.MINUTE))

        // 07:30 today already passed -> tomorrow
        val tomorrowTrigger = HabitReminderScheduler.computeNextTriggerMillis(7, 30, nowMillis)
        val tomorrowResult = Calendar.getInstance().apply { timeInMillis = tomorrowTrigger }
        assertEquals(28, tomorrowResult.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, tomorrowResult.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, tomorrowResult.get(Calendar.MINUTE))

        // forceTomorrow pushes even a future time to the next day
        val forcedTrigger = HabitReminderScheduler.computeNextTriggerMillis(18, 0, nowMillis, forceTomorrow = true)
        val forcedResult = Calendar.getInstance().apply { timeInMillis = forcedTrigger }
        assertEquals(28, forcedResult.get(Calendar.DAY_OF_MONTH))
        assertEquals(18, forcedResult.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun `habit repository manages reminders on create, update, complete, and delete`() = runTest {
        val scheduled = mutableListOf<Triple<Long, Int?, Int?>>()
        val cancelled = mutableListOf<Long>()
        val dismissed = mutableListOf<Long>()
        val habitRepository = HabitRepository(
            appContext = context,
            habitDao = database.habitDao(),
            preferencesStore = WidgetPreferencesStore(context),
            onHabitWidgetSyncRequested = {},
            onReminderChanged = { _, habit ->
                if (habit.reminderEnabled) {
                    scheduled.add(Triple(habit.id, habit.reminderHour, habit.reminderMinute))
                } else {
                    cancelled.add(habit.id)
                }
            },
            onReminderCancelled = { _, id -> cancelled.add(id) },
            onNotificationDismissed = { _, id -> dismissed.add(id) },
        )

        assertTrue(habitRepository.addHabit("Go running", reminderEnabled = true, reminderHour = 18, reminderMinute = 0))
        val habit = habitRepository.getAllHabitsOnce().first()
        assertTrue(habit.reminderEnabled)
        assertEquals(18, habit.reminderHour)
        assertEquals(0, habit.reminderMinute)
        assertEquals(1, scheduled.size)
        assertEquals(Triple(habit.id, 18, 0), scheduled.first())

        assertEquals(1, habitRepository.getHabitsWithReminders().size)

        habitRepository.setHabitReminder(habit.id, enabled = true, hour = 19, minute = 30)
        val updated = habitRepository.getHabitById(habit.id)
        assertEquals(19, updated?.reminderHour)
        assertEquals(30, updated?.reminderMinute)
        assertEquals(2, scheduled.size)

        habitRepository.completeHabitForToday(habit.id)
        assertEquals(listOf(habit.id), dismissed)

        habitRepository.setHabitReminder(habit.id, enabled = false, hour = 19, minute = 30)
        assertTrue(habitRepository.getHabitsWithReminders().isEmpty())
        assertTrue(cancelled.contains(habit.id))

        habitRepository.deleteHabit(habit.id)
        assertEquals(2, cancelled.count { it == habit.id })
    }

    @Test
    fun `atomic updates return false for missing rows and restoreTask preserves task metadata`() = runTest {
        assertFalse(repository.updateTask(999L, "Ghost task", false, TaskTag.WORK))
        assertFalse(repository.updateTaskTag(999L, TaskTag.URGENT))
        assertEquals(null, repository.toggleTask(999L))
        assertFalse(repository.deleteTask(999L))

        assertTrue(repository.addTask("Write docs", TaskTag.WORK))
        val original = repository.getAllTasksOnce().first()
        assertEquals(true, repository.toggleTask(original.id))
        assertEquals(false, repository.toggleTask(original.id))
        assertTrue(repository.deleteTask(original.id))
        assertTrue(repository.getAllTasksOnce().isEmpty())

        assertTrue(repository.restoreTask(original))
        val restored = repository.getAllTasksOnce().first()
        assertEquals("Write docs", restored.title)
        assertEquals(TaskTag.WORK, restored.tag)
        assertEquals(original.createdAt, restored.createdAt)

        val habitRepository = HabitRepository(
            appContext = context,
            habitDao = database.habitDao(),
            preferencesStore = WidgetPreferencesStore(context),
            onHabitWidgetSyncRequested = {},
        )
        assertFalse(habitRepository.updateHabitTitle(999L, "Ghost habit"))
        assertFalse(habitRepository.setHabitReminder(999L, true, 9, 0))
        assertFalse(habitRepository.deleteHabit(999L))
    }

    @Test
    fun `midnight rollover helper computes exact delay across standard and DST days`() {
        val tz = java.util.TimeZone.getTimeZone("America/New_York")
        // 2026-12-27 23:55:00 EST -> 5 min + 1s buffer
        val lateNight = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 27, 23, 55, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals(
            5L * 60L * 1000L + 1_000L,
            HabitDateUtils.millisUntilNextLocalMidnight(lateNight.timeInMillis, tz, bufferMillis = 1_000L),
        )

        // Verify midnight transitions date key properly
        val nextInstant = lateNight.timeInMillis + HabitDateUtils.millisUntilNextLocalMidnight(lateNight.timeInMillis, tz, bufferMillis = 1_000L)
        assertEquals(20261227, HabitDateUtils.todayDateKey(lateNight.timeInMillis, tz))
        assertEquals(20261228, HabitDateUtils.todayDateKey(nextInstant, tz))

        // DST fall-back day (25-hour day in New York: Nov 1, 2026)
        val dstStart = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dstDelay = HabitDateUtils.millisUntilNextLocalMidnight(dstStart.timeInMillis, tz, bufferMillis = 0L)
        assertEquals(25L * 60L * 60L * 1000L, dstDelay)
    }

    @Test
    fun `manifest disables backup, sets singleTop on MainActivity, registers midnight receiver, and secures BootCompletedReceiver`() {
        val appInfo = context.packageManager.getApplicationInfo(context.packageName, 0)
        assertEquals(0, appInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)

        val mainInfo = context.packageManager.getActivityInfo(
            ComponentName(context, MainActivity::class.java),
            0,
        )
        assertEquals(android.content.pm.ActivityInfo.LAUNCH_SINGLE_TOP, mainInfo.launchMode)

        val quickAddInfo = context.packageManager.getActivityInfo(
            ComponentName(context, QuickAddActivity::class.java),
            0,
        )
        assertEquals(0, quickAddInfo.flags and android.content.pm.ActivityInfo.FLAG_NO_HISTORY)

        val bootInfo = context.packageManager.getReceiverInfo(
            ComponentName(context, com.example.reminder.BootCompletedReceiver::class.java),
            0,
        )
        assertFalse(bootInfo.exported)

        val midnightInfo = context.packageManager.getReceiverInfo(
            ComponentName(context, com.example.widget.HabitWidgetMidnightReceiver::class.java),
            0,
        )
        assertFalse(midnightInfo.exported)
    }

    @Test
    fun `launcher icon manager treats default state as enabled only for Amber Sticky`() {
        val pm = context.packageManager
        assertTrue(LauncherIconManager.isEffectivelyEnabled(pm, context.packageName, GlassThemePreset.AMBER_STICKY))
        assertFalse(LauncherIconManager.isEffectivelyEnabled(pm, context.packageName, GlassThemePreset.CRIMSON_EMBER))
    }

    @Test
    fun `celebration overlay infers habit mode from habitId even when isHabit flag is omitted`() {
        val intent = Intent(context, CelebrationOverlayActivity::class.java).apply {
            putExtra(CelebrationOverlayActivity.EXTRA_HABIT_ID, 77L)
        }
        ActivityScenario.launch<CelebrationOverlayActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
            }
        }
    }

    @Test
    fun `habit reminder ringtone derives distinct channel ids, handles silent, and builds system picker intent`() = runTest {
        assertEquals(HabitReminderScheduler.CHANNEL_ID, HabitReminderScheduler.channelIdForRingtone(null))
        assertEquals(HabitReminderScheduler.CHANNEL_ID, HabitReminderScheduler.channelIdForRingtone(""))
        val silentChannelId = HabitReminderScheduler.channelIdForRingtone(HabitReminderScheduler.SILENT_RINGTONE_URI)
        val customUri = "content://media/internal/audio/media/42"
        val customChannelId = HabitReminderScheduler.channelIdForRingtone(customUri)
        assertTrue(silentChannelId != HabitReminderScheduler.CHANNEL_ID)
        assertTrue(customChannelId != HabitReminderScheduler.CHANNEL_ID)
        assertTrue(customChannelId != silentChannelId)

        assertEquals(
            null,
            HabitReminderScheduler.resolveAlarmUri(context, HabitReminderScheduler.SILENT_RINGTONE_URI),
        )
        assertEquals(
            customUri,
            HabitReminderScheduler.resolveAlarmUri(context, customUri)?.toString(),
        )
        assertEquals(
            context.getString(R.string.habit_reminder_ringtone_silent),
            HabitReminderScheduler.resolveRingtoneTitle(context, HabitReminderScheduler.SILENT_RINGTONE_URI),
        )

        val pickerIntent = HabitReminderScheduler.buildRingtonePickerIntent(context, customUri)
        assertEquals(android.media.RingtoneManager.ACTION_RINGTONE_PICKER, pickerIntent.action)
        assertEquals(
            android.media.RingtoneManager.TYPE_ALARM,
            pickerIntent.getIntExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, -1),
        )
        assertTrue(pickerIntent.getBooleanExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, false))
        assertTrue(pickerIntent.getBooleanExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false))

        val store = WidgetPreferencesStore(context)
        store.setReminderRingtoneUri(customUri)
        assertEquals(customUri, store.getPreferencesOnce().reminderRingtoneUri)
        store.setReminderRingtoneUri(HabitReminderScheduler.SILENT_RINGTONE_URI)
        assertEquals(
            HabitReminderScheduler.SILENT_RINGTONE_URI,
            store.getPreferencesOnce().reminderRingtoneUri,
        )
        store.setReminderRingtoneUri(null)
        assertEquals(null, store.getPreferencesOnce().reminderRingtoneUri)
    }

    @Test
    fun `classic ui preference defaults to false, persists across store, and syncs widgets`() = runTest {
        assertFalse(repository.getPreferencesOnce().useClassicUi)

        repository.setUseClassicUi(true)
        assertTrue(repository.getPreferencesOnce().useClassicUi)
        assertEquals(1, syncCount)

        val freshStore = WidgetPreferencesStore(context)
        assertTrue(freshStore.getPreferencesOnce().useClassicUi)

        var habitSyncs = 0
        val habitRepository = HabitRepository(
            appContext = context,
            habitDao = database.habitDao(),
            preferencesStore = freshStore,
            onHabitWidgetSyncRequested = { habitSyncs++ },
        )
        habitRepository.setUseClassicUi(false)
        assertFalse(repository.getPreferencesOnce().useClassicUi)
        assertEquals(1, habitSyncs)
    }
}
