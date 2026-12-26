package com.example.data.local

import com.example.util.TimeUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

data class SubtaskItem(
    val id: String,
    val title: String,
    val done: Boolean = false
)

data class TaskMeta(
    val subtasks: List<SubtaskItem> = emptyList(),
    val startDateMillis: Long? = null,
    val recurrence: String = "NONE", // NONE, DAILY, WEEKLY, MONTHLY
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val linkedNoteId: Int? = null,
    val completedAtMillis: Long? = null
) {
    fun subtaskProgress(): Float =
        if (subtasks.isEmpty()) 0f else subtasks.count { it.done }.toFloat() / subtasks.size.toFloat()
}

data class FileAttachmentItem(
    val uri: String,
    val displayName: String
)

data class NoteMeta(
    val isFavorite: Boolean = false,
    val folder: String = "General",
    val tagsCsv: String = "",
    val fileAttachments: List<FileAttachmentItem> = emptyList()
)

data class HabitMeta(
    val description: String = "",
    val category: String = "Health",
    val scheduleDaysCsv: String = "1,2,3,4,5,6,7", // 1=Sun..7=Sat (Calendar.DAY_OF_WEEK)
    val goalTarget: Int = 1,
    val challengeDays: Int = 0 // 0=None, 7=7-day, 30=30-day
)

data class AlarmHistoryEntry(
    val id: String,
    val alarmId: Int,
    val label: String,
    val event: String, // Fired, Snoozed, Dismissed
    val timestampMs: Long
)

data class BedtimeSchedule(
    val enabled: Boolean = false,
    val bedHour: Int = 22,
    val bedMinute: Int = 30,
    val wakeHour: Int = 6,
    val wakeMinute: Int = 30,
    val soundKey: String = "alarm_sun_on_the_sill"
)

data class CustomMultiTimer(
    val id: String,
    val label: String,
    val totalSeconds: Long,
    val remainingSeconds: Long,
    val isRunning: Boolean = false,
    val soundKey: String = "reminder_rapid_beep",
    val repeat: Boolean = false,
    val isFinished: Boolean = false
)

object BrahmastraCodec {

    // --- TaskMeta ---
    fun decodeTaskMetaMap(json: String): Map<Int, TaskMeta> = runCatching {
        val root = JSONObject(json.ifBlank { "{}" })
        buildMap {
            root.keys().forEach { key ->
                val id = key.toIntOrNull() ?: return@forEach
                val obj = root.optJSONObject(key) ?: return@forEach
                val subArr = obj.optJSONArray("subtasks") ?: JSONArray()
                val subtasks = buildList {
                    for (i in 0 until subArr.length()) {
                        val s = subArr.optJSONObject(i) ?: continue
                        val title = s.optString("title", "").trim()
                        if (title.isNotEmpty()) {
                            add(
                                SubtaskItem(
                                    id = s.optString("id", "st_${i}_${System.nanoTime()}"),
                                    title = title,
                                    done = s.optBoolean("done", false)
                                )
                            )
                        }
                    }
                }
                put(
                    id,
                    TaskMeta(
                        subtasks = subtasks,
                        startDateMillis = if (obj.has("startDateMillis") && !obj.isNull("startDateMillis")) obj.optLong("startDateMillis") else null,
                        recurrence = obj.optString("recurrence", "NONE").ifBlank { "NONE" },
                        isFavorite = obj.optBoolean("isFavorite", false),
                        isPinned = obj.optBoolean("isPinned", false),
                        linkedNoteId = if (obj.has("linkedNoteId") && !obj.isNull("linkedNoteId")) obj.optInt("linkedNoteId") else null,
                        completedAtMillis = if (obj.has("completedAtMillis") && !obj.isNull("completedAtMillis")) obj.optLong("completedAtMillis") else null
                    )
                )
            }
        }
    }.getOrDefault(emptyMap())

