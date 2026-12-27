package com.example.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.WidgetPreferencesStore
import com.example.data.repository.HabitRepository
import com.example.util.HabitDateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HabitReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != HabitReminderScheduler.ACTION_TRIGGER_REMINDER) return
        val habitId = runCatching {
            intent.getLongExtra(HabitReminderScheduler.EXTRA_HABIT_ID, -1L)
        }.getOrDefault(-1L)
        if (habitId <= 0L) return

        val isSnooze = runCatching {
            intent.getBooleanExtra(HabitReminderScheduler.EXTRA_IS_SNOOZE, false)
        }.getOrDefault(false)

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repo = HabitRepository.getInstance(appContext)
                val habit = runCatching { repo.getHabitById(habitId) }.getOrNull()
                if (habit == null || !habit.reminderEnabled) {
                    HabitReminderScheduler.cancelReminder(appContext, habitId)
                    return@launch
                }

                // Always keep the daily recurrence alive for tomorrow
                val hour = habit.reminderHour
                val minute = habit.reminderMinute
                if (!isSnooze && hour != null && minute != null) {
                    HabitReminderScheduler.scheduleDailyReminder(
                        context = appContext,
                        habitId = habit.id,
                        hour = hour,
                        minute = minute,
                        forceTomorrow = true,
                    )
                }

                // Skip ringing if the user already completed this habit today
                val today = HabitDateUtils.todayDateKey()
                val alreadyDone = runCatching { repo.isHabitCompletedForDate(habit.id, today) }
                    .getOrDefault(false)
                if (alreadyDone) return@launch

                val ringtoneUri = runCatching {
                    WidgetPreferencesStore(appContext).getPreferencesOnce().reminderRingtoneUri
                }.getOrNull()
                showReminderNotification(appContext, habit.id, habit.title, ringtoneUri)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showReminderNotification(
        context: Context,
        habitId: Long,
        habitTitle: String,
        ringtoneUri: String?,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val channelId = HabitReminderScheduler.ensureChannel(context, ringtoneUri)

        val openAppIntent = PendingIntent.getActivity(
            context,
            HabitReminderScheduler.requestCodeForHabit(habitId, salt = 4),
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_START_TAB, MainActivity.TAB_HABITS)
                putExtra(MainActivity.EXTRA_SELECT_HABIT_ID, habitId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val markDoneIntent = PendingIntent.getBroadcast(
            context,
            HabitReminderScheduler.requestCodeForHabit(habitId, salt = 5),
            Intent(context, HabitReminderActionReceiver::class.java).apply {
                action = HabitReminderScheduler.ACTION_MARK_DONE
                putExtra(HabitReminderScheduler.EXTRA_HABIT_ID, habitId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = PendingIntent.getBroadcast(
            context,
            HabitReminderScheduler.requestCodeForHabit(habitId, salt = 6),
            Intent(context, HabitReminderActionReceiver::class.java).apply {
                action = HabitReminderScheduler.ACTION_SNOOZE
                putExtra(HabitReminderScheduler.EXTRA_HABIT_ID, habitId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val isSilent = ringtoneUri?.trim() == HabitReminderScheduler.SILENT_RINGTONE_URI
        val alarmSound = if (isSilent) null else HabitReminderScheduler.resolveAlarmUri(context, ringtoneUri)

        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_ui_alarm)
            .setContentTitle(habitTitle)
            .setContentText(context.getString(R.string.habit_reminder_notification_body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (isSilent || alarmSound == null) {
            notificationBuilder.setSilent(true)
        } else {
            notificationBuilder.setSound(alarmSound)
        }
        val notification = notificationBuilder
            .setContentIntent(openAppIntent)
            .addAction(
                R.drawable.ic_ui_check,
                context.getString(R.string.habit_reminder_action_done),
                markDoneIntent,
            )
            .addAction(
                R.drawable.ic_ui_alarm,
                context.getString(R.string.habit_reminder_action_snooze),
                snoozeIntent,
            )
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(HabitReminderScheduler.notificationIdForHabit(habitId), notification)
        }
    }
}
