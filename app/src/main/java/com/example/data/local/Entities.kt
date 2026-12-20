package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

fun newSyncId(): String = UUID.randomUUID().toString().replace("-", "").take(24)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val triggerAtMillis: Long,
    val recurrence: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY, YEARLY
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val category: String = "Personal",
    val soundKey: String = "default",
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val snoozedUntilMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncId: String = newSyncId(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val dueAtMillis: Long? = null,
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val category: String = "Work",
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncId: String = newSyncId(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val label: String = "Alarm",
    val hour: Int,
    val minute: Int,
    val repeatDaysCsv: String = "", // Calendar.SUNDAY=1 .. Calendar.SATURDAY=7
    val soundKey: String = "default",
    val vibrateEnabled: Boolean = true,
    val snoozeMinutes: Int = 5,
    val isEnabled: Boolean = true,
    val syncId: String = newSyncId(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val dateKey: String, // yyyy-MM-dd
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 10,
    val endMinute: Int = 0,
    val category: String = "Schedule",
    val isImportant: Boolean = false,
    val syncId: String = newSyncId(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val category: String = "General",
    val isPinned: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncId: String = newSyncId(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val iconKey: String = "check",
    val targetPerDay: Int = 1,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val syncId: String = newSyncId(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "dateKey"])
data class HabitLogEntity(
    val habitId: Int,
    val dateKey: String, // yyyy-MM-dd
    val completed: Boolean = true
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val mode: String = "WORK", // STUDY, WORK, BREAK
    val durationMinutes: Int,
    val completedAtMillis: Long = System.currentTimeMillis(),
    val label: String = "Focus Session",
    val syncId: String = newSyncId(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "world_clocks")
data class WorldClockEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val city: String,
    val country: String,
    val timeZoneId: String,
    val sortOrder: Int = 0,
    val syncId: String = newSyncId(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val isUser: Boolean,
    val text: String,
    val actionSummary: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "pending_sync")
data class PendingSyncEntity(
    @PrimaryKey val recordId: String,
    val kind: String, // note, reminder, task, event, habit, alarm, focus_session, world_clock
    val action: String, // UPSERT, SOFT_DELETE, RESTORE, PERMANENT_DELETE
    val title: String,
    val summary: String = "",
    val payloadJson: String = "{}",
    val deletedAtMs: Long = 0L,
    val clientUpdatedAtMs: Long = System.currentTimeMillis(),
    val retryCount: Int = 0
)

@Entity(tableName = "recently_deleted")
data class RecentlyDeletedEntity(
    @PrimaryKey val recordId: String,
    val kind: String,
    val title: String,
    val summary: String = "",
    val payloadJson: String = "{}",
    val deletedAtMs: Long = System.currentTimeMillis()
)
