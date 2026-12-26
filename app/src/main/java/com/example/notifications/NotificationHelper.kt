package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_REMINDERS = "taskflow_reminders"
    const val CHANNEL_ALARMS = "taskflow_alarms"
    const val CHANNEL_TIMERS = "taskflow_timers"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_reminders_desc)
            enableVibration(true)
            setSound(
                soundUriForKey("default"),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            context.getString(R.string.channel_alarms_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alarms_desc)
            enableVibration(true)
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        val timerChannel = NotificationChannel(
            CHANNEL_TIMERS,
            context.getString(R.string.channel_timers_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_timers_desc)
            enableVibration(true)
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
        }

        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(timerChannel)
    }

    fun soundUriForKey(soundKey: String): Uri {
        val type = when (soundKey.lowercase()) {
            "alarm", "bell" -> RingtoneManager.TYPE_ALARM
            "ring" -> RingtoneManager.TYPE_RINGTONE
            else -> RingtoneManager.TYPE_NOTIFICATION
        }
        return RingtoneManager.getDefaultUri(type)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun showReminderNotification(
        context: Context,
        reminderId: Int,
        title: String,
        body: String,
        soundKey: String,
        hidePreview: Boolean
    ) {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            10_000 + reminderId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, TaskFlowActionReceiver::class.java).apply {
            action = TaskFlowActionReceiver.ACTION_COMPLETE_REMINDER
            putExtra(TaskFlowActionReceiver.EXTRA_ID, reminderId)
        }
        val completePending = PendingIntent.getBroadcast(
            context,
            20_000 + reminderId,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, TaskFlowActionReceiver::class.java).apply {
            action = TaskFlowActionReceiver.ACTION_SNOOZE_REMINDER
            putExtra(TaskFlowActionReceiver.EXTRA_ID, reminderId)
            putExtra(TaskFlowActionReceiver.EXTRA_TITLE, title)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            30_000 + reminderId,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayTitle = if (hidePreview) "RR REMINDER" else title
        val displayBody = if (hidePreview) "Open RR REMINDER to view details" else body.ifBlank { "Scheduled reminder" }

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setSound(CustomRingtoneHelper.uriForSoundKey(context, soundKey))
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, "Complete", completePending)
            .addAction(0, "Snooze 10m", snoozePending)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.notify(10_000 + reminderId, notification)

        // Explicitly play custom ringtone or synthesized built-in chime reliably on Android 8+
        CustomRingtoneHelper.playAlertSound(context, soundKey, isAlarm = false, loop = false)
    }

    fun showAlarmNotification(
        context: Context,
        alarmId: Int,
        label: String,
        soundKey: String,
        vibrate: Boolean,
        snoozeMinutes: Int,
        smartWake: Boolean = false
    ) {
        ensureChannels(context)
        val ringingIntent = Intent(context, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmRingingActivity.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmRingingActivity.EXTRA_LABEL, label.ifBlank { "RR REMINDER Alarm" })
            putExtra(AlarmRingingActivity.EXTRA_SNOOZE_MIN, snoozeMinutes)
            putExtra(AlarmRingingActivity.EXTRA_SMART_WAKE, smartWake)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            40_000 + alarmId,
            ringingIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, TaskFlowActionReceiver::class.java).apply {
            action = TaskFlowActionReceiver.ACTION_SNOOZE_ALARM
            putExtra(TaskFlowActionReceiver.EXTRA_ID, alarmId)
            putExtra(TaskFlowActionReceiver.EXTRA_TITLE, label)
            putExtra(TaskFlowActionReceiver.EXTRA_SNOOZE_MIN, snoozeMinutes)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            50_000 + alarmId,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, TaskFlowActionReceiver::class.java).apply {
            action = TaskFlowActionReceiver.ACTION_DISMISS_ALARM
            putExtra(TaskFlowActionReceiver.EXTRA_ID, alarmId)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context,
            60_000 + alarmId,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ALARMS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(label.ifBlank { "RR REMINDER Alarm" })
            .setContentText(if (smartWake) "Smart Wake-up • Tap to open or dismiss" else "Tap to open or dismiss")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(CustomRingtoneHelper.uriForSoundKey(context, soundKey))
            .setAutoCancel(true)
            .setOngoing(true)
            .setContentIntent(contentPending)
            .setFullScreenIntent(contentPending, true)
            .addAction(0, "Snooze ${snoozeMinutes}m", snoozePending)
            .addAction(0, "Dismiss", dismissPending)

        if (vibrate) {
            builder.setVibrate(longArrayOf(0, 600, 300, 600, 300, 600))
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.notify(40_000 + alarmId, builder.build())

        // Play custom device audio file or chosen alarm sound directly in a loop until dismissed
        CustomRingtoneHelper.playAlertSound(
            context = context,
            soundKey = soundKey,
            isAlarm = true,
            loop = true,
            rampVolume = smartWake
        )
    }

    fun showTimerFinishedNotification(context: Context, title: String, message: String) {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            90_001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_TIMERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.notify(90_001, notification)
        CustomRingtoneHelper.playAlertSound(context, "chime", isAlarm = true, loop = false)
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        CustomRingtoneHelper.stopSound()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.cancel(notificationId)
    }
}
