package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.TaskFlowDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

const val EXTRA_WIDGET_ROUTE = "extra_widget_route"

private fun openAppPendingIntent(context: Context, requestCode: Int, route: String? = null): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (!route.isNullOrBlank()) {
            putExtra(EXTRA_WIDGET_ROUTE, route)
        }
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

object RrWidgetUpdater {
    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val db = TaskFlowDatabase.getInstance(appContext)
                val prefs = UserPreferencesRepository(appContext).preferences.first()
                val activeAlarms = db.alarmDao().getAllSync().filter { it.isEnabled }
                val pendingReminders = db.reminderDao().getAllSync()
                    .filter { !it.isCompleted }
                    .sortedBy { it.triggerAtMillis }
                val pendingTasks = db.taskDao().getAllSync().filter { !it.isCompleted }

                // 1. Digital Clock & Next Alarm Widget
                val clockIds = manager.getAppWidgetIds(ComponentName(appContext, ClockAlarmWidgetProvider::class.java))
                if (clockIds.isNotEmpty()) {
                    val nextAlarm = activeAlarms.minByOrNull { it.hour * 60 + it.minute }
                    val alarmText = if (nextAlarm != null) {
                        val t = TimeUtils.formatTime(nextAlarm.hour, nextAlarm.minute, prefs.use24HourClock)
                        "Next Alarm: $t • ${nextAlarm.label}"
                    } else {
                        "No active alarm • Tap to add"
                    }
                    val dateText = TimeUtils.formatFullDate(System.currentTimeMillis())
                    val views = RemoteViews(appContext.packageName, R.layout.widget_clock_alarm).apply {
                        setTextViewText(R.id.widget_clock_date, dateText)
                        setTextViewText(R.id.widget_next_alarm, alarmText)
                        setOnClickPendingIntent(R.id.widget_clock_root, openAppPendingIntent(appContext, 7101, "alarms"))
                    }
                    clockIds.forEach { manager.updateAppWidget(it, views) }
                }

                // 2. Upcoming Reminders & Tasks Widget
                val agendaIds = manager.getAppWidgetIds(ComponentName(appContext, AgendaWidgetProvider::class.java))
                if (agendaIds.isNotEmpty()) {
                    val topText = when {
                        pendingReminders.isNotEmpty() -> {
                            val r = pendingReminders.first()
                            "Next: ${r.title} (${TimeUtils.formatShortDateTime(r.triggerAtMillis)})"
                        }
                        pendingTasks.isNotEmpty() -> "Task: ${pendingTasks.first().title}"
                        else -> "All caught up! Tap to open RR REMINDER."
                    }
                    val views = RemoteViews(appContext.packageName, R.layout.widget_agenda).apply {
                        setTextViewText(R.id.widget_agenda_reminders_count, "${pendingReminders.size} Reminders")
                        setTextViewText(R.id.widget_agenda_tasks_count, "${pendingTasks.size} Tasks")
                        setTextViewText(R.id.widget_agenda_top_item, topText)
                        setOnClickPendingIntent(R.id.widget_agenda_root, openAppPendingIntent(appContext, 7102, "reminders"))
                    }
                    agendaIds.forEach { manager.updateAppWidget(it, views) }
                }

                // 3. Weather & Quick Launch Widget
                val weatherIds = manager.getAppWidgetIds(ComponentName(appContext, WeatherQuickWidgetProvider::class.java))
                if (weatherIds.isNotEmpty()) {
                    val views = RemoteViews(appContext.packageName, R.layout.widget_weather_quick).apply {
                        setTextViewText(R.id.widget_weather_city, prefs.selectedWeatherCity.ifBlank { "Live Weather" })
                        setTextViewText(R.id.widget_weather_subtitle, "Tap for live forecast & weather alerts")
                        setOnClickPendingIntent(R.id.widget_weather_root, openAppPendingIntent(appContext, 7103, "weather"))
                        setOnClickPendingIntent(R.id.widget_quick_timer, openAppPendingIntent(appContext, 7104, "timer_stopwatch"))
                        setOnClickPendingIntent(R.id.widget_quick_note, openAppPendingIntent(appContext, 7105, "notes"))
                        setOnClickPendingIntent(R.id.widget_quick_ai, openAppPendingIntent(appContext, 7106, "assistant"))
                    }
                    weatherIds.forEach { manager.updateAppWidget(it, views) }
                }
            }
        }
    }
}

class ClockAlarmWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        RrWidgetUpdater.refreshAll(context)
    }
}

class AgendaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        RrWidgetUpdater.refreshAll(context)
    }
}

class WeatherQuickWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        RrWidgetUpdater.refreshAll(context)
    }
}
