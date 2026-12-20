package com.example.data.local

import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

    suspend fun exportJson(db: TaskFlowDatabase): String {
        val root = JSONObject()
        root.put("app", "TaskFlow")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        val reminders = JSONArray()
        db.reminderDao().getAllSync().forEach { r ->
            reminders.put(JSONObject().apply {
                put("title", r.title)
                put("description", r.description)
                put("triggerAtMillis", r.triggerAtMillis)
                put("recurrence", r.recurrence)
                put("priority", r.priority)
                put("category", r.category)
                put("soundKey", r.soundKey)
                put("isCompleted", r.isCompleted)
                put("completedAtMillis", r.completedAtMillis ?: JSONObject.NULL)
                put("createdAtMillis", r.createdAtMillis)
                put("syncId", r.syncId)
                put("updatedAtMs", r.updatedAtMs)
            })
        }
        root.put("reminders", reminders)

        val tasks = JSONArray()
        db.taskDao().getAllSync().forEach { t ->
            tasks.put(JSONObject().apply {
                put("title", t.title)
                put("description", t.description)
                put("dueAtMillis", t.dueAtMillis ?: JSONObject.NULL)
                put("priority", t.priority)
                put("category", t.category)
                put("isCompleted", t.isCompleted)
                put("completedAtMillis", t.completedAtMillis ?: JSONObject.NULL)
                put("createdAtMillis", t.createdAtMillis)
                put("syncId", t.syncId)
                put("updatedAtMs", t.updatedAtMs)
            })
        }
        root.put("tasks", tasks)

        val alarms = JSONArray()
        db.alarmDao().getAllSync().forEach { a ->
            alarms.put(JSONObject().apply {
                put("label", a.label)
                put("hour", a.hour)
                put("minute", a.minute)
                put("repeatDaysCsv", a.repeatDaysCsv)
                put("soundKey", a.soundKey)
                put("vibrateEnabled", a.vibrateEnabled)
                put("snoozeMinutes", a.snoozeMinutes)
                put("isEnabled", a.isEnabled)
                put("syncId", a.syncId)
                put("updatedAtMs", a.updatedAtMs)
            })
        }
        root.put("alarms", alarms)

        val events = JSONArray()
        db.calendarEventDao().getAllSync().forEach { e ->
            events.put(JSONObject().apply {
                put("title", e.title)
                put("description", e.description)
                put("dateKey", e.dateKey)
                put("startHour", e.startHour)
                put("startMinute", e.startMinute)
                put("endHour", e.endHour)
                put("endMinute", e.endMinute)
                put("category", e.category)
                put("isImportant", e.isImportant)
                put("syncId", e.syncId)
                put("updatedAtMs", e.updatedAtMs)
            })
        }
        root.put("events", events)

        val notes = JSONArray()
        db.noteDao().getAllSync().forEach { n ->
            notes.put(JSONObject().apply {
                put("title", n.title)
                put("content", n.content)
                put("category", n.category)
                put("isPinned", n.isPinned)
                put("updatedAtMillis", n.updatedAtMillis)
                put("createdAtMillis", n.createdAtMillis)
                put("syncId", n.syncId)
                put("updatedAtMs", n.updatedAtMs)
            })
        }
        root.put("notes", notes)

        val habits = JSONArray()
        val logsByHabit = db.habitDao().getAllLogsSync().groupBy { it.habitId }
        db.habitDao().getAllHabitsSync().forEach { h ->
            val logArr = JSONArray()
            logsByHabit[h.id].orEmpty().filter { it.completed }.forEach { logArr.put(it.dateKey) }
            habits.put(JSONObject().apply {
                put("name", h.name)
                put("iconKey", h.iconKey)
                put("targetPerDay", h.targetPerDay)
                put("createdAtMillis", h.createdAtMillis)
                put("completedDates", logArr)
                put("syncId", h.syncId)
                put("updatedAtMs", h.updatedAtMs)
            })
        }
        root.put("habits", habits)

        val sessions = JSONArray()
        db.focusSessionDao().getAllSync().forEach { s ->
            sessions.put(JSONObject().apply {
                put("mode", s.mode)
                put("durationMinutes", s.durationMinutes)
                put("completedAtMillis", s.completedAtMillis)
                put("label", s.label)
                put("syncId", s.syncId)
                put("updatedAtMs", s.updatedAtMs)
            })
        }
        root.put("focusSessions", sessions)

        val clocks = JSONArray()
        db.worldClockDao().getAllSync().forEach { c ->
            clocks.put(JSONObject().apply {
                put("city", c.city)
                put("country", c.country)
                put("timeZoneId", c.timeZoneId)
                put("sortOrder", c.sortOrder)
                put("syncId", c.syncId)
                put("updatedAtMs", c.updatedAtMs)
            })
        }
        root.put("worldClocks", clocks)

        return root.toString(2)
    }

    suspend fun restoreJson(db: TaskFlowDatabase, jsonText: String): Int {
        val root = JSONObject(jsonText)
        if (root.optString("app") != "TaskFlow") {
            throw IllegalArgumentException("Not a valid TaskFlow backup file.")
        }
        val now = System.currentTimeMillis()
        var restoredCount = 0

        root.optJSONArray("reminders")?.let { arr ->
            db.reminderDao().clearAll()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.reminderDao().insert(
                    ReminderEntity(
                        title = o.getString("title"),
                        description = o.optString("description"),
                        triggerAtMillis = o.getLong("triggerAtMillis"),
                        recurrence = o.optString("recurrence", "NONE"),
                        priority = o.optString("priority", "MEDIUM"),
                        category = o.optString("category", "Personal"),
                        soundKey = o.optString("soundKey", "default"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAtMillis = if (o.isNull("completedAtMillis")) null else o.optLong("completedAtMillis"),
                        createdAtMillis = o.optLong("createdAtMillis", now),
                        syncId = o.optString("syncId").ifBlank { newSyncId() },
                        updatedAtMs = o.optLong("updatedAtMs", now)
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("tasks")?.let { arr ->
            db.taskDao().clearAll()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.taskDao().insert(
                    TaskEntity(
                        title = o.getString("title"),
                        description = o.optString("description"),
                        dueAtMillis = if (o.isNull("dueAtMillis")) null else o.optLong("dueAtMillis"),
                        priority = o.optString("priority", "MEDIUM"),
                        category = o.optString("category", "Work"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAtMillis = if (o.isNull("completedAtMillis")) null else o.optLong("completedAtMillis"),
                        createdAtMillis = o.optLong("createdAtMillis", now),
                        syncId = o.optString("syncId").ifBlank { newSyncId() },
                        updatedAtMs = o.optLong("updatedAtMs", now)
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("alarms")?.let { arr ->
            db.alarmDao().clearAll()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.alarmDao().insert(
                    AlarmEntity(
                        label = o.optString("label", "Alarm"),
                        hour = o.getInt("hour"),
                        minute = o.getInt("minute"),
                        repeatDaysCsv = o.optString("repeatDaysCsv"),
                        soundKey = o.optString("soundKey", "default"),
                        vibrateEnabled = o.optBoolean("vibrateEnabled", true),
                        snoozeMinutes = o.optInt("snoozeMinutes", 5),
                        isEnabled = o.optBoolean("isEnabled", true),
                        syncId = o.optString("syncId").ifBlank { newSyncId() },
                        updatedAtMs = o.optLong("updatedAtMs", now)
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("events")?.let { arr ->
            db.calendarEventDao().clearAll()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.calendarEventDao().insert(
                    CalendarEventEntity(
                        title = o.getString("title"),
                        description = o.optString("description"),
                        dateKey = o.getString("dateKey"),
                        startHour = o.optInt("startHour", 9),
                        startMinute = o.optInt("startMinute", 0),
                        endHour = o.optInt("endHour", 10),
                        endMinute = o.optInt("endMinute", 0),
                        category = o.optString("category", "Schedule"),
                        isImportant = o.optBoolean("isImportant", false),
                        syncId = o.optString("syncId").ifBlank { newSyncId() },
                        updatedAtMs = o.optLong("updatedAtMs", now)
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("notes")?.let { arr ->
            db.noteDao().clearAll()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.noteDao().insert(
                    NoteEntity(
                        title = o.getString("title"),
                        content = o.optString("content"),
                        category = o.optString("category", "General"),
                        isPinned = o.optBoolean("isPinned", false),
                        updatedAtMillis = o.optLong("updatedAtMillis", now),
                        createdAtMillis = o.optLong("createdAtMillis", now),
                        syncId = o.optString("syncId").ifBlank { newSyncId() },
                        updatedAtMs = o.optLong("updatedAtMs", now)
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("habits")?.let { arr ->
            db.habitDao().clearLogs()
            db.habitDao().clearHabits()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val newId = db.habitDao().insertHabit(
                    HabitEntity(
                        name = o.getString("name"),
                        iconKey = o.optString("iconKey", "check"),
                        targetPerDay = o.optInt("targetPerDay", 1),
                        createdAtMillis = o.optLong("createdAtMillis", now),
                        syncId = o.optString("syncId").ifBlank { newSyncId() },
                        updatedAtMs = o.optLong("updatedAtMs", now)
                    )
                ).toInt()
                o.optJSONArray("completedDates")?.let { dates ->
                    for (j in 0 until dates.length()) {
                        db.habitDao().upsertLog(HabitLogEntity(newId, dates.getString(j), true))
                    }
                }
                restoredCount++
            }
        }

        root.optJSONArray("focusSessions")?.let { arr ->
            db.focusSessionDao().clearAll()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.focusSessionDao().insert(
                    FocusSessionEntity(
                        mode = o.optString("mode", "WORK"),
                        durationMinutes = o.optInt("durationMinutes", 25),
                        completedAtMillis = o.optLong("completedAtMillis", now),
                        label = o.optString("label", "Focus Session"),
                        syncId = o.optString("syncId").ifBlank { newSyncId() },
                        updatedAtMs = o.optLong("updatedAtMs", now)
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("worldClocks")?.let { arr ->
            db.worldClockDao().clearAll()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.worldClockDao().insert(
                    WorldClockEntity(
                        city = o.getString("city"),
                        country = o.getString("country"),
                        timeZoneId = o.getString("timeZoneId"),
                        sortOrder = o.optInt("sortOrder", i),
                        syncId = o.optString("syncId").ifBlank { newSyncId() },
                        updatedAtMs = o.optLong("updatedAtMs", now)
                    )
                )
                restoredCount++
            }
        }

        return restoredCount
    }
}