    fun encodeTaskMetaMap(map: Map<Int, TaskMeta>): String {
        val root = JSONObject()
        map.forEach { (id, meta) ->
            val obj = JSONObject()
            val subArr = JSONArray()
            meta.subtasks.forEach { s ->
                subArr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("title", s.title)
                        put("done", s.done)
                    }
                )
            }
            obj.put("subtasks", subArr)
            meta.startDateMillis?.let { obj.put("startDateMillis", it) }
            obj.put("recurrence", meta.recurrence)
            obj.put("isFavorite", meta.isFavorite)
            obj.put("isPinned", meta.isPinned)
            meta.linkedNoteId?.let { obj.put("linkedNoteId", it) }
            meta.completedAtMillis?.let { obj.put("completedAtMillis", it) }
            root.put(id.toString(), obj)
        }
        return root.toString()
    }

    // --- NoteMeta ---
    fun decodeNoteMetaMap(json: String): Map<Int, NoteMeta> = runCatching {
        val root = JSONObject(json.ifBlank { "{}" })
        buildMap {
            root.keys().forEach { key ->
                val id = key.toIntOrNull() ?: return@forEach
                val obj = root.optJSONObject(key) ?: return@forEach
                val filesArr = obj.optJSONArray("files") ?: JSONArray()
                val files = buildList {
                    for (i in 0 until filesArr.length()) {
                        val f = filesArr.optJSONObject(i) ?: continue
                        val uri = f.optString("uri", "")
                        if (uri.isNotBlank()) {
                            add(FileAttachmentItem(uri = uri, displayName = f.optString("name", "Attachment")))
                        }
                    }
                }
                put(
                    id,
                    NoteMeta(
                        isFavorite = obj.optBoolean("isFavorite", false),
                        folder = obj.optString("folder", "General").ifBlank { "General" },
                        tagsCsv = obj.optString("tagsCsv", ""),
                        fileAttachments = files
                    )
                )
            }
        }
    }.getOrDefault(emptyMap())

    fun encodeNoteMetaMap(map: Map<Int, NoteMeta>): String {
        val root = JSONObject()
        map.forEach { (id, meta) ->
            val obj = JSONObject()
            obj.put("isFavorite", meta.isFavorite)
            obj.put("folder", meta.folder)
            obj.put("tagsCsv", meta.tagsCsv)
            val arr = JSONArray()
            meta.fileAttachments.forEach { f ->
                arr.put(JSONObject().apply {
                    put("uri", f.uri)
                    put("name", f.displayName)
                })
            }
            obj.put("files", arr)
            root.put(id.toString(), obj)
        }
        return root.toString()
    }

    // --- HabitMeta ---
    fun decodeHabitMetaMap(json: String): Map<Int, HabitMeta> = runCatching {
        val root = JSONObject(json.ifBlank { "{}" })
        buildMap {
            root.keys().forEach { key ->
                val id = key.toIntOrNull() ?: return@forEach
                val obj = root.optJSONObject(key) ?: return@forEach
                put(
                    id,
                    HabitMeta(
                        description = obj.optString("description", ""),
                        category = obj.optString("category", "Health").ifBlank { "Health" },
                        scheduleDaysCsv = obj.optString("scheduleDaysCsv", "1,2,3,4,5,6,7"),
                        goalTarget = obj.optInt("goalTarget", 1).coerceAtLeast(1),
                        challengeDays = obj.optInt("challengeDays", 0)
                    )
                )
            }
        }
    }.getOrDefault(emptyMap())

    fun encodeHabitMetaMap(map: Map<Int, HabitMeta>): String {
        val root = JSONObject()
        map.forEach { (id, meta) ->
            val obj = JSONObject().apply {
                put("description", meta.description)
                put("category", meta.category)
                put("scheduleDaysCsv", meta.scheduleDaysCsv)
                put("goalTarget", meta.goalTarget)
                put("challengeDays", meta.challengeDays)
            }
            root.put(id.toString(), obj)
        }
        return root.toString()
    }

    // --- Alarm History ---
    fun decodeAlarmHistory(json: String): List<AlarmHistoryEntry> = runCatching {
        val arr = JSONArray(json.ifBlank { "[]" })
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    AlarmHistoryEntry(
                        id = obj.optString("id", "ah_$i"),
                        alarmId = obj.optInt("alarmId", 0),
                        label = obj.optString("label", "Alarm"),
                        event = obj.optString("event", "Fired"),
                        timestampMs = obj.optLong("timestampMs", 0L)
                    )
                )
            }
        }.sortedByDescending { it.timestampMs }
    }.getOrDefault(emptyList())

    fun encodeAlarmHistory(list: List<AlarmHistoryEntry>): String {
        val arr = JSONArray()
        list.take(50).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("alarmId", e.alarmId)
                put("label", e.label)
                put("event", e.event)
                put("timestampMs", e.timestampMs)
            })
        }
        return arr.toString()
    }

    // --- Bedtime Schedule ---
    fun decodeBedtime(json: String): BedtimeSchedule = runCatching {
        val obj = JSONObject(json.ifBlank { "{}" })
        BedtimeSchedule(
            enabled = obj.optBoolean("enabled", false),
            bedHour = obj.optInt("bedHour", 22).coerceIn(0, 23),
            bedMinute = obj.optInt("bedMinute", 30).coerceIn(0, 59),
            wakeHour = obj.optInt("wakeHour", 6).coerceIn(0, 23),
            wakeMinute = obj.optInt("wakeMinute", 30).coerceIn(0, 59),
            soundKey = obj.optString("soundKey", "alarm_sun_on_the_sill").ifBlank { "alarm_sun_on_the_sill" }
        )
    }.getOrDefault(BedtimeSchedule())

    fun encodeBedtime(b: BedtimeSchedule): String = JSONObject().apply {
        put("enabled", b.enabled)
        put("bedHour", b.bedHour)
        put("bedMinute", b.bedMinute)
        put("wakeHour", b.wakeHour)
        put("wakeMinute", b.wakeMinute)
        put("soundKey", b.soundKey)
    }.toString()

    // --- Multi Timers ---
    fun decodeMultiTimers(json: String): List<CustomMultiTimer> = runCatching {
        val arr = JSONArray(json.ifBlank { "[]" })
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val total = obj.optLong("totalSeconds", 300L).coerceAtLeast(1L)
                add(
                    CustomMultiTimer(
                        id = obj.optString("id", "mt_$i"),
                        label = obj.optString("label", "Timer"),
                        totalSeconds = total,
                        remainingSeconds = obj.optLong("remainingSeconds", total).coerceIn(0L, total),
                        isRunning = false,
                        soundKey = obj.optString("soundKey", "reminder_rapid_beep").ifBlank { "reminder_rapid_beep" },
                        repeat = obj.optBoolean("repeat", false),
                        isFinished = false
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun encodeMultiTimers(list: List<CustomMultiTimer>): String {
        val arr = JSONArray()
        list.take(12).forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("label", t.label)
                put("totalSeconds", t.totalSeconds)
                put("remainingSeconds", t.remainingSeconds)
                put("soundKey", t.soundKey)
                put("repeat", t.repeat)
            })
        }
        return arr.toString()
    }
}

