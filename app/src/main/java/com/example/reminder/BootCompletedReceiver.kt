package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.repository.HabitRepository
import com.example.widget.HabitWidgetMidnightScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = HabitRepository.getInstance(appContext)
                val activeHabits = runCatching { repo.getHabitsWithReminders() }
                    .onFailure { Log.w(TAG, "Failed loading reminders on $action", it) }
                    .getOrDefault(emptyList())
                activeHabits.forEach { habit ->
                    HabitReminderScheduler.syncHabitReminder(appContext, habit)
                }
                HabitWidgetMidnightScheduler.scheduleNextMidnight(appContext)
                runCatching { HabitRepository.syncAllHabitWidgets(appContext) }
                    .onFailure { Log.w(TAG, "Failed syncing habit widgets on $action", it) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootCompletedReceiver"
    }
}
