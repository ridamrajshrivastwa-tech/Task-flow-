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
        val vibrate = intent.getBooleanExtra(TaskFlowScheduler.EXTRA_VIBRATE, true)
        val snoozeMin = intent.getIntExtra(TaskFlowScheduler.EXTRA_SNOOZE_MIN, 5)
        val extraSoundKey = intent.getStringExtra(TaskFlowScheduler.EXTRA_SOUND_KEY).orEmpty()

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
                        val reminder = db.reminderDao().getById(id)
                        val resolvedSound = extraSoundKey.ifBlank {
                            reminder?.soundKey.orEmpty().ifBlank { prefs.defaultSoundKey }
                        }
                        CustomRingtoneHelper.playAlertSound(
                            context = context,
                            soundKey = resolvedSound,
                            isAlarm = false,
                            loop = false
                        )
                        NotificationHelper.showReminderNotification(
                            context = context,
                            reminderId = id,
                            title = title,
                            body = body,
                            hidePreview = prefs.privacyHidePreviews,
                            soundKey = resolvedSound
                        )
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
                        val alarm = db.alarmDao().getById(id)
                        val smartWakeIds = prefs.smartWakeAlarmIdsCsv
                            .split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
                        val isSmartWake = id in smartWakeIds
                        val resolvedSound = extraSoundKey.ifBlank { alarm?.soundKey.orEmpty() }
                        runCatching {
                            UserPreferencesRepository(context).appendAlarmHistoryEvent(id, title, "Fired")
                        }
                        CustomRingtoneHelper.playAlertSound(
                            context = context,
                            soundKey = resolvedSound,
                            isAlarm = true,
                            loop = true,
                            smartWake = isSmartWake
                        )
                        NotificationHelper.showAlarmNotification(
                            context = context,
                            alarmId = id,
                            label = title,
                            vibrate = vibrate && prefs.vibrationEnabled,
                            snoozeMinutes = snoozeMin,
                            soundKey = resolvedSound,
                            smartWake = isSmartWake
                        )
                        if (alarm != null && alarm.isEnabled) {
                            if (alarm.repeatDaysCsv.isNotBlank()) {
                                TaskFlowScheduler.scheduleAlarm(context, alarm)
                            } else {
                                db.alarmDao().update(alarm.copy(isEnabled = false, updatedAtMs = System.currentTimeMillis()))
                            }
                        }
                    }
                    TaskFlowScheduler.TYPE_TIMER -> {
                        val timerSound = extraSoundKey.ifBlank { prefs.defaultTimerSoundKey }
                            .ifBlank { "reminder_rapid_beep" }
                        CustomRingtoneHelper.playAlertSound(
                            context = context,
                            soundKey = timerSound,
                            isAlarm = false,
                            loop = false
                        )
                        NotificationHelper.showTimerFinishedNotification(context, title, body)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