object BrahmastraAnalytics {

    /** Computes longest consecutive daily streak from a set of yyyy-MM-dd keys. */
    fun computeLongestStreak(completedDateKeys: Set<String>): Int {
        if (completedDateKeys.isEmpty()) return 0
        val sortedDays = completedDateKeys.mapNotNull { key ->
            runCatching {
                val cal = TimeUtils.parseDateKey(key)
                cal.set(Calendar.HOUR_OF_DAY, 12)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                (cal.timeInMillis / 86_400_000L)
            }.getOrNull()
        }.distinct().sorted()
        if (sortedDays.isEmpty()) return 0
        var best = 1
        var current = 1
        for (i in 1 until sortedDays.size) {
            if (sortedDays[i] == sortedDays[i - 1] + 1L) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    /** Computes live 0..100 Daily Productivity Score across real user records. */
    fun computeProductivityScore(
        tasksCompleted: Int,
        tasksTotal: Int,
        remindersCompleted: Int,
        remindersTotal: Int,
        habitsDoneToday: Int,
        habitsTotal: Int,
        focusMinutesToday: Int,
        focusTargetMinutes: Int
    ): Int {
        var weightSum = 0f
        var earned = 0f

        if (tasksTotal > 0) {
            weightSum += 35f
            earned += 35f * (tasksCompleted.toFloat() / tasksTotal).coerceIn(0f, 1f)
        }
        if (remindersTotal > 0) {
            weightSum += 20f
            earned += 20f * (remindersCompleted.toFloat() / remindersTotal).coerceIn(0f, 1f)
        }
        if (habitsTotal > 0) {
            weightSum += 25f
            earned += 25f * (habitsDoneToday.toFloat() / habitsTotal).coerceIn(0f, 1f)
        }
        if (focusTargetMinutes > 0 && focusMinutesToday > 0) {
            weightSum += 20f
            earned += 20f * (focusMinutesToday.toFloat() / focusTargetMinutes).coerceIn(0f, 1f)
        } else if (weightSum == 0f) {
            return 0
        }
        return ((earned / weightSum) * 100f).toInt().coerceIn(0, 100)
    }

    /** Formats time difference between two IANA timezones, e.g. "-5h 30m" or "Same time". */
    fun timeDifferenceBetweenZones(fromTzId: String, toTzId: String, atMillis: Long = System.currentTimeMillis()): String {
        val fromOff = TimeZone.getTimeZone(fromTzId).getOffset(atMillis)
        val toOff = TimeZone.getTimeZone(toTzId).getOffset(atMillis)
        val diffMin = (toOff - fromOff) / 60_000
        if (diffMin == 0) return "Same time"
        val sign = if (diffMin > 0) "+" else "-"
        val absMin = abs(diffMin)
        val hrs = absMin / 60
        val mins = absMin % 60
        return if (mins == 0) "$sign${hrs}h" else "$sign${hrs}h ${mins}m"
    }

    /** Extracts clean action items from checklist lines or imperative sentences in a note. */
    fun extractActionItems(noteBody: String): List<String> {
        val actionVerbs = listOf("buy", "call", "email", "send", "finish", "complete", "submit", "book", "pay", "check", "review", "prepare", "write", "read", "study", "plan", "schedule", "meet", "update", "fix")
        return noteBody.lines().mapNotNull { raw ->
            val trimmed = raw.trim()
            when {
                trimmed.startsWith("☐ ") -> trimmed.removePrefix("☐ ").trim().takeIf { it.isNotBlank() }
                trimmed.startsWith("- [ ] ") -> trimmed.removePrefix("- [ ] ").trim().takeIf { it.isNotBlank() }
                trimmed.startsWith("• ") -> {
                    val body = trimmed.removePrefix("• ").trim()
                    val firstWord = body.substringBefore(' ').lowercase()
                    if (firstWord in actionVerbs) body else null
                }
                else -> {
                    val firstWord = trimmed.substringBefore(' ').lowercase()
                    if (firstWord in actionVerbs && trimmed.length in 5..90) trimmed else null
                }
            }
        }.distinct().take(8)
    }

    /** Generates a concise structured summary of a note. */
    fun smartSummarizeNote(title: String, body: String): String {
        val lines = body.lines()
            .map { it.trim().removePrefix("•").removePrefix("☐").removePrefix("☑").removePrefix("#").trim() }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return "\"$title\" currently has no text content to summarize."
        val wordCount = body.split(Regex("\\s+")).count { it.isNotBlank() }
        val bullets = lines.take(5).joinToString("\n") { "• $it" }
        val actions = extractActionItems(body)
        return buildString {
            appendLine("Overview ($wordCount words, ${lines.size} lines):")
            appendLine()
            appendLine(bullets)
            if (actions.isNotEmpty()) {
                appendLine()
                append("Detected ${actions.size} action item${if (actions.size == 1) "" else "s"} ready to convert into tasks.")
            }
        }.trim()
    }

    /** Toggles ☐ <-> ☑ on a specific line index inside a note body. */
    fun toggleChecklistLine(content: String, lineIndex: Int): String {
        val lines = content.lines().toMutableList()
        if (lineIndex !in lines.indices) return content
        val line = lines[lineIndex]
        lines[lineIndex] = when {
            line.trimStart().startsWith("☐ ") -> line.replaceFirst("☐ ", "☑ ")
            line.trimStart().startsWith("☑ ") -> line.replaceFirst("☑ ", "☐ ")
            line.trimStart().startsWith("- [ ] ") -> line.replaceFirst("- [ ] ", "- [x] ")
            line.trimStart().startsWith("- [x] ") -> line.replaceFirst("- [x] ", "- [ ] ")
            else -> line
        }
        return lines.joinToString("\n")
    }

    /** Generates practical priority & daily plan suggestions from real tasks. */
    fun suggestTaskPriorities(tasks: List<TaskEntity>, nowMillis: Long = System.currentTimeMillis()): List<String> {
        val pending = tasks.filter { !it.isCompleted }
        if (pending.isEmpty()) {
            return listOf("All caught up! Add tomorrow's top 3 priorities or start a focus session.")
        }
        val tips = mutableListOf<String>()
        val urgent = pending.filter { it.priority.equals("URGENT", true) }
        val high = pending.filter { it.priority.equals("HIGH", true) }
        val dueSoon = pending.filter { it.dueAtMillis != null && it.dueAtMillis <= nowMillis + 48 * 3_600_000L }
            .sortedBy { it.dueAtMillis }

        if (urgent.isNotEmpty()) {
            tips += "Tackle Urgent first: \"${urgent.first().title}\" (${urgent.size} urgent open)."
        }
        if (dueSoon.isNotEmpty()) {
            val soon = dueSoon.first()
            tips += "Upcoming deadline: \"${soon.title}\" due ${TimeUtils.formatShortDate(soon.dueAtMillis!!)}."
        }
        if (high.isNotEmpty()) {
            tips += "Block 25 minutes in Focus Room for \"${high.first().title}\"."
        }
        val topCategory = pending.groupingBy { it.category.ifBlank { "General" } }.eachCount().maxByOrNull { it.value }
        if (topCategory != null && topCategory.value >= 2) {
            tips += "Batch your ${topCategory.value} ${topCategory.key} tasks together to save context switching."
        }
        if (tips.isEmpty()) {
            tips += "Start with \"${pending.first().title}\" for quick momentum today."
        }
        return tips
    }
}
