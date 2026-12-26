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
import com.example.viewmodel.AiAssistantViewModel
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
    fun allBuiltInAlarmRingtones_generateFullAudibleNonClippingPcm() {
        val alarmKeys = listOf("default", "alarm", "gentle_dawn", "chime", "bell", "ring")

        alarmKeys.forEach { key ->
            val pcm = CustomRingtoneHelper.synthesizeAlertPcm(
                soundKey = key,
                durationSeconds = 3.6,
                isAlarm = true
            )
            assertTrue("Expected multi-second ringtone PCM for $key", pcm.size > 22050 * 3)
            val maxPeak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            val rms = sqrt(pcm.map { it.toDouble() * it.toDouble() }.average())
            assertTrue("Expected strong ringtone peak for $key, got $maxPeak", maxPeak > 10_000)
            assertTrue("Expected audible ringtone RMS for $key, got $rms", rms > 1_200.0)
            assertTrue("Expected safe headroom without clipping for $key", maxPeak <= 32_000)
        }

        // Legacy "default" with isAlarm=true must produce the full "alarm" ringtone waveform
        val legacyAlarm = CustomRingtoneHelper.synthesizeAlertPcm("default", durationSeconds = 3.6, isAlarm = true)
        val classicAlarm = CustomRingtoneHelper.synthesizeAlertPcm("alarm", durationSeconds = 3.6, isAlarm = true)
        assertTrue("Legacy default alarm should match classic alarm ringtone", legacyAlarm.contentEquals(classicAlarm))

        // Notification ping mode remains distinct from alarm ringtone mode
        val notifPing = CustomRingtoneHelper.synthesizeAlertPcm("default", durationSeconds = 1.6, isAlarm = false)
        assertFalse(notifPing.contentEquals(classicAlarm.copyOf(notifPing.size)))

        assertEquals("Classic Alarm", CustomRingtoneHelper.labelFor(app, "alarm"))
        assertEquals("Gentle Dawn", CustomRingtoneHelper.labelFor(app, "gentle_dawn"))
        assertEquals("Soft Chime", CustomRingtoneHelper.labelFor(app, "chime"))
        assertEquals("Alarm Bell", CustomRingtoneHelper.labelFor(app, "bell"))
        val custom = CustomRingtoneHelper.encodeCustomUri(Uri.parse("content://media/external/audio/media/99"))
        assertTrue(CustomRingtoneHelper.isCustomUri(custom))
        assertFalse(CustomRingtoneHelper.isCustomUri("alarm"))
    }

    @Test
    fun allEightMeditationTracks_generateAudibleNonClippingPcm() {
        val builtInTracks = MeditationSound.entries.filter { it != MeditationSound.CUSTOM }
        assertEquals(8, builtInTracks.size)

        builtInTracks.forEach { sound ->
            val pcm = MeditationAudioPlayer.renderSampleChunk(sound, sampleCount = 22050 * 2)
            assertEquals(22050 * 2, pcm.size)
            val maxPeak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
            val rms = sqrt(pcm.map { it.toDouble() * it.toDouble() }.average())
            assertTrue("Expected audible signal for ${sound.key}, peak=$maxPeak", maxPeak > 1_000)
            assertTrue("Expected non-zero RMS for ${sound.key}, rms=$rms", rms > 150.0)
            assertTrue("Expected no clipping for ${sound.key}, peak=$maxPeak", maxPeak <= 32_000)
        }
    }

    @Test
    fun birdsMeditationTrack_producesCleanAudibleChirpsEvenAfterTenSeconds() {
        // Verify Birds uses proper phase accumulation over 10s (no ultrasonic collapse or silence)
        val totalSamples = 22050 * 10
        val pcm = MeditationAudioPlayer.renderSampleChunk(MeditationSound.BIRDS, sampleCount = totalSamples)
        val firstTwoSeconds = pcm.sliceArray(0 until 22050 * 2)
        val lastTwoSeconds = pcm.sliceArray(totalSamples - 22050 * 2 until totalSamples)

        val peakStart = firstTwoSeconds.maxOf { kotlin.math.abs(it.toInt()) }
        val peakEnd = lastTwoSeconds.maxOf { kotlin.math.abs(it.toInt()) }
        val rmsStart = sqrt(firstTwoSeconds.map { it.toDouble() * it.toDouble() }.average())
        val rmsEnd = sqrt(lastTwoSeconds.map { it.toDouble() * it.toDouble() }.average())

        assertTrue("Expected loud, clear bird chirps in first 2s, peak=$peakStart", peakStart > 10_000)
        assertTrue("Expected loud, clear bird chirps after 8s, peak=$peakEnd", peakEnd > 10_000)
        assertTrue("Expected rich bird chirp RMS in first 2s, rms=$rmsStart", rmsStart > 1_000.0)
        assertTrue("Expected rich bird chirp RMS after 8s, rms=$rmsEnd", rmsEnd > 1_000.0)
    }

    @Test
    fun aiVoiceCommands_parseEnglishRelativeAndHinglishCommandsCorrectly() {
        val baseUtc = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply {
            set(2026, Calendar.DECEMBER, 26, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val today = TimeUtils.formatDateKey(baseUtc)

        assertEquals(
            "Set alarm for 6:30 AM",
            AiAssistantViewModel.stripWakePhrase("Hey Reminder, Set alarm for 6:30 AM")
        )

        val relRem = AiAssistantViewModel.parseOfflineCommand("Remind me in 15 minutes to drink water", today, baseUtc)
        assertEquals("CREATE_REMINDER", relRem.actionType)
        assertEquals(10, relRem.hour)
        assertEquals(15, relRem.minute)

        val alarm = AiAssistantViewModel.parseOfflineCommand("Set alarm for 6:30 AM morning walk", today, baseUtc)
        assertEquals("CREATE_ALARM", alarm.actionType)
        assertEquals(6, alarm.hour)
        assertEquals(30, alarm.minute)

        val hindiAlarm = AiAssistantViewModel.parseOfflineCommand("Subah 6 baje alarm laga do", today, baseUtc)
        assertEquals("CREATE_ALARM", hindiAlarm.actionType)
        assertEquals(6, hindiAlarm.hour)
        assertEquals(0, hindiAlarm.minute)

        val hindiEve = AiAssistantViewModel.parseOfflineCommand("Shaam 7 baje yaad dila do gym", today, baseUtc)
        assertEquals("CREATE_REMINDER", hindiEve.actionType)
        assertEquals(19, hindiEve.hour)

        val cancelAlarm = AiAssistantViewModel.parseOfflineCommand("Cancel my 6 AM alarm", today, baseUtc)
        assertEquals("CANCEL_ALARM", cancelAlarm.actionType)
        assertTrue(cancelAlarm.requiresConfirmation)

        val showNotes = AiAssistantViewModel.parseOfflineCommand("Show my notes", today, baseUtc)
        assertEquals("SEARCH_NOTES", showNotes.actionType)

        val completeTask = AiAssistantViewModel.parseOfflineCommand("Complete task buy milk", today, baseUtc)
        assertEquals("COMPLETE_TASK", completeTask.actionType)

        val timer = AiAssistantViewModel.parseOfflineCommand("Start a 10 minute timer", today, baseUtc)
        assertEquals("START_TIMER", timer.actionType)
        assertEquals(10, timer.durationMinutes)

        val med = AiAssistantViewModel.parseOfflineCommand("Start meditation", today, baseUtc)
        assertEquals("START_MEDITATION", med.actionType)

        val weather = AiAssistantViewModel.parseOfflineCommand("What is the weather?", today, baseUtc)
        assertEquals("SHOW_WEATHER", weather.actionType)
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
