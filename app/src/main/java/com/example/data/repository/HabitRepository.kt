package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.data.local.GlassNoteDatabase
import com.example.data.local.HabitDao
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.WidgetPreferences
import com.example.data.local.WidgetPreferencesStore
import com.example.model.CalendarMarkStyle
import com.example.model.StrikeoutStyle
import com.example.reminder.HabitReminderScheduler
import com.example.util.HabitDateUtils
import com.example.widget.GlassNoteHabitWidget
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

class HabitRepository(
    private val appContext: Context,
    private val habitDao: HabitDao,
    private val preferencesStore: WidgetPreferencesStore,
    private val onHabitWidgetSyncRequested: suspend (Context) -> Unit = { ctx ->
        syncAllHabitWidgets(ctx)
        runCatching { TaskRepository.syncAllTaskWidgets(ctx) }
            .onFailure { Log.w(TAG, "Failed to sync task widgets from HabitRepository", it) }
    },
    private val onReminderChanged: (Context, HabitEntity) -> Unit = { ctx, habit ->
        HabitReminderScheduler.syncHabitReminder(ctx, habit)
    },
    private val onReminderCancelled: (Context, Long) -> Unit = { ctx, habitId ->
        HabitReminderScheduler.cancelReminder(ctx, habitId)
    },
    private val onNotificationDismissed: (Context, Long) -> Unit = { ctx, habitId ->
        HabitReminderScheduler.dismissNotification(ctx, habitId)
    },
) {
    private val syncMutex = Mutex()
    private val syncDirty = AtomicBoolean(false)

    val habitsFlow: Flow<List<HabitEntity>> = habitDao.observeAllHabits()
    val logsFlow: Flow<List<HabitLogEntity>> = habitDao.observeAllLogs()
    val preferencesFlow: Flow<WidgetPreferences> = preferencesStore.preferencesFlow

    suspend fun getAllHabitsOnce(): List<HabitEntity> = habitDao.getAllHabitsOnce()

    suspend fun getHabitsWithReminders(): List<HabitEntity> = habitDao.getHabitsWithReminders()

    suspend fun getAllLogsOnce(): List<HabitLogEntity> = habitDao.getAllLogsOnce()

    suspend fun getHabitById(habitId: Long): HabitEntity? = habitDao.getHabitById(habitId)

    suspend fun getPreferencesOnce(): WidgetPreferences = preferencesStore.getPreferencesOnce()

    suspend fun addHabit(
        rawTitle: String,
        reminderEnabled: Boolean = false,
        reminderHour: Int? = null,
        reminderMinute: Int? = null,
    ): Boolean {
        val trimmed = TaskRepository.sanitizeTitle(rawTitle)
        if (trimmed.isEmpty()) return false
        val safeHour = reminderHour?.coerceIn(0, 23)
        val safeMinute = reminderMinute?.coerceIn(0, 59)
        val hasValidTime = reminderEnabled && safeHour != null && safeMinute != null
        val newEntity = HabitEntity(
            title = trimmed,
            reminderEnabled = hasValidTime,
            reminderHour = if (hasValidTime) safeHour else null,
            reminderMinute = if (hasValidTime) safeMinute else null,
        )
        val newId = habitDao.insertHabit(newEntity)
        if (hasValidTime) {
            onReminderChanged(appContext, newEntity.copy(id = newId))
        }
        syncWidgets()
        return true
    }

    suspend fun updateHabitTitle(habitId: Long, rawTitle: String): Boolean {
        val trimmed = TaskRepository.sanitizeTitle(rawTitle)
        if (trimmed.isEmpty()) return false
        val updatedRows = habitDao.updateHabitTitle(habitId, trimmed)
        if (updatedRows == 0) return false
        syncWidgets()
        return true
    }

    suspend fun setHabitReminder(
        habitId: Long,
        enabled: Boolean,
        hour: Int?,
        minute: Int?,
    ): Boolean {
        val safeHour = hour?.coerceIn(0, 23)
        val safeMinute = minute?.coerceIn(0, 59)
        val active = enabled && safeHour != null && safeMinute != null
        val updatedRows = habitDao.updateHabitReminder(
            habitId = habitId,
            enabled = active,
            hour = safeHour,
            minute = safeMinute,
        )
        if (updatedRows == 0) {
            onReminderCancelled(appContext, habitId)
            return false
        }
        val updated = habitDao.getHabitById(habitId)
        if (updated != null) {
            onReminderChanged(appContext, updated)
        } else {
            onReminderCancelled(appContext, habitId)
        }
        return true
    }

    suspend fun deleteHabit(habitId: Long): Boolean {
        onReminderCancelled(appContext, habitId)
        val deletedRows = habitDao.deleteHabitById(habitId)
        if (deletedRows == 0) return false
        syncWidgets()
        return true
    }

    /** Atomically toggles completion for [dateKey] (YYYYMMDD). Returns `true` if now completed. */
    suspend fun toggleHabitForDate(
        habitId: Long,
        dateKey: Int = HabitDateUtils.todayDateKey(),
    ): Boolean {
        val nowCompleted = habitDao.toggleLogAtomic(habitId, dateKey)
        if (nowCompleted && dateKey == HabitDateUtils.todayDateKey()) {
            onNotificationDismissed(appContext, habitId)
        }
        syncWidgets()
        return nowCompleted
    }

    /** Atomically marks [habitId] completed for today. Returns pair of (habit, wasNewlyCompleted), or null if not found. */
    suspend fun completeHabitForToday(habitId: Long): Pair<HabitEntity, Boolean>? {
        val habit = habitDao.getHabitById(habitId) ?: return null
        val today = HabitDateUtils.todayDateKey()
        val newlyCompleted = habitDao.completeLogIfAbsent(habitId, today)
        onNotificationDismissed(appContext, habitId)
        if (newlyCompleted) {
            syncWidgets()
        }
        return habit to newlyCompleted
    }

    suspend fun isHabitCompletedForDate(
        habitId: Long,
        dateKey: Int = HabitDateUtils.todayDateKey(),
    ): Boolean = habitDao.getLog(habitId, dateKey) != null

    suspend fun setCalendarMarkStyle(style: CalendarMarkStyle) {
        preferencesStore.setCalendarMarkStyle(style)
    }

    suspend fun setWidgetTransparency(percent: Int) {
        preferencesStore.setWidgetTransparency(percent)
        syncWidgets()
    }

    suspend fun setStrikeoutStyle(style: StrikeoutStyle) {
        preferencesStore.setStrikeoutStyle(style)
        syncWidgets()
    }

    suspend fun setHabitCelebrationEnabled(enabled: Boolean) {
        preferencesStore.setHabitCelebrationEnabled(enabled)
        syncWidgets()
    }

    suspend fun setReminderRingtoneUri(uri: String?) {
        preferencesStore.setReminderRingtoneUri(uri)
        HabitReminderScheduler.onRingtoneChanged(appContext, uri)
    }

    suspend fun toggleHabitWidgetMinimized(): Boolean {
        val newState = preferencesStore.toggleHabitWidgetMinimized()
        syncWidgets()
        return newState
    }

    suspend fun setUseClassicUi(useClassic: Boolean) {
        preferencesStore.setUseClassicUi(useClassic)
        syncWidgets()
    }

    private suspend fun syncWidgets() {
        withContext(Dispatchers.IO) {
            syncDirty.set(true)
            if (!syncMutex.tryLock()) return@withContext
            try {
                while (syncDirty.getAndSet(false)) {
                    runCatching { onHabitWidgetSyncRequested(appContext) }
                        .onFailure { Log.w(TAG, "Failed to sync habit widgets", it) }
                }
            } finally {
                syncMutex.unlock()
            }
        }
    }

    companion object {
        private const val TAG = "HabitRepository"

        @Volatile
        private var INSTANCE: HabitRepository? = null

        suspend fun syncAllHabitWidgets(ctx: Context) {
            val widget = GlassNoteHabitWidget()
            val manager = GlanceAppWidgetManager(ctx)
            val glanceIds = manager.getGlanceIds(GlassNoteHabitWidget::class.java)
            for (glanceId in glanceIds) {
                updateAppWidgetState(ctx, glanceId) { prefs ->
                    val currentRev = prefs[GlassNoteHabitWidget.KEY_SYNC_REVISION] ?: 0L
                    prefs[GlassNoteHabitWidget.KEY_SYNC_REVISION] = currentRev + 1L
                }
                widget.update(ctx, glanceId)
            }
        }

        fun getInstance(context: Context): HabitRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val appContext = context.applicationContext
                    val db = GlassNoteDatabase.getInstance(appContext)
                    val prefs = WidgetPreferencesStore(appContext)
                    HabitRepository(
                        appContext = appContext,
                        habitDao = db.habitDao(),
                        preferencesStore = prefs,
                    ).also { INSTANCE = it }
                }
            }
        }
    }
}
