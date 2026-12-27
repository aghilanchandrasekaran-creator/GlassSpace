package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HabitReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != HabitReminderScheduler.ACTION_MARK_DONE &&
            action != HabitReminderScheduler.ACTION_SNOOZE
        ) {
            return
        }

        val habitId = runCatching {
            intent.getLongExtra(HabitReminderScheduler.EXTRA_HABIT_ID, -1L)
        }.getOrDefault(-1L)
        if (habitId <= 0L) return

        val appContext = context.applicationContext
        HabitReminderScheduler.dismissNotification(appContext, habitId)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    HabitReminderScheduler.ACTION_MARK_DONE -> {
                        val repo = HabitRepository.getInstance(appContext)
                        runCatching { repo.completeHabitForToday(habitId) }
                    }
                    HabitReminderScheduler.ACTION_SNOOZE -> {
                        HabitReminderScheduler.scheduleSnooze(appContext, habitId)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
