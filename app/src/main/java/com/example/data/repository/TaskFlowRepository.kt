package com.example.data.repository

import android.content.Context
import com.example.data.cloud.CloudRecordMappers
import com.example.data.cloud.CloudSyncEngine
import com.example.data.local.AiMessageEntity
import com.example.data.local.AlarmEntity
import com.example.data.local.BackupManager
import com.example.data.local.CalendarEventEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.data.local.RecentlyDeletedEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskFlowDatabase
import com.example.data.local.WorldClockEntity
import com.example.data.local.newSyncId
import com.example.notifications.TaskFlowScheduler
import com.example.util.TimeUtils
import kotlinx.coroutines.flow.Flow

class TaskFlowRepository(
    private val context: Context,
    private val db: TaskFlowDatabase,
    private val syncEngine: CloudSyncEngine? = null
) {
    val reminders: Flow<List<ReminderEntity>> = db.reminderDao().observeAll()
    val tasks: Flow<List<TaskEntity>> = db.taskDao().observeAll()
    val alarms: Flow<List<AlarmEntity>> = db.alarmDao().observeAll()
    val events: Flow<List<CalendarEventEntity>> = db.calendarEventDao().observeAll()
    val notes: Flow<List<NoteEntity>> = db.noteDao().observeAll()
    val habits: Flow<List<HabitEntity>> = db.habitDao().observeHabits()
    val habitLogs: Flow<List<HabitLogEntity>> = db.habitDao().observeAllLogs()
    val focusSessions: Flow<List<FocusSessionEntity>> = db.focusSessionDao().observeAll()
    val worldClocks: Flow<List<WorldClockEntity>> = db.worldClockDao().observeAll()
    val aiMessages: Flow<List<AiMessageEntity>> = db.aiMessageDao().observeAll()
    val recentlyDeleted: Flow<List<RecentlyDeletedEntity>> = db.recentlyDeletedDao().observeAll()

    // --- Reminders ---
    suspend fun saveReminder(item: ReminderEntity): Int {
        val now = System.currentTimeMillis()
        val stamped = item.copy(syncId = item.syncId.ifBlank { newSyncId() }, updatedAtMs = now)
        val id = if (stamped.id == 0) {
            db.reminderDao().insert(stamped).toInt()
        } else {
            db.reminderDao().update(stamped)
            stamped.id
        }
        val saved = stamped.copy(id = id)
        TaskFlowScheduler.scheduleReminder(context, saved)
        syncEngine?.enqueueUpsert(
            recordId = saved.syncId,
            kind = "reminder",
            title = saved.title,
            summary = "${saved.category} • ${saved.priority}",
            payload = CloudRecordMappers.reminderPayload(saved),
            updatedAtMs = now
        )
        return id
    }

    suspend fun toggleReminderComplete(item: ReminderEntity) {
        val now = System.currentTimeMillis()
        val nowCompleted = !item.isCompleted
        val updated = item.copy(
            isCompleted = nowCompleted,
            completedAtMillis = if (nowCompleted) now else null,
            snoozedUntilMillis = null,
            updatedAtMs = now
        )
        db.reminderDao().update(updated)
        syncEngine?.enqueueUpsert(
            recordId = updated.syncId,
            kind = "reminder",
            title = updated.title,
            summary = "${updated.category} • ${updated.priority}",
            payload = CloudRecordMappers.reminderPayload(updated),
            updatedAtMs = now
        )
        if (nowCompleted) {
            TaskFlowScheduler.cancelReminder(context, item.id)
            if (item.recurrence != "NONE") {
                val next = TimeUtils.nextRecurrenceMillis(item.triggerAtMillis, item.recurrence)
                if (next != null) {
                    val recurringNext = item.copy(
                        id = 0,
                        triggerAtMillis = next,
                        isCompleted = false,
                        completedAtMillis = null,
                        snoozedUntilMillis = null,
                        createdAtMillis = now,
                        syncId = newSyncId(),
                        updatedAtMs = now
                    )
                    val newId = db.reminderDao().insert(recurringNext).toInt()
                    val savedNext = recurringNext.copy(id = newId)
                    TaskFlowScheduler.scheduleReminder(context, savedNext)
                    syncEngine?.enqueueUpsert(
                        recordId = savedNext.syncId,
                        kind = "reminder",
                        title = savedNext.title,
                        summary = "${savedNext.category} • ${savedNext.priority}",
                        payload = CloudRecordMappers.reminderPayload(savedNext),
                        updatedAtMs = now
                    )
                }
            }
        } else {
            TaskFlowScheduler.scheduleReminder(context, updated)
        }
    }

    suspend fun snoozeReminder(item: ReminderEntity, minutes: Int = 10) {
        val now = System.currentTimeMillis()
        val updated = item.copy(snoozedUntilMillis = now + minutes * 60_000L, updatedAtMs = now)
        db.reminderDao().update(updated)
        TaskFlowScheduler.scheduleReminder(context, updated)
        syncEngine?.enqueueUpsert(
            recordId = updated.syncId,
            kind = "reminder",
            title = updated.title,
            summary = "${updated.category} • ${updated.priority}",
            payload = CloudRecordMappers.reminderPayload(updated),
            updatedAtMs = now
        )
    }

    suspend fun deleteReminder(id: Int) {
        val existing = db.reminderDao().getById(id)
        TaskFlowScheduler.cancelReminder(context, id)
        db.reminderDao().deleteById(id)
        if (existing != null) {
            softDeleteRecord(
                recordId = existing.syncId,
                kind = "reminder",
                title = existing.title,
                summary = "${existing.category} • ${existing.priority}",
                payload = CloudRecordMappers.reminderPayload(existing)
            )
        }
    }

    // --- Tasks ---
    suspend fun saveTask(item: TaskEntity): Int {
        val now = System.currentTimeMillis()
        val stamped = item.copy(syncId = item.syncId.ifBlank { newSyncId() }, updatedAtMs = now)
        val id = if (stamped.id == 0) {
            db.taskDao().insert(stamped).toInt()
        } else {
            db.taskDao().update(stamped)
            stamped.id
        }
        syncEngine?.enqueueUpsert(
            recordId = stamped.syncId,
            kind = "task",
            title = stamped.title,
            summary = "${stamped.category} • ${stamped.priority}",
            payload = CloudRecordMappers.taskPayload(stamped),
            updatedAtMs = now
        )
        return id
    }

    suspend fun toggleTaskComplete(item: TaskEntity) {
        val now = System.currentTimeMillis()
        val nowCompleted = !item.isCompleted
        val updated = item.copy(
            isCompleted = nowCompleted,
            completedAtMillis = if (nowCompleted) now else null,
            updatedAtMs = now
        )
        db.taskDao().update(updated)
        syncEngine?.enqueueUpsert(
            recordId = updated.syncId,
            kind = "task",
            title = updated.title,
            summary = "${updated.category} • ${updated.priority}",
            payload = CloudRecordMappers.taskPayload(updated),
            updatedAtMs = now
        )
    }

    suspend fun deleteTask(id: Int) {
        val existing = db.taskDao().getById(id)
        db.taskDao().deleteById(id)
        if (existing != null) {
            softDeleteRecord(
                recordId = existing.syncId,
                kind = "task",
                title = existing.title,
                summary = "${existing.category} • ${existing.priority}",
                payload = CloudRecordMappers.taskPayload(existing)
            )
        }
    }

    // --- Alarms ---
    suspend fun saveAlarm(item: AlarmEntity): Int {
        val now = System.currentTimeMillis()
        val stamped = item.copy(syncId = item.syncId.ifBlank { newSyncId() }, updatedAtMs = now)
        val id = if (stamped.id == 0) {
            db.alarmDao().insert(stamped).toInt()
        } else {
            db.alarmDao().update(stamped)
            stamped.id
        }
        val saved = stamped.copy(id = id)
        TaskFlowScheduler.scheduleAlarm(context, saved)
        syncEngine?.enqueueUpsert(
            recordId = saved.syncId,
            kind = "alarm",
            title = saved.label,
            summary = "%02d:%02d".format(saved.hour, saved.minute),
            payload = CloudRecordMappers.alarmPayload(saved),
            updatedAtMs = now
        )
        return id
    }

    suspend fun toggleAlarm(item: AlarmEntity) {
        val now = System.currentTimeMillis()
        val updated = item.copy(isEnabled = !item.isEnabled, updatedAtMs = now)
        db.alarmDao().update(updated)
        TaskFlowScheduler.scheduleAlarm(context, updated)
        syncEngine?.enqueueUpsert(
            recordId = updated.syncId,
            kind = "alarm",
            title = updated.label,
            summary = "%02d:%02d".format(updated.hour, updated.minute),
            payload = CloudRecordMappers.alarmPayload(updated),
            updatedAtMs = now
        )
    }

    suspend fun deleteAlarm(id: Int) {
        val existing = db.alarmDao().getById(id)
        TaskFlowScheduler.cancelAlarm(context, id)
        db.alarmDao().deleteById(id)
        if (existing != null) {
            softDeleteRecord(
                recordId = existing.syncId,
                kind = "alarm",
                title = existing.label,
                summary = "%02d:%02d".format(existing.hour, existing.minute),
                payload = CloudRecordMappers.alarmPayload(existing)
            )
        }
    }

    // --- Calendar Events ---
    suspend fun saveEvent(item: CalendarEventEntity): Int {
        val now = System.currentTimeMillis()
        val stamped = item.copy(syncId = item.syncId.ifBlank { newSyncId() }, updatedAtMs = now)
        val id = if (stamped.id == 0) {
            db.calendarEventDao().insert(stamped).toInt()
        } else {
            db.calendarEventDao().update(stamped)
            stamped.id
        }
        syncEngine?.enqueueUpsert(
            recordId = stamped.syncId,
            kind = "event",
            title = stamped.title,
            summary = stamped.dateKey,
            payload = CloudRecordMappers.eventPayload(stamped),
            updatedAtMs = now
        )
        return id
    }

    suspend fun deleteEvent(id: Int) {
        val existing = db.calendarEventDao().getById(id)
        db.calendarEventDao().deleteById(id)
        if (existing != null) {
            softDeleteRecord(
                recordId = existing.syncId,
                kind = "event",
                title = existing.title,
                summary = existing.dateKey,
                payload = CloudRecordMappers.eventPayload(existing)
            )
        }
    }

    // --- Notes ---
    suspend fun saveNote(item: NoteEntity): Int {
        val now = System.currentTimeMillis()
        val stamped = item.copy(
            updatedAtMillis = now,
            updatedAtMs = now,
            syncId = item.syncId.ifBlank { newSyncId() }
        )
        val id = if (stamped.id == 0) {
            db.noteDao().insert(stamped).toInt()
        } else {
            db.noteDao().update(stamped)
            stamped.id
        }
        syncEngine?.enqueueUpsert(
            recordId = stamped.syncId,
            kind = "note",
            title = stamped.title,
            summary = stamped.content.take(80),
            payload = CloudRecordMappers.notePayload(stamped),
            updatedAtMs = now
        )
        return id
    }

    suspend fun toggleNotePin(item: NoteEntity) {
        val now = System.currentTimeMillis()
        val updated = item.copy(isPinned = !item.isPinned, updatedAtMillis = now, updatedAtMs = now)
        db.noteDao().update(updated)
        syncEngine?.enqueueUpsert(
            recordId = updated.syncId,
            kind = "note",
            title = updated.title,
            summary = updated.content.take(80),
            payload = CloudRecordMappers.notePayload(updated),
            updatedAtMs = now
        )
    }

    suspend fun deleteNote(id: Int) {
        val existing = db.noteDao().getById(id)
        db.noteDao().deleteById(id)
        if (existing != null) {
            softDeleteRecord(
                recordId = existing.syncId,
                kind = "note",
                title = existing.title,
                summary = existing.content.take(80),
                payload = CloudRecordMappers.notePayload(existing)
            )
        }
    }

    // --- Habits ---
    suspend fun saveHabit(item: HabitEntity): Int {
        val now = System.currentTimeMillis()
        val stamped = item.copy(syncId = item.syncId.ifBlank { newSyncId() }, updatedAtMs = now)
        val id = if (stamped.id == 0) {
            db.habitDao().insertHabit(stamped).toInt()
        } else {
            db.habitDao().updateHabit(stamped)
            stamped.id
        }
        val logs = db.habitDao().getLogsForHabit(id)
        syncEngine?.enqueueUpsert(
            recordId = stamped.syncId,
            kind = "habit",
            title = stamped.name,
            summary = "${stamped.targetPerDay}/day",
            payload = CloudRecordMappers.habitPayload(stamped, logs),
            updatedAtMs = now
        )
        return id
    }

    suspend fun deleteHabit(id: Int) {
        val existing = db.habitDao().getHabitById(id)
        val logs = db.habitDao().getLogsForHabit(id)
        db.habitDao().deleteLogsForHabit(id)
        db.habitDao().deleteHabitById(id)
        if (existing != null) {
            softDeleteRecord(
                recordId = existing.syncId,
                kind = "habit",
                title = existing.name,
                summary = "${existing.targetPerDay}/day",
                payload = CloudRecordMappers.habitPayload(existing, logs)
            )
        }
    }

    suspend fun toggleHabitLog(habitId: Int, dateKey: String, currentlyCompleted: Boolean) {
        if (currentlyCompleted) {
            db.habitDao().deleteLog(habitId, dateKey)
        } else {
            db.habitDao().upsertLog(HabitLogEntity(habitId, dateKey, true))
        }
        val habit = db.habitDao().getHabitById(habitId) ?: return
        val now = System.currentTimeMillis()
        val updated = habit.copy(updatedAtMs = now)
        db.habitDao().updateHabit(updated)
        val logs = db.habitDao().getLogsForHabit(habitId)
        syncEngine?.enqueueUpsert(
            recordId = updated.syncId,
            kind = "habit",
            title = updated.name,
            summary = "${updated.targetPerDay}/day",
            payload = CloudRecordMappers.habitPayload(updated, logs),
            updatedAtMs = now
        )
    }

    // --- Focus Sessions ---
    suspend fun recordFocusSession(mode: String, durationMinutes: Int, label: String) {
        val now = System.currentTimeMillis()
        val item = FocusSessionEntity(
            mode = mode,
            durationMinutes = durationMinutes,
            completedAtMillis = now,
            label = label,
            syncId = newSyncId(),
            updatedAtMs = now
        )
        db.focusSessionDao().insert(item)
        syncEngine?.enqueueUpsert(
            recordId = item.syncId,
            kind = "focus_session",
            title = item.label,
            summary = "${item.durationMinutes} min",
            payload = CloudRecordMappers.focusPayload(item),
            updatedAtMs = now
        )
    }

    suspend fun deleteFocusSession(id: Int) {
        val existing = db.focusSessionDao().getById(id)
        db.focusSessionDao().deleteById(id)
        if (existing != null) {
            softDeleteRecord(
                recordId = existing.syncId,
                kind = "focus_session",
                title = existing.label,
                summary = "${existing.durationMinutes} min",
                payload = CloudRecordMappers.focusPayload(existing)
            )
        }
    }

    // --- World Clocks ---
    suspend fun addWorldClock(city: String, country: String, timeZoneId: String) {
        val now = System.currentTimeMillis()
        val item = WorldClockEntity(
            city = city,
            country = country,
            timeZoneId = timeZoneId,
            syncId = newSyncId(),
            updatedAtMs = now
        )
        db.worldClockDao().insert(item)
        syncEngine?.enqueueUpsert(
            recordId = item.syncId,
            kind = "world_clock",
            title = item.city,
            summary = item.country,
            payload = CloudRecordMappers.worldClockPayload(item),
            updatedAtMs = now
        )
    }

    suspend fun deleteWorldClock(id: Int) {
        val existing = db.worldClockDao().getById(id)
        db.worldClockDao().deleteById(id)
        if (existing != null) {
            softDeleteRecord(
                recordId = existing.syncId,
                kind = "world_clock",
                title = existing.city,
                summary = existing.country,
                payload = CloudRecordMappers.worldClockPayload(existing)
            )
        }
    }

    private suspend fun softDeleteRecord(
        recordId: String,
        kind: String,
        title: String,
        summary: String,
        payload: Map<String, Any?>
    ) {
        val now = System.currentTimeMillis()
        if (syncEngine != null) {
            syncEngine.enqueueSoftDelete(recordId, kind, title, summary, payload, now)
        } else {
            db.recentlyDeletedDao().upsert(
                RecentlyDeletedEntity(
                    recordId = recordId,
                    kind = kind,
                    title = title,
                    summary = summary,
                    payloadJson = CloudRecordMappers.mapToJson(payload),
                    deletedAtMs = now
                )
            )
        }
    }

    // --- AI Messages ---
    suspend fun saveAiMessage(isUser: Boolean, text: String, actionSummary: String = "") {
        db.aiMessageDao().insert(
            AiMessageEntity(isUser = isUser, text = text, actionSummary = actionSummary)
        )
    }

    suspend fun clearAiHistory() = db.aiMessageDao().clearAll()

    // --- Backup & Restore ---
    suspend fun exportBackupJson(): String = BackupManager.exportJson(db)

    suspend fun restoreBackupJson(json: String): Int {
        val count = BackupManager.restoreJson(db, json)
        db.reminderDao().getActiveSync().forEach { TaskFlowScheduler.scheduleReminder(context, it) }
        db.alarmDao().getEnabledSync().forEach { TaskFlowScheduler.scheduleAlarm(context, it) }
        // Push restored items to cloud
        val now = System.currentTimeMillis()
        db.reminderDao().getAllSync().forEach {
            syncEngine?.enqueueUpsert(it.syncId, "reminder", it.title, it.category, CloudRecordMappers.reminderPayload(it), now)
        }
        db.taskDao().getAllSync().forEach {
            syncEngine?.enqueueUpsert(it.syncId, "task", it.title, it.category, CloudRecordMappers.taskPayload(it), now)
        }
        db.noteDao().getAllSync().forEach {
            syncEngine?.enqueueUpsert(it.syncId, "note", it.title, it.content.take(80), CloudRecordMappers.notePayload(it), now)
        }
        db.calendarEventDao().getAllSync().forEach {
            syncEngine?.enqueueUpsert(it.syncId, "event", it.title, it.dateKey, CloudRecordMappers.eventPayload(it), now)
        }
        db.alarmDao().getAllSync().forEach {
            syncEngine?.enqueueUpsert(it.syncId, "alarm", it.label, "%02d:%02d".format(it.hour, it.minute), CloudRecordMappers.alarmPayload(it), now)
        }
        return count
    }
}
