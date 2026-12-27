package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.HabitEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object HabitReminderScheduler {

    const val CHANNEL_ID = "habit_daily_reminders"
    private const val CHANNEL_PREFIX = "habit_daily_reminders_"
    const val SILENT_RINGTONE_URI = "silent"
    const val ACTION_TRIGGER_REMINDER = "com.example.reminder.ACTION_TRIGGER_HABIT_REMINDER"
    const val ACTION_MARK_DONE = "com.example.reminder.ACTION_MARK_HABIT_DONE"
    const val ACTION_SNOOZE = "com.example.reminder.ACTION_SNOOZE_HABIT_REMINDER"
    const val EXTRA_HABIT_ID = "extra_reminder_habit_id"
    const val EXTRA_IS_SNOOZE = "extra_reminder_is_snooze"
    const val SNOOZE_DURATION_MS = 10L * 60L * 1000L

    private val VIBRATION_PATTERN = longArrayOf(0L, 280L, 180L, 280L, 180L, 380L)

    fun channelIdForRingtone(customRingtoneUri: String?): String {
        val cleaned = customRingtoneUri?.trim()
        if (cleaned.isNullOrEmpty()) return CHANNEL_ID
        if (cleaned == SILENT_RINGTONE_URI) return "${CHANNEL_PREFIX}silent"
        return "$CHANNEL_PREFIX${cleaned.hashCode().toUInt().toString(16)}"
    }

    fun resolveAlarmUri(context: Context, customRingtoneUri: String?): Uri? {
        val cleaned = customRingtoneUri?.trim()
        if (cleaned == SILENT_RINGTONE_URI) return null
        if (!cleaned.isNullOrEmpty()) {
            val parsed = runCatching { Uri.parse(cleaned) }.getOrNull()
            if (parsed != null) return parsed
        }
        return runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }.getOrNull()
    }

    fun resolveRingtoneTitle(context: Context, customRingtoneUri: String?): String {
        val cleaned = customRingtoneUri?.trim()
        if (cleaned == SILENT_RINGTONE_URI) {
            return context.getString(R.string.habit_reminder_ringtone_silent)
        }
        val uri = resolveAlarmUri(context, cleaned)
        if (uri != null) {
            val title = runCatching {
                RingtoneManager.getRingtone(context, uri)?.getTitle(context)?.trim()
            }.getOrNull()
            if (!title.isNullOrEmpty() && !title.equals("null", ignoreCase = true)) {
                return title
            }
        }
        return context.getString(R.string.habit_reminder_ringtone_default)
    }

    fun buildRingtonePickerIntent(context: Context, currentRingtoneUri: String?): Intent {
        val defaultUri = runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }.getOrNull()
        val existingUri: Uri? = when {
            currentRingtoneUri == SILENT_RINGTONE_URI -> null
            !currentRingtoneUri.isNullOrBlank() -> runCatching { Uri.parse(currentRingtoneUri) }.getOrNull() ?: defaultUri
            else -> defaultUri
        }
        return Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, context.getString(R.string.habit_reminder_ringtone_picker_title))
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            if (defaultUri != null) {
                putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, defaultUri)
            }
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
        }
    }

    fun ensureChannel(context: Context, customRingtoneUri: String? = null): String {
        val targetChannelId = channelIdForRingtone(customRingtoneUri)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return targetChannelId
        val manager = context.getSystemService(NotificationManager::class.java) ?: return targetChannelId
        if (manager.getNotificationChannel(targetChannelId) != null) return targetChannelId

        val isSilent = customRingtoneUri?.trim() == SILENT_RINGTONE_URI
        val alarmUri = if (isSilent) null else resolveAlarmUri(context, customRingtoneUri)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channelName = context.getString(R.string.notification_channel_habits_name)
        val channel = NotificationChannel(
            targetChannelId,
            channelName,
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_habits_desc)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            if (isSilent || alarmUri == null) {
                setSound(null, null)
            } else {
                setSound(alarmUri, audioAttrs)
            }
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
        return targetChannelId
    }

    fun onRingtoneChanged(context: Context, newRingtoneUri: String?) {
        val activeChannelId = ensureChannel(context, newRingtoneUri)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            val activeNotificationChannelIds = manager.activeNotifications
                .mapNotNull { it.notification?.channelId }
                .toSet()
            manager.notificationChannels.forEach { existing ->
                val id = existing.id
                val isHabitChannel = id == CHANNEL_ID || id.startsWith(CHANNEL_PREFIX)
                if (isHabitChannel && id != activeChannelId && id !in activeNotificationChannelIds) {
                    manager.deleteNotificationChannel(id)
                }
            }
        }
    }

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        forceTomorrow: Boolean = false,
    ): Long {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (forceTomorrow || cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun formatReminderTime(context: Context, hour: Int, minute: Int): String {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
        }
        val is24Hour = runCatching { DateFormat.is24HourFormat(context) }.getOrDefault(false)
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
    }

    fun scheduleDailyReminder(
        context: Context,
        habitId: Long,
        hour: Int,
        minute: Int,
        forceTomorrow: Boolean = false,
    ) {
        if (habitId <= 0L) return
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        ensureChannel(context)
        val triggerAtMillis = computeNextTriggerMillis(
            hour = safeHour,
            minute = safeMinute,
            forceTomorrow = forceTomorrow,
        )
        scheduleAlarmAt(
            context = context,
            habitId = habitId,
            triggerAtMillis = triggerAtMillis,
            isSnooze = false,
        )
    }

    fun scheduleSnooze(context: Context, habitId: Long, delayMillis: Long = SNOOZE_DURATION_MS) {
        if (habitId <= 0L) return
        ensureChannel(context)
        scheduleAlarmAt(
            context = context,
            habitId = habitId,
            triggerAtMillis = System.currentTimeMillis() + delayMillis.coerceAtLeast(60_000L),
            isSnooze = true,
        )
    }

    private fun scheduleAlarmAt(
        context: Context,
        habitId: Long,
        triggerAtMillis: Long,
        isSnooze: Boolean,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val alarmIntent = buildTriggerPendingIntent(context, habitId, isSnooze)
        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }

        runCatching {
            if (canUseExact) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    requestCodeForHabit(habitId, salt = 3),
                    Intent(context, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_START_TAB, MainActivity.TAB_HABITS)
                        putExtra(MainActivity.EXTRA_SELECT_HABIT_ID, habitId)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    alarmIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    alarmIntent,
                )
            }
        }
    }

    fun cancelReminder(context: Context, habitId: Long) {
        if (habitId <= 0L) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        listOf(false, true).forEach { isSnooze ->
            val pendingIntent = buildExistingTriggerPendingIntent(context, habitId, isSnooze)
            if (pendingIntent != null) {
                runCatching { alarmManager?.cancel(pendingIntent) }
                pendingIntent.cancel()
            }
        }
        dismissNotification(context, habitId)
    }

    fun dismissNotification(context: Context, habitId: Long) {
        if (habitId <= 0L) return
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationIdForHabit(habitId))
        }
    }

    fun syncHabitReminder(context: Context, habit: HabitEntity) {
        val hour = habit.reminderHour
        val minute = habit.reminderMinute
        if (habit.reminderEnabled && hour != null && minute != null) {
            scheduleDailyReminder(context, habit.id, hour, minute)
        } else {
            cancelReminder(context, habit.id)
        }
    }

    fun notificationIdForHabit(habitId: Long): Int =
        10_000 + ((habitId and 0x7FFF_FFFFL) % 1_000_000L).toInt()

    fun requestCodeForHabit(habitId: Long, salt: Int): Int {
        val base = ((habitId xor (habitId ushr 32)) and 0x0FFF_FFFFL).toInt()
        return base + salt * 100_000
    }

    private fun buildTriggerPendingIntent(
        context: Context,
        habitId: Long,
        isSnooze: Boolean,
    ): PendingIntent {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForHabit(habitId, if (isSnooze) 2 else 1),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun buildExistingTriggerPendingIntent(
        context: Context,
        habitId: Long,
        isSnooze: Boolean,
    ): PendingIntent? {
        val intent = Intent(context, HabitReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeForHabit(habitId, if (isSnooze) 2 else 1),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
