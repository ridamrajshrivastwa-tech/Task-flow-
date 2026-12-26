package com.example

import android.app.Application
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.MeditationAudioPlayer
import com.example.audio.MeditationSound
import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskFlowDatabase
import com.example.data.local.WorldClockEntity
import com.example.notifications.CustomRingtoneHelper
import com.example.util.TimeUtils
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RrReminderCoreFeaturesTest {

    private lateinit var app: Application
    private lateinit var db: TaskFlowDatabase

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, TaskFlowDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun indiaTimeZone_formatsExactIstTimeAndHandlesUtcMidnightRollover() {
        // 2026-12-25 20:00:00 UTC == 2026-12-26 01:30:00 IST (UTC+05:30)
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 25, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val utcMillis = utcCal.timeInMillis

        assertEquals("Asia/Kolkata", TimeUtils.INDIA_TIME_ZONE.id)
        assertEquals("2026-12-26", TimeUtils.formatDateKey(utcMillis))
        assertEquals("01:30:00 AM", TimeUtils.formatLiveClock(utcMillis, use24h = false).uppercase())
        assertEquals("01:30:00", TimeUtils.formatLiveClock(utcMillis, use24h = true))

        val istInfo = TimeUtils.worldClockInfo("Asia/Kolkata", utcMillis, use24h = true)
        assertEquals("01:30", istInfo.timeText)
        assertEquals("IST (India)", istInfo.offsetLabel)
        assertEquals("Today", istInfo.dayDifferenceLabel)

        val utcInfo = TimeUtils.worldClockInfo("UTC", utcMillis, use24h = true)
        assertEquals("-5h 30m", utcInfo.offsetLabel)
        assertEquals("Yesterday", utcInfo.dayDifferenceLabel)
    }

    @Test
    fun allBuiltInAlertSounds_generateAudibleNonClippingPcm() {
        val keys = listOf("default", "gentle_dawn", "chime", "bell", "ring")
        val rmsMap = mutableMapOf<String, Double>()

        keys.forEach { key ->
            val pcm = CustomRingtoneHelper.synthesizeAlertPcm(key, durationSeconds = 1.5)
            assertTrue("Empty PCM for $key", pcm.isNotEmpty())
            val maxPeak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            val rms = sqrt(pcm.map { it.toDouble() * it.toDouble() }.average())
            assertTrue("Expected audible peak for $key, got $maxPeak", maxPeak > 5_000)
            assertTrue("Expected non-silent RMS for $key, got $rms", rms > 800.0)
            assertTrue("Expected safe headroom without clipping for $key", maxPeak <= 32_000)
            rmsMap[key] = rms
        }

        // Verify labels & custom audio encoding still work cleanly
        assertEquals("Gentle Dawn", CustomRingtoneHelper.labelFor(app, "gentle_dawn"))
        assertEquals("Soft Chime", CustomRingtoneHelper.labelFor(app, "chime"))
        assertEquals("Alarm Bell", CustomRingtoneHelper.labelFor(app, "bell"))
        val custom = CustomRingtoneHelper.encodeCustomUri(Uri.parse("content://media/external/audio/media/99"))
        assertTrue(CustomRingtoneHelper.isCustomUri(custom))
        assertFalse(CustomRingtoneHelper.isCustomUri("gentle_dawn"))
    }

    @Test
    fun allEightMeditationTracks_generateAudibleNonClippingPcm() {
        val builtInTracks = MeditationSound.entries.filter { it != MeditationSound.CUSTOM }
        assertEquals(8, builtInTracks.size)

        builtInTracks.forEach { sound ->
            val pcm = MeditationAudioPlayer.renderSampleChunk(sound, sampleCount = 8192)
            assertEquals(8192, pcm.size)
            val maxPeak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            val rms = sqrt(pcm.map { it.toDouble() * it.toDouble() }.average())
            assertTrue("Expected audible signal for ${sound.key}, peak=$maxPeak", maxPeak > 500)
            assertTrue("Expected non-zero RMS for ${sound.key}, rms=$rms", rms > 50.0)
            assertTrue("Expected no clipping for ${sound.key}, peak=$maxPeak", maxPeak <= 32_000)
        }
    }

    @Test
    fun allCoreDatabaseFeatures_insertReadUpdateAndDeleteCleanly() = runBlocking {
        // Reminders
        val remId = db.reminderDao().insert(
            ReminderEntity(title = "Drink Water", triggerAtMillis = System.currentTimeMillis() + 3_600_000L, priority = "HIGH")
        ).toInt()
        assertNotNull(db.reminderDao().getById(remId))
        db.reminderDao().deleteById(remId)
        assertTrue(db.reminderDao().getAllSync().isEmpty())

        // Tasks
        val taskId = db.taskDao().insert(
            TaskEntity(title = "Finish Assignment", category = "Study", priority = "HIGH")
        ).toInt()
        assertEquals(1, db.taskDao().getAllSync().size)
        db.taskDao().deleteById(taskId)
        assertTrue(db.taskDao().getAllSync().isEmpty())

        // Alarms
        val alarmId = db.alarmDao().insert(
            AlarmEntity(label = "Morning Wake-up", hour = 6, minute = 30, soundKey = "gentle_dawn", isEnabled = true)
        ).toInt()
        assertEquals("gentle_dawn", db.alarmDao().getById(alarmId)?.soundKey)
        db.alarmDao().deleteById(alarmId)
        assertTrue(db.alarmDao().getAllSync().isEmpty())

        // Calendar Events
        val todayKey = TimeUtils.todayDateKey()
        val evtId = db.calendarEventDao().insert(
            CalendarEventEntity(title = "Team Sync", dateKey = todayKey, startHour = 10, startMinute = 0, endHour = 11, endMinute = 0)
        ).toInt()
        assertEquals(1, db.calendarEventDao().getAllSync().size)
        db.calendarEventDao().deleteById(evtId)

        // Notes
        val noteId = db.noteDao().insert(
            NoteEntity(title = "Ideas", content = "Build awesome features", isPinned = true)
        ).toInt()
        assertEquals(1, db.noteDao().getAllSync().size)
        db.noteDao().deleteById(noteId)

        // Habits & Logs
        val habitId = db.habitDao().insertHabit(HabitEntity(name = "Meditation")).toInt()
        db.habitDao().upsertLog(HabitLogEntity(habitId = habitId, dateKey = todayKey, completed = true))
        assertEquals(1, db.habitDao().getAllLogsSync().size)
        db.habitDao().deleteHabitById(habitId)

        // Focus Sessions
        val focusId = db.focusSessionDao().insert(
            FocusSessionEntity(mode = "DEEP_FOCUS", durationMinutes = 25, completedAtMillis = System.currentTimeMillis())
        ).toInt()
        assertEquals(1, db.focusSessionDao().getAllSync().size)
        db.focusSessionDao().deleteById(focusId)

        // World Clock
        val clockId = db.worldClockDao().insert(
            WorldClockEntity(city = "Mumbai", country = "India", timeZoneId = "Asia/Kolkata")
        ).toInt()
        assertEquals(1, db.worldClockDao().getAllSync().size)
        db.worldClockDao().deleteById(clockId)
    }

    @Test
    fun nextAlarmTrigger_alwaysReturnsFutureIstTimestamp() {
        val trigger = TimeUtils.nextAlarmTriggerMillis(hour = 6, minute = 30, repeatDaysCsv = "")
        assertTrue("Expected next alarm trigger in the future", trigger > System.currentTimeMillis())
        val cal = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply { timeInMillis = trigger }
        assertEquals(6, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, cal.get(Calendar.MINUTE))
    }

    @Test
    fun streakCalculation_countsConsecutiveDaysInIndiaTime() {
        val keys = setOf(
            TimeUtils.dateKeyOffset(0),
            TimeUtils.dateKeyOffset(-1),
            TimeUtils.dateKeyOffset(-2)
        )
        assertEquals(3, TimeUtils.computeStreak(keys))
    }
}
