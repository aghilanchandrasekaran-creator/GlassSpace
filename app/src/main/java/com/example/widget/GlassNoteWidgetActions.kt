package com.example.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.example.data.repository.TaskRepository
import com.example.util.SoundEffectPlayer
import com.example.util.StrikeoutHaptics

class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val taskId = parameters[KEY_TASK_ID] ?: return
        val repository = TaskRepository.getInstance(context)
        val nowCompleted = repository.toggleTask(taskId) ?: return
        val prefs = repository.getPreferencesOnce()
        if (nowCompleted) {
            if (prefs.strikeoutVibrationEnabled) {
                StrikeoutHaptics.playStrikeoutFeel(context)
            }
            if (prefs.completionSoundEnabled) {
                SoundEffectPlayer.playCheckOffChime(context)
            }
        } else if (prefs.completionSoundEnabled) {
            SoundEffectPlayer.playUncheckTap(context)
        }
    }

    companion object {
        val KEY_TASK_ID = ActionParameters.Key<Long>("task_id")
    }
}

class ToggleMinimizeWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        TaskRepository.getInstance(context).toggleWidgetMinimized()
    }
}
