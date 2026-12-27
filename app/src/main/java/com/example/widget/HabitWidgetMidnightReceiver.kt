package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.repository.HabitRepository
import com.example.util.HabitDateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object HabitWidgetMidnightScheduler {

    private const val TAG = "HabitMidnightScheduler"
    const val ACTION_MIDNIGHT_REFRESH = "com.example.widget.ACTION_HABIT_WIDGET_MIDNIGHT_REFRESH"
    private const val REQUEST_CODE = 42_001

    fun scheduleNextMidnight(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = System.currentTimeMillis() + HabitDateUtils.millisUntilNextLocalMidnight()
        val pendingIntent = buildPendingIntent(context)
        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }

        runCatching {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        }.onFailure {
            Log.w(TAG, "Failed to schedule habit widget midnight refresh", it)
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val existing = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, HabitWidgetMidnightReceiver::class.java).apply {
                action = ACTION_MIDNIGHT_REFRESH
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        runCatching { alarmManager.cancel(existing) }
        existing.cancel()
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, HabitWidgetMidnightReceiver::class.java).apply {
            action = ACTION_MIDNIGHT_REFRESH
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

class HabitWidgetMidnightReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != HabitWidgetMidnightScheduler.ACTION_MIDNIGHT_REFRESH) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                runCatching { HabitRepository.syncAllHabitWidgets(appContext) }
                    .onFailure { Log.w("HabitMidnightReceiver", "Failed midnight widget sync", it) }
                HabitWidgetMidnightScheduler.scheduleNextMidnight(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
