package com.example.data.cloud

import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.data.local.RecentlyDeletedEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.WorldClockEntity
import org.json.JSONArray
import org.json.JSONObject

object SyncRules {
    /**
     * Last-write-wins merge rule. Returns true when an incoming remote timestamp
     * is newer than or equal to the local timestamp.
     */
    fun shouldOverwriteLocal(localUpdatedAtMs: Long, remoteUpdatedAtMs: Long): Boolean {
        return remoteUpdatedAtMs >= localUpdatedAtMs
    }

    /**
     * Filters recently deleted items strictly to the 30-day retention window.
     */
    fun filterWithinRetentionWindow(
        items: List<RecentlyDeletedEntity>,
        nowMs: Long,
        retentionMs: Long = RETENTION_30_DAYS_MS
    ): List<RecentlyDeletedEntity> {
        val cutoff = nowMs - retentionMs
        return items.filter { it.deletedAtMs >= cutoff }
    }

    /**
     * Whole days remaining before permanent auto-purge (clamped to 0..30).
     */
    fun daysRemainingInTrash(
        deletedAtMs: Long,
        nowMs: Long,
        retentionMs: Long = RETENTION_30_DAYS_MS
    ): Int {
        val expiresAt = deletedAtMs + retentionMs
        val remainingMs = (expiresAt - nowMs).coerceAtLeast(0L)
        val dayMs = 24L * 60L * 60L * 1000L
        return ((remainingMs + dayMs - 1L) / dayMs).toInt().coerceIn(0, 30)
    }
}

object CloudRecordMappers {

