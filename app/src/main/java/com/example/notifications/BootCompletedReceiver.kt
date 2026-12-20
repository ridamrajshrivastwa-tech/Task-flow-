package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.TaskFlowDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = TaskFlowDatabase.getInstance(context)
                db.reminderDao().getActiveSync().forEach { reminder ->
                    TaskFlowScheduler.scheduleReminder(context, reminder)
                }
                db.alarmDao().getEnabledSync().forEach { alarm ->
                    TaskFlowScheduler.scheduleAlarm(context, alarm)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
