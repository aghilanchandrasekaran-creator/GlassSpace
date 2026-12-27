package com.example.data.repository

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.data.local.GlassNoteDatabase
import com.example.data.local.TodoTaskDao
import com.example.data.local.TodoTaskEntity
import com.example.data.local.WidgetPreferences
import com.example.data.local.WidgetPreferencesStore
import com.example.model.GlassThemePreset
import com.example.model.StrikeoutStyle
import com.example.model.TaskTag
import com.example.model.WidgetCornerStyle
import com.example.widget.GlassNoteWidget
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

class TaskRepository(
    private val appContext: Context,
    private val taskDao: TodoTaskDao,
    private val preferencesStore: WidgetPreferencesStore,
    private val onWidgetSyncRequested: suspend (Context) -> Unit = { ctx ->
        syncAllTaskWidgets(ctx)
        runCatching { HabitRepository.syncAllHabitWidgets(ctx) }
            .onFailure { Log.w(TAG, "Failed to sync habit widgets from TaskRepository", it) }
    },
) {
    private val syncMutex = Mutex()
    private val syncDirty = AtomicBoolean(false)

    val tasksFlow: Flow<List<TodoTaskEntity>> = taskDao.observeAllTasks()
    val preferencesFlow: Flow<WidgetPreferences> = preferencesStore.preferencesFlow

    suspend fun getAllTasksOnce(): List<TodoTaskEntity> = taskDao.getAllTasksOnce()

    suspend fun getTaskById(taskId: Long): TodoTaskEntity? = taskDao.getTaskById(taskId)

    suspend fun getPreferencesOnce(): WidgetPreferences = preferencesStore.getPreferencesOnce()

    suspend fun addTask(rawTitle: String, tag: TaskTag = TaskTag.NONE): Boolean {
        val trimmed = sanitizeTitle(rawTitle)
        if (trimmed.isEmpty()) return false
        taskDao.insertTask(
            TodoTaskEntity(
                title = trimmed,
                tagId = tag.id,
            )
        )
        syncWidgets()
        return true
    }

    suspend fun restoreTask(task: TodoTaskEntity): Boolean {
        val trimmed = sanitizeTitle(task.title)
        if (trimmed.isEmpty()) return false
        taskDao.insertTask(
            TodoTaskEntity(
                title = trimmed,
                isCompleted = task.isCompleted,
                createdAt = task.createdAt,
                tagId = task.tagId,
            )
        )
        syncWidgets()
        return true
    }

    /** Atomically toggles task completion. Returns the new completed state, or null if not found. */
    suspend fun toggleTask(taskId: Long): Boolean? {
        val updatedRows = taskDao.toggleTaskAtomic(taskId)
        if (updatedRows == 0) return null
        val updated = taskDao.getTaskById(taskId)
        syncWidgets()
        return updated?.isCompleted
    }

    suspend fun completeTask(taskId: Long): TodoTaskEntity? {
        val newlyCompleted = taskDao.markTaskCompletedIfActive(taskId) > 0
        val current = taskDao.getTaskById(taskId) ?: return null
        if (newlyCompleted) {
            syncWidgets()
        }
        return current
    }

    suspend fun updateTask(
        taskId: Long,
        rawTitle: String,
        isCompleted: Boolean,
        tag: TaskTag = TaskTag.NONE,
    ): Boolean {
        val trimmed = sanitizeTitle(rawTitle)
        if (trimmed.isEmpty()) return false
        val updatedRows = taskDao.updateTask(taskId, trimmed, isCompleted, tag.id)
        if (updatedRows == 0) return false
        syncWidgets()
        return true
    }

    suspend fun updateTaskTag(taskId: Long, tag: TaskTag): Boolean {
        val updatedRows = taskDao.updateTaskTag(taskId, tag.id)
        if (updatedRows == 0) return false
        syncWidgets()
        return true
    }

    suspend fun deleteTask(taskId: Long): Boolean {
        val deletedRows = taskDao.deleteTaskById(taskId)
        if (deletedRows == 0) return false
        syncWidgets()
        return true
    }

    suspend fun clearCompletedTasks() {
        val deletedRows = taskDao.clearCompletedTasks()
        if (deletedRows > 0) {
            syncWidgets()
        }
    }

    suspend fun setTheme(preset: GlassThemePreset) {
        preferencesStore.setTheme(preset)
        syncWidgets()
    }

    suspend fun toggleWidgetMinimized(): Boolean {
        val newState = preferencesStore.toggleWidgetMinimized()
        syncWidgets()
        return newState
    }

    suspend fun setShowCompletedInWidget(show: Boolean) {
        preferencesStore.setShowCompletedInWidget(show)
        syncWidgets()
    }

    suspend fun setWidgetTransparency(percent: Int) {
        preferencesStore.setWidgetTransparency(percent)
        syncWidgets()
    }

    suspend fun setMinimizedCornerStyle(style: WidgetCornerStyle) {
        preferencesStore.setMinimizedCornerStyle(style)
        syncWidgets()
    }

    suspend fun setExpandedCornerStyle(style: WidgetCornerStyle) {
        preferencesStore.setExpandedCornerStyle(style)
        syncWidgets()
    }

    suspend fun setStrikeoutStyle(style: StrikeoutStyle) {
        preferencesStore.setStrikeoutStyle(style)
        syncWidgets()
    }

    suspend fun setCompletionCelebrationEnabled(enabled: Boolean) {
        preferencesStore.setCompletionCelebrationEnabled(enabled)
        syncWidgets()
    }

    suspend fun setStrikeoutVibrationEnabled(enabled: Boolean) {
        preferencesStore.setStrikeoutVibrationEnabled(enabled)
    }

    suspend fun setCompletionSoundEnabled(enabled: Boolean) {
        preferencesStore.setCompletionSoundEnabled(enabled)
    }

    suspend fun setLightMode(isLight: Boolean) {
        preferencesStore.setLightMode(isLight)
        syncWidgets()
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
                    runCatching { onWidgetSyncRequested(appContext) }
                        .onFailure { Log.w(TAG, "Failed to sync task widgets", it) }
                }
            } finally {
                syncMutex.unlock()
            }
        }
    }

    companion object {
        private const val TAG = "TaskRepository"
        const val MAX_TITLE_LENGTH = 200

        internal fun sanitizeTitle(raw: String): String =
            raw.replace(Regex("[\\p{Cntrl}&&[^ ]]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(MAX_TITLE_LENGTH)

        suspend fun syncAllTaskWidgets(ctx: Context) {
            val widget = GlassNoteWidget()
            val manager = GlanceAppWidgetManager(ctx)
            val glanceIds = manager.getGlanceIds(GlassNoteWidget::class.java)
            for (glanceId in glanceIds) {
                updateAppWidgetState(ctx, glanceId) { prefs ->
                    val currentRev = prefs[GlassNoteWidget.KEY_SYNC_REVISION] ?: 0L
                    prefs[GlassNoteWidget.KEY_SYNC_REVISION] = currentRev + 1L
                }
                widget.update(ctx, glanceId)
            }
        }

        @Volatile
        private var INSTANCE: TaskRepository? = null

        fun getInstance(context: Context): TaskRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val appContext = context.applicationContext
                    val db = GlassNoteDatabase.getInstance(appContext)
                    val prefs = WidgetPreferencesStore(appContext)
                    TaskRepository(
                        appContext = appContext,
                        taskDao = db.todoTaskDao(),
                        preferencesStore = prefs,
                    ).also { INSTANCE = it }
                }
            }
        }
    }
}