    fun mapToJson(map: Map<String, Any?>): String {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            when (v) {
                null -> Unit
                is Boolean, is Int, is Long, is Double, is String -> obj.put(k, v)
                is Number -> obj.put(k, v.toLong())
                is List<*> -> obj.put(k, JSONArray(v.filterNotNull()))
                else -> obj.put(k, v.toString())
            }
        }
        return obj.toString()
    }

    fun jsonToMap(json: String): Map<String, Any?> {
        if (json.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, Any?>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.opt(key)
                if (value == null || value == JSONObject.NULL) continue
                when (value) {
                    is JSONArray -> {
                        val list = mutableListOf<String>()
                        for (i in 0 until value.length()) {
                            list.add(value.optString(i))
                        }
                        result[key] = list
                    }
                    else -> result[key] = value
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun Map<String, Any?>.str(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.lng(key: String, default: Long = 0L): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<String, Any?>.lngOrNull(key: String): Long? =
        (this[key] as? Number)?.toLong()

    private fun Map<String, Any?>.int(key: String, default: Int = 0): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.bool(key: String, default: Boolean = false): Boolean =
        (this[key] as? Boolean) ?: default

    // --- Entity -> Native Firestore Payload Map (no nulls, no JSON strings) ---

    fun reminderPayload(e: ReminderEntity): Map<String, Any?> = buildMap {
        put("title", e.title)
        put("description", e.description)
        put("triggerAtMillis", e.triggerAtMillis)
        put("recurrence", e.recurrence)
        put("priority", e.priority)
        put("category", e.category)
        put("soundKey", e.soundKey)
        put("completed", e.isCompleted)
        e.completedAtMillis?.let { put("completedAtMillis", it) }
        e.snoozedUntilMillis?.let { put("snoozedUntilMillis", it) }
        put("createdAtMillis", e.createdAtMillis)
    }

    fun taskPayload(e: TaskEntity): Map<String, Any?> = buildMap {
        put("title", e.title)
        put("description", e.description)
        e.dueAtMillis?.let { put("dueAtMillis", it) }
        put("priority", e.priority)
        put("category", e.category)
        put("completed", e.isCompleted)
        e.completedAtMillis?.let { put("completedAtMillis", it) }
        put("createdAtMillis", e.createdAtMillis)
    }

    fun alarmPayload(e: AlarmEntity): Map<String, Any?> = mapOf(
        "label" to e.label,
        "hour" to e.hour,
        "minute" to e.minute,
        "repeatDaysCsv" to e.repeatDaysCsv,
        "soundKey" to e.soundKey,
        "vibrateEnabled" to e.vibrateEnabled,
        "snoozeMinutes" to e.snoozeMinutes,
        "enabled" to e.isEnabled
    )

    fun eventPayload(e: CalendarEventEntity): Map<String, Any?> = mapOf(
        "title" to e.title,
        "description" to e.description,
        "dateKey" to e.dateKey,
        "startHour" to e.startHour,
        "startMinute" to e.startMinute,
        "endHour" to e.endHour,
        "endMinute" to e.endMinute,
        "category" to e.category,
        "important" to e.isImportant
    )

    fun notePayload(e: NoteEntity): Map<String, Any?> = mapOf(
        "title" to e.title,
        "content" to e.content,
        "category" to e.category,
        "pinned" to e.isPinned,
        "updatedAtMillis" to e.updatedAtMillis,
        "createdAtMillis" to e.createdAtMillis
    )

    fun habitPayload(e: HabitEntity, logs: List<HabitLogEntity> = emptyList()): Map<String, Any?> = mapOf(
        "name" to e.name,
        "iconKey" to e.iconKey,
        "targetPerDay" to e.targetPerDay,
        "createdAtMillis" to e.createdAtMillis,
        "completedDatesCsv" to logs.filter { it.completed }.joinToString(",") { it.dateKey }.take(2000)
    )

    fun focusPayload(e: FocusSessionEntity): Map<String, Any?> = mapOf(
        "mode" to e.mode,
        "durationMinutes" to e.durationMinutes,
        "completedAtMillis" to e.completedAtMillis,
        "label" to e.label
    )

    fun worldClockPayload(e: WorldClockEntity): Map<String, Any?> = mapOf(
        "city" to e.city,
        "country" to e.country,
        "timeZoneId" to e.timeZoneId,
        "sortOrder" to e.sortOrder
    )

    // --- Native Map -> Entity ---

    fun toReminder(syncId: String, payload: Map<String, Any?>, updatedAtMs: Long, existingId: Int = 0): ReminderEntity =
        ReminderEntity(
            id = existingId,
            title = payload.str("title", "Reminder"),
            description = payload.str("description"),
            triggerAtMillis = payload.lng("triggerAtMillis", System.currentTimeMillis()),
            recurrence = payload.str("recurrence", "NONE"),
            priority = payload.str("priority", "MEDIUM"),
            category = payload.str("category", "Personal"),
            soundKey = payload.str("soundKey", "default"),
            isCompleted = payload.bool("completed", false),
            completedAtMillis = payload.lngOrNull("completedAtMillis"),
            snoozedUntilMillis = payload.lngOrNull("snoozedUntilMillis"),
            createdAtMillis = payload.lng("createdAtMillis", updatedAtMs),
            syncId = syncId,
            updatedAtMs = updatedAtMs
        )

    fun toTask(syncId: String, payload: Map<String, Any?>, updatedAtMs: Long, existingId: Int = 0): TaskEntity =
        TaskEntity(
            id = existingId,
            title = payload.str("title", "Task"),
            description = payload.str("description"),
            dueAtMillis = payload.lngOrNull("dueAtMillis"),
            priority = payload.str("priority", "MEDIUM"),
            category = payload.str("category", "Work"),
            isCompleted = payload.bool("completed", false),
            completedAtMillis = payload.lngOrNull("completedAtMillis"),
            createdAtMillis = payload.lng("createdAtMillis", updatedAtMs),
            syncId = syncId,
            updatedAtMs = updatedAtMs
        )

    fun toAlarm(syncId: String, payload: Map<String, Any?>, updatedAtMs: Long, existingId: Int = 0): AlarmEntity =
        AlarmEntity(
            id = existingId,
            label = payload.str("label", "Alarm"),
            hour = payload.int("hour", 7),
            minute = payload.int("minute", 0),
            repeatDaysCsv = payload.str("repeatDaysCsv"),
            soundKey = payload.str("soundKey", "default"),
            vibrateEnabled = payload.bool("vibrateEnabled", true),
            snoozeMinutes = payload.int("snoozeMinutes", 5),
            isEnabled = payload.bool("enabled", true),
            syncId = syncId,
            updatedAtMs = updatedAtMs
        )

    fun toEvent(syncId: String, payload: Map<String, Any?>, updatedAtMs: Long, existingId: Int = 0): CalendarEventEntity =
        CalendarEventEntity(
            id = existingId,
            title = payload.str("title", "Event"),
            description = payload.str("description"),
            dateKey = payload.str("dateKey", ""),
            startHour = payload.int("startHour", 9),
            startMinute = payload.int("startMinute", 0),
            endHour = payload.int("endHour", 10),
            endMinute = payload.int("endMinute", 0),
            category = payload.str("category", "Schedule"),
            isImportant = payload.bool("important", false),
            syncId = syncId,
            updatedAtMs = updatedAtMs
        )

    fun toNote(syncId: String, payload: Map<String, Any?>, updatedAtMs: Long, existingId: Int = 0): NoteEntity =
        NoteEntity(
            id = existingId,
            title = payload.str("title", "Note"),
            content = payload.str("content"),
            category = payload.str("category", "General"),
            isPinned = payload.bool("pinned", false),
            updatedAtMillis = payload.lng("updatedAtMillis", updatedAtMs),
            createdAtMillis = payload.lng("createdAtMillis", updatedAtMs),
            syncId = syncId,
            updatedAtMs = updatedAtMs
        )

    fun toHabit(syncId: String, payload: Map<String, Any?>, updatedAtMs: Long, existingId: Int = 0): Pair<HabitEntity, List<String>> {
        val dates = payload.str("completedDatesCsv")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return HabitEntity(
            id = existingId,
            name = payload.str("name", "Habit"),
            iconKey = payload.str("iconKey", "check"),
            targetPerDay = payload.int("targetPerDay", 1),
            createdAtMillis = payload.lng("createdAtMillis", updatedAtMs),
            syncId = syncId,
            updatedAtMs = updatedAtMs
        ) to dates
    }

    fun toFocus(syncId: String, payload: Map<String, Any?>, updatedAtMs: Long, existingId: Int = 0): FocusSessionEntity =
        FocusSessionEntity(
            id = existingId,
            mode = payload.str("mode", "WORK"),
            durationMinutes = payload.int("durationMinutes", 25),
            completedAtMillis = payload.lng("completedAtMillis", updatedAtMs),
            label = payload.str("label", "Focus Session"),
            syncId = syncId,
            updatedAtMs = updatedAtMs
        )

    fun toWorldClock(syncId: String, payload: Map<String, Any?>, updatedAtMs: Long, existingId: Int = 0): WorldClockEntity =
        WorldClockEntity(
            id = existingId,
            city = payload.str("city"),
            country = payload.str("country"),
            timeZoneId = payload.str("timeZoneId", "Asia/Kolkata"),
            sortOrder = payload.int("sortOrder", 0),
            syncId = syncId,
            updatedAtMs = updatedAtMs
        )
}
