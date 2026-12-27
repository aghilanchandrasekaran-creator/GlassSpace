package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class GlassNoteHabitWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GlassNoteHabitWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        HabitWidgetMidnightScheduler.scheduleNextMidnight(context.applicationContext)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        HabitWidgetMidnightScheduler.scheduleNextMidnight(context.applicationContext)
    }

    override fun onDisabled(context: Context) {
        HabitWidgetMidnightScheduler.cancel(context.applicationContext)
        super.onDisabled(context)
    }
}
