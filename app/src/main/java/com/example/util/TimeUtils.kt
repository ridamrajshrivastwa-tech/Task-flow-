package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object TimeUtils {

    val INDIA_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    private fun indiaCalendar(millis: Long? = null): Calendar =
        Calendar.getInstance(INDIA_TIME_ZONE).apply {
            if (millis != null) timeInMillis = millis
        }

    private fun indiaFormatter(pattern: String, locale: Locale = Locale.getDefault()): SimpleDateFormat =
        SimpleDateFormat(pattern, locale).apply { timeZone = INDIA_TIME_ZONE }

    fun todayDateKey(): String = formatDateKey(System.currentTimeMillis())

    fun formatDateKey(millis: Long): String {
        val sdf = indiaFormatter("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(millis))
    }

    fun parseDateKey(dateKey: String): Calendar {
        val cal = indiaCalendar()
        return try {
            val sdf = indiaFormatter("yyyy-MM-dd", Locale.US)
            cal.time = sdf.parse(dateKey) ?: Date()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal
        } catch (_: Exception) {
            cal
        }
    }

    fun formatTime12h(millis: Long): String =
        indiaFormatter("hh:mm a").format(Date(millis))

    fun formatTime12h(hour: Int, minute: Int): String {
        val cal = indiaCalendar().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        return indiaFormatter("hh:mm a").format(cal.time)
    }

    fun formatTime(hour: Int, minute: Int, use24h: Boolean): String {
        val cal = indiaCalendar().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        val pattern = if (use24h) "HH:mm" else "hh:mm a"
        return indiaFormatter(pattern).format(cal.time)
    }

    fun formatLiveClock(millis: Long = System.currentTimeMillis(), use24h: Boolean = false): String {
        val pattern = if (use24h) "HH:mm:ss" else "hh:mm:ss a"
        return indiaFormatter(pattern).format(Date(millis))
    }

    fun formatFullDate(millis: Long = System.currentTimeMillis()): String =
        indiaFormatter("EEEE, d MMMM yyyy").format(Date(millis))

    fun formatShortDate(millis: Long): String =
        indiaFormatter("d MMM").format(Date(millis))

    fun formatShortDateTime(millis: Long): String =
        indiaFormatter("d MMM, hh:mm a").format(Date(millis))

    fun formatMonthYear(year: Int, monthZeroIndexed: Int): String {
        val cal = indiaCalendar().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return indiaFormatter("MMMM yyyy").format(cal.time)
    }

    fun formatDayLabel(dateKey: String): String {
        val cal = parseDateKey(dateKey)
        return indiaFormatter("EEE, d MMM yyyy").format(cal.time)
    }

    fun formatDayLetter(dateKey: String): String {
        val cal = parseDateKey(dateKey)
        return indiaFormatter("EEEEE").format(cal.time)
    }

    fun formatDayNumber(dateKey: String): String {
        val cal = parseDateKey(dateKey)
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun greetingForHour(hour: Int = indiaCalendar().get(Calendar.HOUR_OF_DAY)): String =
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Good night"
        }

    fun startOfTodayMillis(): Long {
        return indiaCalendar().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfTodayMillis(): Long {
        return indiaCalendar().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun lastNDaysKeys(days: Int): List<String> {
        val result = mutableListOf<String>()
        val cal = indiaCalendar()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        repeat(days) {
            result.add(formatDateKey(cal.timeInMillis))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun weekDateKeys(anchorDateKey: String): List<String> {
        val cal = parseDateKey(anchorDateKey)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val offsetToMonday = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
        cal.add(Calendar.DAY_OF_YEAR, offsetToMonday)
        return List(7) {
            val key = formatDateKey(cal.timeInMillis)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key
        }
    }

    /** Returns 42 cells (nullable dateKey for padding) starting Monday. */
    fun monthGridKeys(year: Int, monthZeroIndexed: Int): List<String?> {
        val cal = indiaCalendar().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val leadingEmpty = if (firstDayOfWeek == Calendar.SUNDAY) 6 else firstDayOfWeek - Calendar.MONDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<String?>()
        repeat(leadingEmpty) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            cells.add(formatDateKey(cal.timeInMillis))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun nextRecurrenceMillis(currentMillis: Long, recurrence: String): Long? {
        val cal = indiaCalendar(currentMillis)
        val now = System.currentTimeMillis()
        when (recurrence.uppercase(Locale.US)) {
            "DAILY" -> do { cal.add(Calendar.DAY_OF_YEAR, 1) } while (cal.timeInMillis <= now)
            "WEEKLY" -> do { cal.add(Calendar.WEEK_OF_YEAR, 1) } while (cal.timeInMillis <= now)
            "MONTHLY" -> do { cal.add(Calendar.MONTH, 1) } while (cal.timeInMillis <= now)
            "YEARLY" -> do { cal.add(Calendar.YEAR, 1) } while (cal.timeInMillis <= now)
            else -> return null
        }
        return cal.timeInMillis
    }

    /** Computes next alarm trigger in millis given hour/minute in India time (IST) and CSV of Calendar day ints (1=Sun..7=Sat). */
    fun nextAlarmTriggerMillis(hour: Int, minute: Int, repeatDaysCsv: String): Long {
        val repeatDays = repeatDaysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
        val now = System.currentTimeMillis()
        val cal = indiaCalendar().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (repeatDays.isEmpty()) {
            if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
            return cal.timeInMillis
        }
        for (i in 0..7) {
            val candidate = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
            if (candidate.get(Calendar.DAY_OF_WEEK) in repeatDays && candidate.timeInMillis > now) {
                return candidate.timeInMillis
            }
        }
        cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }

    fun formatDurationHms(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatStopwatchMillis(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(safe) % 60
        val hours = TimeUnit.MILLISECONDS.toHours(safe)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(safe) % 60
        val centis = (safe % 1000) / 10
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d.%02d", hours, minutes, seconds, centis)
        } else {
            String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
        }
    }

    data class WorldClockDisplay(
        val timeText: String,
        val dateText: String,
        val offsetLabel: String,
        val dayDifferenceLabel: String
    )

    fun worldClockInfo(
        timeZoneId: String,
        nowMillis: Long = System.currentTimeMillis(),
        use24h: Boolean = false
    ): WorldClockDisplay {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val localTz = INDIA_TIME_ZONE
        val timePattern = if (use24h) "HH:mm" else "hh:mm a"
        val timeSdf = SimpleDateFormat(timePattern, Locale.getDefault()).apply { timeZone = tz }
        val dateSdf = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).apply { timeZone = tz }
        val dayKeyRemote = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = tz }.format(Date(nowMillis))
        val dayKeyLocal = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = localTz }.format(Date(nowMillis))

        val dayDiff = when {
            dayKeyRemote > dayKeyLocal -> "Tomorrow"
            dayKeyRemote < dayKeyLocal -> "Yesterday"
            else -> "Today"
        }

        val diffMinutes = (tz.getOffset(nowMillis) - localTz.getOffset(nowMillis)) / 60_000
        val absH = abs(diffMinutes) / 60
        val absM = abs(diffMinutes) % 60
        val sign = if (diffMinutes >= 0) "+" else "-"
        val offsetLabel = when {
            diffMinutes == 0 -> "IST (India)"
            absM == 0 -> "$sign${absH}h"
            else -> "$sign${absH}h ${absM}m"
        }

        return WorldClockDisplay(
            timeText = timeSdf.format(Date(nowMillis)),
            dateText = dateSdf.format(Date(nowMillis)),
            offsetLabel = offsetLabel,
            dayDifferenceLabel = dayDiff
        )
    }

    fun formatRepeatDaysSummary(repeatDaysCsv: String): String {
        val days = repeatDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        if (days.isEmpty()) return "Once"
        if (days.size == 7) return "Every day"
        if (days == setOf(2, 3, 4, 5, 6)) return "Weekdays"
        if (days == setOf(1, 7)) return "Weekends"
        val map = mapOf(
            Calendar.MONDAY to "Mon",
            Calendar.TUESDAY to "Tue",
            Calendar.WEDNESDAY to "Wed",
            Calendar.THURSDAY to "Thu",
            Calendar.FRIDAY to "Fri",
            Calendar.SATURDAY to "Sat",
            Calendar.SUNDAY to "Sun"
        )
        val order = listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        )
        return order.filter { it in days }.mapNotNull { map[it] }.joinToString(", ")
    }

    fun combineDateAndTime(dateKey: String, hour: Int, minute: Int): Long {
        return parseDateKey(dateKey).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun dateKeyOffset(daysFromToday: Int): String {
        val cal = indiaCalendar()
        cal.add(Calendar.DAY_OF_YEAR, daysFromToday)
        return formatDateKey(cal.timeInMillis)
    }

    fun computeStreak(completedDateKeys: Set<String>): Int {
        var streak = 0
        val cal = indiaCalendar()
        if (formatDateKey(cal.timeInMillis) !in completedDateKeys) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (formatDateKey(cal.timeInMillis) in completedDateKeys) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }
}
