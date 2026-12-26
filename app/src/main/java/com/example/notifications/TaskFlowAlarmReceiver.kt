package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.TaskFlowDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class TaskFlowAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(TaskFlowScheduler.EXTRA_TYPE) ?: return
        val id = intent.getIntExtra(TaskFlowScheduler.EXTRA_ID, 0)
        val title = intent.getStringExtra(TaskFlowScheduler.EXTRA_TITLE) ?: "RR REMINDER"
        val body = intent.getStringExtra(TaskFlowScheduler.EXTRA_BODY) ?: ""
        val sound = intent.getStringExtra(TaskFlowScheduler.EXTRA_SOUND) ?: "default"
        val vibrate = intent.getBooleanExtra(TaskFlowScheduler.EXTRA_VIBRATE, true)
        val snoozeMin = intent.getIntExtra(TaskFlowScheduler.EXTRA_SNOOZE_MIN, 5)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).preferences.first()
                if (!prefs.notificationsEnabled && type != TaskFlowScheduler.TYPE_ALARM) {
                    return@launch
                }
                val db = TaskFlowDatabase.getInstance(context)
                when (type) {
                    TaskFlowScheduler.TYPE_REMINDER -> {
                        NotificationHelper.showReminderNotification(
                            context = context,
                            reminderId = id,
                            title = title,
                            body = body,
                            soundKey = sound,
                            hidePreview = prefs.privacyHidePreviews
                        )
                        val reminder = db.reminderDao().getById(id)
                        if (reminder != null && reminder.recurrence != "NONE" && !reminder.isCompleted) {
                            val nextTime = TimeUtils.nextRecurrenceMillis(reminder.triggerAtMillis, reminder.recurrence)
                            if (nextTime != null) {
                                val updated = reminder.copy(
                                    triggerAtMillis = nextTime,
                                    snoozedUntilMillis = null,
                                    updatedAtMs = System.currentTimeMillis()
                                )
                                db.reminderDao().update(updated)
                                TaskFlowScheduler.scheduleReminder(context, updated)
                            }
                        }
                    }
                    TaskFlowScheduler.TYPE_ALARM -> {
                        val smartWakeIds = prefs.smartWakeAlarmIdsCsv
                            .split(",")
                            .mapNotNull { it.trim().toIntOrNull() }
                            .toSet()
                        NotificationHelper.showAlarmNotification(
                            context = context,
                            alarmId = id,
                            label = title,
                            soundKey = sound,
                            vibrate = vibrate && prefs.vibrationEnabled,
                            snoozeMinutes = snoozeMin,
                            smartWake = id in smartWakeIds
                        )
                        val alarm = db.alarmDao().getById(id)
                        if (alarm != null && alarm.isEnabled) {
                            if (alarm.repeatDaysCsv.isNotBlank()) {
                                TaskFlowScheduler.scheduleAlarm(context, alarm)
                            } else {
                                db.alarmDao().update(alarm.copy(isEnabled = false, updatedAtMs = System.currentTimeMillis()))
                            }
                        }
                    }
                    TaskFlowScheduler.TYPE_TIMER -> {
                        NotificationHelper.showTimerFinishedNotification(context, title, body)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
