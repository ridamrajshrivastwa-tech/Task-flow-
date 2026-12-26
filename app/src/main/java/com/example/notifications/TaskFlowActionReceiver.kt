package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.TaskFlowDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskFlowActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val id = intent.getIntExtra(EXTRA_ID, 0)
        val snoozeMin = intent.getIntExtra(EXTRA_SNOOZE_MIN, 10)
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getInstance(context)
                when (action) {
                    ACTION_COMPLETE_REMINDER -> {
                        val existing = db.reminderDao().getById(id)
                        if (existing != null) {
                            val now = System.currentTimeMillis()
                            db.reminderDao().update(
                                existing.copy(
                                    isCompleted = true,
                                    completedAtMillis = now,
                                    snoozedUntilMillis = null,
                                    updatedAtMs = now
                                )
                            )
                            TaskFlowScheduler.cancelReminder(context, id)
                        }
                        CustomRingtoneHelper.stopSound()
                        NotificationHelper.cancelNotification(context, 10_000 + id)
                    }
                    ACTION_SNOOZE_REMINDER -> {
                        val existing = db.reminderDao().getById(id)
                        if (existing != null) {
                            val now = System.currentTimeMillis()
                            val snoozeUntil = now + 10 * 60_000L
                            val updated = existing.copy(snoozedUntilMillis = snoozeUntil, updatedAtMs = now)
                            db.reminderDao().update(updated)
                            TaskFlowScheduler.scheduleReminder(context, updated)
                        }
                        CustomRingtoneHelper.stopSound()
                        NotificationHelper.cancelNotification(context, 10_000 + id)
                    }
                    ACTION_SNOOZE_ALARM -> {
                        val existing = db.alarmDao().getById(id)
                        if (existing != null) {
                            val snoozeUntil = System.currentTimeMillis() + snoozeMin * 60_000L
                            TaskFlowScheduler.scheduleAlarm(context, existing, overrideTriggerMillis = snoozeUntil)
                        }
                        CustomRingtoneHelper.stopSound()
                        NotificationHelper.cancelNotification(context, 40_000 + id)
                    }
                    ACTION_DISMISS_ALARM -> {
                        CustomRingtoneHelper.stopSound()
                        NotificationHelper.cancelNotification(context, 40_000 + id)
                    }
                }
            } finally {
                com.example.widgets.RrWidgetUpdater.refreshAll(context)
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_COMPLETE_REMINDER = "com.example.taskflow.COMPLETE_REMINDER"
        const val ACTION_SNOOZE_REMINDER = "com.example.taskflow.SNOOZE_REMINDER"
        const val ACTION_SNOOZE_ALARM = "com.example.taskflow.SNOOZE_ALARM"
        const val ACTION_DISMISS_ALARM = "com.example.taskflow.DISMISS_ALARM"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
    }
}
