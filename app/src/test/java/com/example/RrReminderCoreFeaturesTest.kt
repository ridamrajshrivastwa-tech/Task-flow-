package com.example

import android.app.Application
import android.app.NotificationManager
import android.os.Build
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
import com.example.notifications.NotificationHelper
import com.example.util.TimeUtils
import com.example.viewmodel.AiAssistantViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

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
    fun allNotificationChannels_useV2ManagedSilentChannelsForCustomRingtones() {
        NotificationHelper.ensureChannels(app)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = app.getSystemService(NotificationManager::class.java)
            listOf(
                NotificationHelper.CHANNEL_REMINDERS,
                NotificationHelper.CHANNEL_ALARMS,
                NotificationHelper.CHANNEL_TIMERS
            ).forEach { id ->
                val ch = nm.getNotificationChannel(id)
                assertNotNull("Expected channel $id to exist", ch)
                assertNull("Expected OS-silent channel $id (audio managed by CustomRingtoneHelper)", ch.sound)
            }
        }
    }

    @Test
    fun bundledAudioAssets_matchExactUserAssignmentsAndExistInRaw() {
        // 1–3: Alarm ringtones
        val alarms = com.example.notifications.CustomRingtoneHelper.ALARM_SOUNDS
        assertEquals(3, alarms.size)
        assertEquals(
            listOf("alarm_seven_am_breakthrough", "alarm_sun_on_the_sill", "alarm_iron_and_hide"),
            alarms.map { it.key }
        )
        alarms.forEach { assertTrue("Missing raw res for ${it.key}", it.resId != 0) }

        // 4–7: Meditation tracks + real SFX
        val tracks = com.example.audio.MeditationCatalog.TRACKS
        assertEquals(4, tracks.size)
        assertEquals(
            listOf("rr_drone_bell", "ambient_pad", "pure_piano", "uplifting_pad"),
            tracks.map { it.key }
        )
        tracks.forEach { assertTrue("Missing raw res for ${it.key}", it.resId != 0) }

        val sfx = com.example.audio.MeditationCatalog.AMBIENT_EFFECTS
        assertEquals(3, sfx.size)
        sfx.forEach { assertTrue("Missing raw res for ${it.key}", it.resId != 0) }
        assertTrue("Missing singing bowl raw res", com.example.audio.MeditationCatalog.SINGING_BOWL_RES_ID != 0)

        // 8–9: Reminder ringtones
        val reminders = com.example.notifications.CustomRingtoneHelper.REMINDER_SOUNDS
        assertEquals(2, reminders.size)
        assertEquals(
            listOf("reminder_deep_siren", "reminder_rapid_beep"),
            reminders.map { it.key }
        )
        reminders.forEach { assertTrue("Missing raw res for ${it.key}", it.resId != 0) }

        // Defaults resolve properly
        assertEquals("7 AM Breakthrough", com.example.notifications.CustomRingtoneHelper.displayTitle("", isAlarm = true))
        assertEquals("Deep Reverberant Siren", com.example.notifications.CustomRingtoneHelper.displayTitle("", isAlarm = false))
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
        val remId = db.reminderDao().insert(
            ReminderEntity(title = "Drink Water", triggerAtMillis = System.currentTimeMillis() + 3_600_000L, priority = "HIGH")
        ).toInt()
        assertNotNull(db.reminderDao().getById(remId))
        db.reminderDao().deleteById(remId)
        assertTrue(db.reminderDao().getAllSync().isEmpty())

        val taskId = db.taskDao().insert(
            TaskEntity(title = "Finish Assignment", category = "Study", priority = "HIGH")
        ).toInt()
        assertEquals(1, db.taskDao().getAllSync().size)
        db.taskDao().deleteById(taskId)
        assertTrue(db.taskDao().getAllSync().isEmpty())

        val alarmId = db.alarmDao().insert(
            AlarmEntity(label = "Morning Wake-up", hour = 6, minute = 30, isEnabled = true)
        ).toInt()
        assertEquals("", db.alarmDao().getById(alarmId)?.soundKey)
        db.alarmDao().deleteById(alarmId)
        assertTrue(db.alarmDao().getAllSync().isEmpty())

        val todayKey = TimeUtils.todayDateKey()
        val evtId = db.calendarEventDao().insert(
            CalendarEventEntity(title = "Team Sync", dateKey = todayKey, startHour = 10, startMinute = 0, endHour = 11, endMinute = 0)
        ).toInt()
        assertEquals(1, db.calendarEventDao().getAllSync().size)
        db.calendarEventDao().deleteById(evtId)

        val noteId = db.noteDao().insert(
            NoteEntity(title = "Ideas", content = "Build awesome features", isPinned = true)
        ).toInt()
        assertEquals(1, db.noteDao().getAllSync().size)
        db.noteDao().deleteById(noteId)

        val habitId = db.habitDao().insertHabit(HabitEntity(name = "Meditation")).toInt()
        db.habitDao().upsertLog(HabitLogEntity(habitId = habitId, dateKey = todayKey, completed = true))
        assertEquals(1, db.habitDao().getAllLogsSync().size)
        db.habitDao().deleteHabitById(habitId)

        val focusId = db.focusSessionDao().insert(
            FocusSessionEntity(mode = "DEEP_FOCUS", durationMinutes = 25, completedAtMillis = System.currentTimeMillis())
        ).toInt()
        assertEquals(1, db.focusSessionDao().getAllSync().size)
        db.focusSessionDao().deleteById(focusId)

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
