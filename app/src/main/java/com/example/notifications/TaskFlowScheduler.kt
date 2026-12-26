package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.local.AlarmEntity
import com.example.data.local.ReminderEntity
import com.example.util.TimeUtils

object TaskFlowScheduler {
    private const val TAG = "TaskFlowScheduler"
    const val TYPE_REMINDER = "REMINDER"
    const val TYPE_ALARM = "ALARM"
    const val TYPE_TIMER = "TIMER"

    const val EXTRA_TYPE = "extra_type"
    const val EXTRA_ID = "extra_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
    const val EXTRA_SOUND_KEY = "extra_sound_key"

    fun scheduleReminder(context: Context, reminder: ReminderEntity) {
        if (reminder.isCompleted) {
            cancelReminder(context, reminder.id)
            return
        }
        val triggerAt = reminder.snoozedUntilMillis ?: reminder.triggerAtMillis
        if (triggerAt <= System.currentTimeMillis()) return

        val intent = Intent(context, TaskFlowAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_REMINDER)
            putExtra(EXTRA_ID, reminder.id)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_BODY, reminder.description)
            putExtra(EXTRA_SOUND_KEY, reminder.soundKey)
        }
        scheduleInternal(context, 10_000 + reminder.id, triggerAt, intent)
    }

    fun cancelReminder(context: Context, reminderId: Int) {
        cancelInternal(context, 10_000 + reminderId)
    }

    fun scheduleAlarm(context: Context, alarm: AlarmEntity, overrideTriggerMillis: Long? = null) {
        if (!alarm.isEnabled && overrideTriggerMillis == null) {
            cancelAlarm(context, alarm.id)
            return
        }
        val triggerAt = overrideTriggerMillis
            ?: TimeUtils.nextAlarmTriggerMillis(alarm.hour, alarm.minute, alarm.repeatDaysCsv)
        val intent = Intent(context, TaskFlowAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_ALARM)
            putExtra(EXTRA_ID, alarm.id)
            putExtra(EXTRA_TITLE, alarm.label)
            putExtra(EXTRA_VIBRATE, alarm.vibrateEnabled)
            putExtra(EXTRA_SNOOZE_MIN, alarm.snoozeMinutes)
            putExtra(EXTRA_SOUND_KEY, alarm.soundKey)
        }
        scheduleInternal(context, 40_000 + alarm.id, triggerAt, intent)
    }

    fun cancelAlarm(context: Context, alarmId: Int) {
        cancelInternal(context, 40_000 + alarmId)
    }

    fun scheduleTimer(context: Context, triggerAtMillis: Long, label: String, soundKey: String = "") {
        val intent = Intent(context, TaskFlowAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_TIMER)
            putExtra(EXTRA_ID, 1)
            putExtra(EXTRA_TITLE, label)
            putExtra(EXTRA_BODY, "Your countdown has finished.")
            if (soundKey.isNotBlank()) putExtra(EXTRA_SOUND_KEY, soundKey)
        }
        scheduleInternal(context, 90_001, triggerAtMillis, intent)
    }

    fun cancelTimer(context: Context) {
        cancelInternal(context, 90_001)
    }

    private fun scheduleInternal(context: Context, requestCode: Int, triggerAtMillis: Long, intent: Intent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied, falling back to inexact alarm", e)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    private fun cancelInternal(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, TaskFlowAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
    }
}
