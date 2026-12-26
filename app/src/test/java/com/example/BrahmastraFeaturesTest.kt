package com.example

import com.example.data.local.AlarmHistoryEntry
import com.example.data.local.BedtimeSchedule
import com.example.data.local.BrahmastraAnalytics
import com.example.data.local.BrahmastraCodec
import com.example.data.local.CustomMultiTimer
import com.example.data.local.FileAttachmentItem
import com.example.data.local.HabitMeta
import com.example.data.local.NoteMeta
import com.example.data.local.SubtaskItem
import com.example.data.local.TaskEntity
import com.example.data.local.TaskMeta
import com.example.viewmodel.AiAssistantViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BrahmastraFeaturesTest {

    @Test
    fun taskMetaCodecRoundTrip() {
        val original = mapOf(
            7 to TaskMeta(
                subtasks = listOf(SubtaskItem("s1", "Draft outline", true), SubtaskItem("s2", "Review", false)),
                startDateMillis = 1000L,
                recurrence = "WEEKLY",
                isFavorite = true,
                isPinned = true,
                linkedNoteId = 4,
                completedAtMillis = 9999L
            )
        )
        val decoded = BrahmastraCodec.decodeTaskMetaMap(BrahmastraCodec.encodeTaskMetaMap(original))
        assertEquals(1, decoded.size)
        val meta = decoded.getValue(7)
        assertEquals(2, meta.subtasks.size)
        assertEquals(0.5f, meta.subtaskProgress(), 0.001f)
        assertEquals("WEEKLY", meta.recurrence)
        assertTrue(meta.isFavorite)
        assertTrue(meta.isPinned)
        assertEquals(4, meta.linkedNoteId)
        assertEquals(9999L, meta.completedAtMillis)
    }

    @Test
    fun noteHabitBedtimeHistoryAndMultiTimerRoundTrip() {
        val notes = mapOf(
            3 to NoteMeta(
                isFavorite = true,
                folder = "Work",
                tagsCsv = "meeting,plan",
                fileAttachments = listOf(FileAttachmentItem("content://doc/1", "agenda.pdf"))
            )
        )
        val decodedNotes = BrahmastraCodec.decodeNoteMetaMap(BrahmastraCodec.encodeNoteMetaMap(notes))
        assertEquals("agenda.pdf", decodedNotes.getValue(3).fileAttachments.first().displayName)
        assertTrue(decodedNotes.getValue(3).isFavorite)

        val habits = mapOf(1 to HabitMeta("Morning walk", "Fitness", "2,3,4,5,6", 2, 30))
        val decodedHabits = BrahmastraCodec.decodeHabitMetaMap(BrahmastraCodec.encodeHabitMetaMap(habits))
        assertEquals(30, decodedHabits.getValue(1).challengeDays)
        assertEquals("Fitness", decodedHabits.getValue(1).category)

        val bedtime = BedtimeSchedule(enabled = true, bedHour = 23, bedMinute = 15, wakeHour = 6, wakeMinute = 45, soundKey = "alarm_sun_on_the_sill")
        val decodedBedtime = BrahmastraCodec.decodeBedtime(BrahmastraCodec.encodeBedtime(bedtime))
        assertTrue(decodedBedtime.enabled)
        assertEquals(23, decodedBedtime.bedHour)
        assertEquals(45, decodedBedtime.wakeMinute)

        val history = listOf(AlarmHistoryEntry("a1", 5, "Morning", "Fired", 123456L))
        val decodedHistory = BrahmastraCodec.decodeAlarmHistory(BrahmastraCodec.encodeAlarmHistory(history))
        assertEquals(1, decodedHistory.size)
        assertEquals("Fired", decodedHistory.first().event)

        val timers = listOf(CustomMultiTimer("t1", "Tea", 180L, 180L, false, "reminder_rapid_beep", true, false))
        val decodedTimers = BrahmastraCodec.decodeMultiTimers(BrahmastraCodec.encodeMultiTimers(timers))
        assertEquals("Tea", decodedTimers.first().label)
        assertTrue(decodedTimers.first().repeat)
    }

    @Test
    fun analyticsLongestStreakAndProductivityScore() {
        val streakDays = setOf("2026-12-01", "2026-12-02", "2026-12-03", "2026-12-10", "2026-12-11")
        assertEquals(3, BrahmastraAnalytics.computeLongestStreak(streakDays))
        assertEquals(0, BrahmastraAnalytics.computeLongestStreak(emptySet()))

        val zeroScore = BrahmastraAnalytics.computeProductivityScore(0, 0, 0, 0, 0, 0, 0, 60)
        assertEquals(0, zeroScore)
        val fullScore = BrahmastraAnalytics.computeProductivityScore(5, 5, 3, 3, 4, 4, 60, 60)
        assertEquals(100, fullScore)
        val midScore = BrahmastraAnalytics.computeProductivityScore(1, 2, 1, 2, 1, 2, 0, 60)
        assertEquals(50, midScore)
    }

    @Test
    fun analyticsTimeZoneDiffAndNoteHelpers() {
        assertEquals("Same time", BrahmastraAnalytics.timeDifferenceBetweenZones("Asia/Kolkata", "Asia/Kolkata", 1735200000000L))
        assertEquals("+3h 30m", BrahmastraAnalytics.timeDifferenceBetweenZones("Asia/Kolkata", "Asia/Tokyo", 1735200000000L))

        val body = "# Agenda\n☐ Email design deck\n• Call supplier\nJust a random note line"
        val actions = BrahmastraAnalytics.extractActionItems(body)
        assertTrue(actions.contains("Email design deck"))
        assertTrue(actions.contains("Call supplier"))

        val toggled = BrahmastraAnalytics.toggleChecklistLine(body, 1)
        assertTrue(toggled.contains("☑ Email design deck"))
        val untoggled = BrahmastraAnalytics.toggleChecklistLine(toggled, 1)
        assertTrue(untoggled.contains("☐ Email design deck"))

        val summary = BrahmastraAnalytics.smartSummarizeNote("Meeting", body)
        assertTrue(summary.contains("action item"))
    }

    @Test
    fun analyticsTaskPrioritySuggestions() {
        val tasks = listOf(
            TaskEntity(id = 1, title = "Submit tax filing", priority = "URGENT", category = "Finance"),
            TaskEntity(id = 2, title = "Review budget", priority = "HIGH", category = "Finance")
        )
        val tips = BrahmastraAnalytics.suggestTaskPriorities(tasks)
        assertTrue(tips.any { it.contains("Urgent", ignoreCase = true) && it.contains("Submit tax filing") })
        assertTrue(tips.any { it.contains("Finance") })
    }

    @Test
    fun aiOfflineParserSupportsHabitWorldClockAndCityWeather() {
        val habitCmd = AiAssistantViewModel.parseOfflineCommand("Add habit read 10 pages", "2026-12-26")
        assertEquals("ADD_HABIT", habitCmd.actionType)
        assertTrue(habitCmd.title.contains("read", ignoreCase = true))

        val clockCmd = AiAssistantViewModel.parseOfflineCommand("What time in London?", "2026-12-26")
        assertEquals("WORLD_CLOCK_TIME", clockCmd.actionType)
        assertEquals("London", clockCmd.targetQuery)

        val weatherCityCmd = AiAssistantViewModel.parseOfflineCommand("show Delhi weather", "2026-12-26")
        assertEquals("SHOW_WEATHER", weatherCityCmd.actionType)
        assertEquals("Delhi", weatherCityCmd.targetQuery)

        val weatherGeneralCmd = AiAssistantViewModel.parseOfflineCommand("check weather", "2026-12-26")
        assertEquals("SHOW_WEATHER", weatherGeneralCmd.actionType)
        assertFalse(weatherGeneralCmd.targetQuery.equals("check", ignoreCase = true))
    }
}
