package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.BackupSnapshot
import com.example.data.cloud.CloudSyncEngine
import com.example.data.cloud.SyncBannerState
import com.example.data.local.AlarmEntity
import com.example.data.local.BedtimeSchedule
import com.example.data.local.BrahmastraCodec
import com.example.data.local.CalendarEventEntity
import com.example.data.local.CustomMultiTimer
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.HabitMeta
import com.example.data.local.NoteEntity
import com.example.data.local.NoteMeta
import com.example.data.local.RecentlyDeletedEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskFlowDatabase
import com.example.data.local.TaskMeta
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WorldClockEntity
import com.example.data.repository.TaskFlowRepository
import com.example.notifications.CustomRingtoneHelper
import com.example.notifications.TaskFlowScheduler
import com.example.util.TimeUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerState(
    val totalSeconds: Long = 20 * 60L,
    val remainingSeconds: Long = 20 * 60L,
    val isRunning: Boolean = false,
    val label: String = "Countdown Timer",
    val isFinished: Boolean = false,
    val soundKey: String = "reminder_rapid_beep",
    val repeat: Boolean = false
)

data class StopwatchState(
    val elapsedMillis: Long = 0L,
    val isRunning: Boolean = false,
    val laps: List<Long> = emptyList()
)

data class FocusState(
    val mode: String = "WORK", // STUDY, WORK, BREAK
    val selectedMinutes: Int = 25,
    val remainingSeconds: Long = 25 * 60L,
    val isRunning: Boolean = false,
    val completedBanner: Boolean = false
)

class TaskFlowViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    val db = TaskFlowDatabase.getInstance(appContext)
    val preferencesRepo = UserPreferencesRepository(appContext)
    val syncEngine = CloudSyncEngine(appContext, db, preferencesRepo)
    val repository = TaskFlowRepository(appContext, db, syncEngine)

    val preferences: StateFlow<UserPreferences> = preferencesRepo.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarms: StateFlow<List<AlarmEntity>> = repository.alarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val events: StateFlow<List<CalendarEventEntity>> = repository.events
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = repository.habits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habitLogs: StateFlow<List<HabitLogEntity>> = repository.habitLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = repository.focusSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val worldClocks: StateFlow<List<WorldClockEntity>> = repository.worldClocks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyDeleted: StateFlow<List<RecentlyDeletedEntity>> = repository.recentlyDeleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncState: StateFlow<SyncBannerState> = syncEngine.syncState
    val cloudBackups: StateFlow<List<BackupSnapshot>> = syncEngine.backups

    fun startCloudSync(uid: String) = syncEngine.startForUser(uid)
    fun stopCloudSync() = syncEngine.stop()

    // --- Multiple Custom Timers ---
    private val _multiTimers = MutableStateFlow<List<CustomMultiTimer>>(emptyList())
    val multiTimers: StateFlow<List<CustomMultiTimer>> = _multiTimers.asStateFlow()
    private var multiTimerJob: Job? = null

    init {
        viewModelScope.launch {
            val prefs = preferencesRepo.preferences.first()
            _multiTimers.value = BrahmastraCodec.decodeMultiTimers(prefs.multiTimersJson)
            _timerState.value = _timerState.value.copy(
                soundKey = prefs.defaultTimerSoundKey.ifBlank { "reminder_rapid_beep" }
            )
            if (_multiTimers.value.any { it.isRunning }) {
                ensureMultiTimerTicker()
            }
        }
    }

    private fun persistMultiTimers(list: List<CustomMultiTimer>) {
        viewModelScope.launch {
            preferencesRepo.setMultiTimersJson(BrahmastraCodec.encodeMultiTimers(list))
        }
    }

    private fun ensureMultiTimerTicker() {
        if (multiTimerJob?.isActive == true) return
        multiTimerJob = viewModelScope.launch {
            while (_multiTimers.value.any { it.isRunning }) {
                delay(1000L)
                val updated = _multiTimers.value.map { t ->
                    if (!t.isRunning) t
                    else {
                        val next = (t.remainingSeconds - 1L).coerceAtLeast(0L)
                        if (next == 0L) {
                            CustomRingtoneHelper.playAlertSound(appContext, t.soundKey, isAlarm = false, loop = false)
                            if (t.repeat) {
                                t.copy(remainingSeconds = t.totalSeconds, isRunning = true, isFinished = false)
                            } else {
                                t.copy(remainingSeconds = 0L, isRunning = false, isFinished = true)
                            }
                        } else {
                            t.copy(remainingSeconds = next)
                        }
                    }
                }
                _multiTimers.value = updated
            }
            persistMultiTimers(_multiTimers.value)
        }
    }

    fun addMultiTimer(label: String, totalSeconds: Long, soundKey: String, repeat: Boolean) {
        val safeSec = totalSeconds.coerceAtLeast(5L)
        val item = CustomMultiTimer(
            id = "mt_${System.currentTimeMillis()}",
            label = label.trim().ifBlank { "Timer" },
            totalSeconds = safeSec,
            remainingSeconds = safeSec,
            isRunning = false,
            soundKey = soundKey.ifBlank { "reminder_rapid_beep" },
            repeat = repeat,
            isFinished = false
        )
        val next = listOf(item) + _multiTimers.value
        _multiTimers.value = next
        persistMultiTimers(next)
    }

    fun toggleMultiTimer(id: String) {
        val next = _multiTimers.value.map { t ->
            if (t.id != id) t
            else if (t.isRunning) t.copy(isRunning = false)
            else t.copy(
                remainingSeconds = if (t.remainingSeconds <= 0L) t.totalSeconds else t.remainingSeconds,
                isRunning = true,
                isFinished = false
            )
        }
        _multiTimers.value = next
        persistMultiTimers(next)
        if (next.any { it.isRunning }) ensureMultiTimerTicker()
    }

    fun resetMultiTimer(id: String) {
        val next = _multiTimers.value.map { t ->
            if (t.id == id) t.copy(remainingSeconds = t.totalSeconds, isRunning = false, isFinished = false) else t
        }
        _multiTimers.value = next
        persistMultiTimers(next)
    }

    fun deleteMultiTimer(id: String) {
        val next = _multiTimers.value.filterNot { it.id == id }
        _multiTimers.value = next
        persistMultiTimers(next)
    }

    override fun onCleared() {
        syncEngine.stop()
        multiTimerJob?.cancel()
        super.onCleared()
    }

    // --- Live Timer ---
    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    fun setTimerDuration(seconds: Long, label: String = "Countdown Timer") {
        timerJob?.cancel()
        TaskFlowScheduler.cancelTimer(appContext)
        val prev = _timerState.value
        _timerState.value = TimerState(
            totalSeconds = seconds.coerceAtLeast(1L),
            remainingSeconds = seconds.coerceAtLeast(1L),
            isRunning = false,
            label = label,
            isFinished = false,
            soundKey = prev.soundKey,
            repeat = prev.repeat
        )
    }

    fun setTimerSoundKey(soundKey: String) {
        _timerState.value = _timerState.value.copy(soundKey = soundKey)
        viewModelScope.launch { preferencesRepo.setDefaultTimerSoundKey(soundKey) }
    }

    fun toggleTimerRepeat() {
        _timerState.value = _timerState.value.copy(repeat = !_timerState.value.repeat)
    }

    fun startOrPauseTimer() {
        val current = _timerState.value
        if (current.isRunning) {
            timerJob?.cancel()
            TaskFlowScheduler.cancelTimer(appContext)
            _timerState.value = current.copy(isRunning = false)
        } else {
            val remaining = if (current.remainingSeconds <= 0L) current.totalSeconds else current.remainingSeconds
            val endAt = System.currentTimeMillis() + remaining * 1000L
            TaskFlowScheduler.scheduleTimer(appContext, endAt, current.label, current.soundKey)
            _timerState.value = current.copy(remainingSeconds = remaining, isRunning = true, isFinished = false)
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerState.value.remainingSeconds > 0L && _timerState.value.isRunning) {
                    delay(1000L)
                    val cur = _timerState.value
                    val next = (cur.remainingSeconds - 1L).coerceAtLeast(0L)
                    if (next == 0L) {
                        if (cur.repeat) {
                            CustomRingtoneHelper.playAlertSound(appContext, cur.soundKey, isAlarm = false, loop = false)
                            val nextEnd = System.currentTimeMillis() + cur.totalSeconds * 1000L
                            TaskFlowScheduler.scheduleTimer(appContext, nextEnd, cur.label, cur.soundKey)
                            _timerState.value = cur.copy(
                                remainingSeconds = cur.totalSeconds,
                                isRunning = true,
                                isFinished = false
                            )
                        } else {
                            _timerState.value = cur.copy(
                                remainingSeconds = 0L,
                                isRunning = false,
                                isFinished = true
                            )
                        }
                    } else {
                        _timerState.value = cur.copy(remainingSeconds = next)
                    }
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        TaskFlowScheduler.cancelTimer(appContext)
        val total = _timerState.value.totalSeconds
        _timerState.value = _timerState.value.copy(remainingSeconds = total, isRunning = false, isFinished = false)
    }

    // --- Live Stopwatch ---
    private val _stopwatchState = MutableStateFlow(StopwatchState())
    val stopwatchState: StateFlow<StopwatchState> = _stopwatchState.asStateFlow()
    private var stopwatchJob: Job? = null
    private var stopwatchStartBase = 0L

    fun toggleStopwatch() {
        val current = _stopwatchState.value
        if (current.isRunning) {
            stopwatchJob?.cancel()
            _stopwatchState.value = current.copy(isRunning = false)
        } else {
            stopwatchStartBase = System.currentTimeMillis() - current.elapsedMillis
            _stopwatchState.value = current.copy(isRunning = true)
            stopwatchJob = viewModelScope.launch {
                while (_stopwatchState.value.isRunning) {
                    _stopwatchState.value = _stopwatchState.value.copy(
                        elapsedMillis = System.currentTimeMillis() - stopwatchStartBase
                    )
                    delay(40L)
                }
            }
        }
    }

    fun lapStopwatch() {
        val current = _stopwatchState.value
        if (current.elapsedMillis > 0L) {
            _stopwatchState.value = current.copy(laps = listOf(current.elapsedMillis) + current.laps)
        }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        _stopwatchState.value = StopwatchState()
    }

    // --- Focus Mode ---
    private val _focusState = MutableStateFlow(FocusState())
    val focusState: StateFlow<FocusState> = _focusState.asStateFlow()
    private var focusJob: Job? = null

    fun configureFocus(mode: String, minutes: Int) {
        focusJob?.cancel()
        TaskFlowScheduler.cancelTimer(appContext)
        _focusState.value = FocusState(
            mode = mode,
            selectedMinutes = minutes.coerceIn(1, 180),
            remainingSeconds = minutes.coerceIn(1, 180) * 60L,
            isRunning = false,
            completedBanner = false
        )
    }

    fun toggleFocusTimer() {
        val current = _focusState.value
        if (current.isRunning) {
            focusJob?.cancel()
            TaskFlowScheduler.cancelTimer(appContext)
            _focusState.value = current.copy(isRunning = false)
        } else {
            val remaining = if (current.remainingSeconds <= 0L) current.selectedMinutes * 60L else current.remainingSeconds
            val modeLabel = when (current.mode) {
                "STUDY" -> "Study Session"
                "BREAK" -> "Break Complete"
                else -> "Work Session"
            }
            TaskFlowScheduler.scheduleTimer(appContext, System.currentTimeMillis() + remaining * 1000L, modeLabel)
            _focusState.value = current.copy(remainingSeconds = remaining, isRunning = true, completedBanner = false)
            focusJob?.cancel()
            focusJob = viewModelScope.launch {
                while (_focusState.value.remainingSeconds > 0L && _focusState.value.isRunning) {
                    delay(1000L)
                    val next = (_focusState.value.remainingSeconds - 1L).coerceAtLeast(0L)
                    if (next == 0L) {
                        repository.recordFocusSession(
                            mode = _focusState.value.mode,
                            durationMinutes = _focusState.value.selectedMinutes,
                            label = modeLabel
                        )
                        _focusState.value = _focusState.value.copy(
                            remainingSeconds = 0L,
                            isRunning = false,
                            completedBanner = true
                        )
                    } else {
                        _focusState.value = _focusState.value.copy(remainingSeconds = next)
                    }
                }
            }
        }
    }

    fun resetFocusTimer() {
        focusJob?.cancel()
        TaskFlowScheduler.cancelTimer(appContext)
        val mins = _focusState.value.selectedMinutes
        _focusState.value = _focusState.value.copy(
            remainingSeconds = mins * 60L,
            isRunning = false,
            completedBanner = false
        )
    }

    // --- CRUD Helpers ---
    fun saveReminder(item: ReminderEntity) = viewModelScope.launch { repository.saveReminder(item) }
    fun toggleReminder(item: ReminderEntity) = viewModelScope.launch { repository.toggleReminderComplete(item) }
    fun snoozeReminder(item: ReminderEntity, minutes: Int = 10) = viewModelScope.launch { repository.snoozeReminder(item, minutes) }
    fun deleteReminder(id: Int) = viewModelScope.launch { repository.deleteReminder(id) }

    fun saveTask(item: TaskEntity) = viewModelScope.launch { repository.saveTask(item) }
    fun saveTaskWithMeta(item: TaskEntity, meta: TaskMeta) = viewModelScope.launch {
        val savedId = repository.saveTask(item)
        val map = BrahmastraCodec.decodeTaskMetaMap(preferencesRepo.preferences.first().taskMetaJson).toMutableMap()
        map[savedId] = meta
        preferencesRepo.setTaskMetaJson(BrahmastraCodec.encodeTaskMetaMap(map))
    }
    fun updateTaskMeta(taskId: Int, meta: TaskMeta) = viewModelScope.launch {
        val map = BrahmastraCodec.decodeTaskMetaMap(preferencesRepo.preferences.first().taskMetaJson).toMutableMap()
        map[taskId] = meta
        preferencesRepo.setTaskMetaJson(BrahmastraCodec.encodeTaskMetaMap(map))
    }
    fun toggleTask(item: TaskEntity) = viewModelScope.launch {
        val willBeCompleted = !item.isCompleted
        repository.toggleTaskComplete(item)
        val map = BrahmastraCodec.decodeTaskMetaMap(preferencesRepo.preferences.first().taskMetaJson).toMutableMap()
        val prev = map[item.id] ?: TaskMeta()
        map[item.id] = prev.copy(completedAtMillis = if (willBeCompleted) System.currentTimeMillis() else null)
        preferencesRepo.setTaskMetaJson(BrahmastraCodec.encodeTaskMetaMap(map))
    }
    fun deleteTask(id: Int) = viewModelScope.launch { repository.deleteTask(id) }

    fun saveAlarm(item: AlarmEntity) = viewModelScope.launch { repository.saveAlarm(item) }
    fun toggleAlarm(item: AlarmEntity) = viewModelScope.launch { repository.toggleAlarm(item) }
    fun deleteAlarm(id: Int) = viewModelScope.launch { repository.deleteAlarm(id) }

    fun saveEvent(item: CalendarEventEntity) = viewModelScope.launch { repository.saveEvent(item) }
    fun deleteEvent(id: Int) = viewModelScope.launch { repository.deleteEvent(id) }

    fun saveNote(item: NoteEntity) = viewModelScope.launch { repository.saveNote(item) }
    fun saveNoteWithMeta(item: NoteEntity, meta: NoteMeta) = viewModelScope.launch {
        val savedId = repository.saveNote(item)
        val map = BrahmastraCodec.decodeNoteMetaMap(preferencesRepo.preferences.first().noteMetaJson).toMutableMap()
        map[savedId] = meta
        preferencesRepo.setNoteMetaJson(BrahmastraCodec.encodeNoteMetaMap(map))
    }
    fun updateNoteMeta(noteId: Int, meta: NoteMeta) = viewModelScope.launch {
        val map = BrahmastraCodec.decodeNoteMetaMap(preferencesRepo.preferences.first().noteMetaJson).toMutableMap()
        map[noteId] = meta
        preferencesRepo.setNoteMetaJson(BrahmastraCodec.encodeNoteMetaMap(map))
    }
    fun toggleNotePin(item: NoteEntity) = viewModelScope.launch { repository.toggleNotePin(item) }
    fun deleteNote(id: Int) = viewModelScope.launch { repository.deleteNote(id) }

    fun saveHabit(item: HabitEntity) = viewModelScope.launch { repository.saveHabit(item) }
    fun saveHabitWithMeta(item: HabitEntity, meta: HabitMeta) = viewModelScope.launch {
        val savedId = repository.saveHabit(item)
        val map = BrahmastraCodec.decodeHabitMetaMap(preferencesRepo.preferences.first().habitMetaJson).toMutableMap()
        map[savedId] = meta
        preferencesRepo.setHabitMetaJson(BrahmastraCodec.encodeHabitMetaMap(map))
    }
    fun updateHabitMeta(habitId: Int, meta: HabitMeta) = viewModelScope.launch {
        val map = BrahmastraCodec.decodeHabitMetaMap(preferencesRepo.preferences.first().habitMetaJson).toMutableMap()
        map[habitId] = meta
        preferencesRepo.setHabitMetaJson(BrahmastraCodec.encodeHabitMetaMap(map))
    }
    fun deleteHabit(id: Int) = viewModelScope.launch { repository.deleteHabit(id) }
    fun toggleHabitLog(habitId: Int, dateKey: String, currentlyCompleted: Boolean) =
        viewModelScope.launch { repository.toggleHabitLog(habitId, dateKey, currentlyCompleted) }

    // --- Cross-Feature Actions ---
    fun convertNoteToTask(note: NoteEntity, customTitle: String? = null) = viewModelScope.launch {
        val cleanBody = note.content
            .lines()
            .filterNot { it.trim().startsWith("[img]") || it.trim().startsWith("[[IMG:") }
            .joinToString("\n")
            .trim()
        val taskId = repository.saveTask(
            TaskEntity(
                title = (customTitle ?: note.title).trim().ifBlank { "Task from Note" },
                description = cleanBody.take(280),
                priority = "MEDIUM",
                category = note.category.ifBlank { "Personal" }
            )
        )
        val map = BrahmastraCodec.decodeTaskMetaMap(preferencesRepo.preferences.first().taskMetaJson).toMutableMap()
        map[taskId] = TaskMeta(linkedNoteId = note.id)
        preferencesRepo.setTaskMetaJson(BrahmastraCodec.encodeTaskMetaMap(map))
    }

    fun attachReminderToItem(
        title: String,
        description: String = "",
        category: String = "Personal",
        priority: String = "MEDIUM",
        recurrence: String = "NONE",
        hour: Int = 9,
        minute: Int = 0
    ) = viewModelScope.launch {
        val prefs = preferencesRepo.preferences.first()
        var trigger = TimeUtils.combineDateAndTime(TimeUtils.todayDateKey(), hour, minute)
        if (trigger <= System.currentTimeMillis()) trigger += 24 * 60 * 60_000L
        val soundKey = prefs.defaultSoundKey
            .takeIf { it.isNotBlank() && it != "default" }
            ?: CustomRingtoneHelper.DEFAULT_REMINDER_SOUND
        repository.saveReminder(
            ReminderEntity(
                title = title.trim().ifBlank { "Reminder" },
                description = description.trim(),
                triggerAtMillis = trigger,
                recurrence = recurrence,
                priority = priority,
                category = category,
                soundKey = soundKey
            )
        )
    }

    fun createTaskFromHabit(habit: HabitEntity) = viewModelScope.launch {
        val taskId = repository.saveTask(
            TaskEntity(
                title = habit.name,
                description = "Daily habit task",
                priority = "MEDIUM",
                category = "Health"
            )
        )
        val map = BrahmastraCodec.decodeTaskMetaMap(preferencesRepo.preferences.first().taskMetaJson).toMutableMap()
        map[taskId] = TaskMeta(recurrence = "DAILY")
        preferencesRepo.setTaskMetaJson(BrahmastraCodec.encodeTaskMetaMap(map))
    }

    fun saveBedtimeSchedule(schedule: BedtimeSchedule) = viewModelScope.launch {
        preferencesRepo.setBedtimeScheduleJson(BrahmastraCodec.encodeBedtime(schedule))
    }

    fun clearAlarmHistory() = viewModelScope.launch {
        preferencesRepo.setAlarmHistoryJson("[]")
    }

    fun setDefaultAlarmSoundKey(soundKey: String) = viewModelScope.launch {
        preferencesRepo.setDefaultAlarmSoundKey(soundKey)
    }

    fun setDefaultTimerSoundKey(soundKey: String) = viewModelScope.launch {
        preferencesRepo.setDefaultTimerSoundKey(soundKey)
        _timerState.value = _timerState.value.copy(soundKey = soundKey)
    }

    fun setDefaultTimerMinutes(minutes: Int) = viewModelScope.launch {
        preferencesRepo.setDefaultTimerMinutes(minutes)
    }

    fun deleteFocusSession(id: Int) = viewModelScope.launch { repository.deleteFocusSession(id) }

    fun addWorldClock(city: String, country: String, timeZoneId: String) =
        viewModelScope.launch { repository.addWorldClock(city, country, timeZoneId) }

    fun deleteWorldClock(id: Int) = viewModelScope.launch { repository.deleteWorldClock(id) }

    // --- Preferences ---
    fun setUserName(name: String) = viewModelScope.launch {
        preferencesRepo.setUserName(name)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setThemeMode(mode: String) = viewModelScope.launch {
        preferencesRepo.setThemeMode(mode)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun completeOnboarding(name: String) = viewModelScope.launch {
        if (name.isNotBlank()) preferencesRepo.setUserName(name)
        preferencesRepo.setOnboardingComplete(true)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setNotificationsEnabled(enabled)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setVibrationEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setVibrationEnabled(enabled)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setDefaultSoundKey(soundKey: String) = viewModelScope.launch {
        preferencesRepo.setDefaultSoundKey(soundKey)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setLanguage(lang: String) = viewModelScope.launch {
        preferencesRepo.setLanguage(lang)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setSelectedWeatherCity(city: String) = viewModelScope.launch {
        preferencesRepo.setSelectedWeatherCity(city)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun toggleFavoriteTool(toolId: String) = viewModelScope.launch {
        preferencesRepo.toggleFavoriteTool(toolId)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setPrivacyHidePreviews(hide: Boolean) = viewModelScope.launch {
        preferencesRepo.setPrivacyHidePreviews(hide)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setAutoBackupEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setAutoBackupEnabled(enabled)
        syncEngine.syncProfilePreferences(preferencesRepo.preferences.first())
    }
    fun setAccentKey(key: String) = viewModelScope.launch { preferencesRepo.setAccentKey(key) }
    fun setCardStyle(style: String) = viewModelScope.launch { preferencesRepo.setCardStyle(style) }
    fun setBackgroundStyle(style: String) = viewModelScope.launch { preferencesRepo.setBackgroundStyle(style) }
    fun setCustomBackgroundSelected(version: Long) = viewModelScope.launch {
        preferencesRepo.setCustomBackgroundVersion(version)
        preferencesRepo.setBackgroundStyle("GALLERY")
    }
    fun setBackgroundDimAlpha(alpha: Float) = viewModelScope.launch {
        preferencesRepo.setBackgroundDimAlpha(alpha)
    }
    fun setIconStyle(style: String) = viewModelScope.launch { preferencesRepo.setIconStyle(style) }
    fun setFontScale(scale: Float) = viewModelScope.launch { preferencesRepo.setFontScale(scale) }
    fun setUse24HourClock(use24h: Boolean) = viewModelScope.launch {
        preferencesRepo.setUse24HourClock(use24h)
        com.example.widgets.RrWidgetUpdater.refreshAll(appContext)
    }
    fun setMyDaySectionsCsv(csv: String) = viewModelScope.launch { preferencesRepo.setMyDaySectionsCsv(csv) }
    fun setDailyFocusTargetMinutes(minutes: Int) = viewModelScope.launch { preferencesRepo.setDailyFocusTargetMinutes(minutes) }
    fun setSmartWakeAlarm(alarmId: Int, enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setSmartWakeAlarm(alarmId, enabled)
    }
    fun toggleFavoriteWorldClock(clockId: Int) = viewModelScope.launch {
        preferencesRepo.toggleFavoriteWorldClock(clockId)
    }
    fun toggleMeditationFavorite(soundKey: String) = viewModelScope.launch {
        preferencesRepo.toggleMeditationFavorite(soundKey)
    }
    fun setMeditationMixesJson(json: String) = viewModelScope.launch {
        preferencesRepo.setMeditationMixesJson(json)
    }
    fun setMeditationHistoryJson(json: String) = viewModelScope.launch {
        preferencesRepo.setMeditationHistoryJson(json)
    }
    fun setPrivateNotePin(pin: String) = viewModelScope.launch {
        preferencesRepo.setPrivateNotePin(pin)
    }
    fun toggleLockedNote(noteId: Int) = viewModelScope.launch {
        preferencesRepo.toggleLockedNote(noteId)
    }
    fun setReminderMetaJson(json: String) = viewModelScope.launch {
        preferencesRepo.setReminderMetaJson(json)
    }
    fun setHeyReminderEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setHeyReminderEnabled(enabled)
    }
    fun setAppLockEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepo.setAppLockEnabled(enabled)
    }
    fun setAppLockPinHash(pinHash: String) = viewModelScope.launch {
        preferencesRepo.setAppLockPinHash(pinHash)
    }
    fun setAppLockTimeoutSeconds(seconds: Int) = viewModelScope.launch {
        preferencesRepo.setAppLockTimeoutSeconds(seconds)
    }
    fun setAppLockHideRecents(hide: Boolean) = viewModelScope.launch {
        preferencesRepo.setAppLockHideRecents(hide)
    }
    fun saveAlarmWithSmartWake(item: AlarmEntity, smartWake: Boolean) = viewModelScope.launch {
        val savedId = repository.saveAlarm(item)
        preferencesRepo.setSmartWakeAlarm(savedId, smartWake)
        com.example.widgets.RrWidgetUpdater.refreshAll(appContext)
    }
    fun refreshWidgets() {
        com.example.widgets.RrWidgetUpdater.refreshAll(appContext)
    }

    // --- Cloud Recovery & Backup Actions ---
    suspend fun pullCloudNow(): Result<Int> = syncEngine.pullCloudNow()
    suspend fun createManualBackup(label: String = "Manual Backup"): Result<BackupSnapshot> =
        syncEngine.createBackup(label, "MANUAL")
    suspend fun restoreFromBackup(snapshot: BackupSnapshot): Result<Int> =
        syncEngine.restoreFromBackup(snapshot)
    suspend fun restoreDeletedItem(recordId: String): Boolean =
        syncEngine.restoreDeletedItem(recordId)
    suspend fun restoreAllDeleted(): Int =
        syncEngine.restoreAllDeleted()
    suspend fun permanentlyDeleteItem(recordId: String) =
        syncEngine.permanentlyDeleteItem(recordId)
    suspend fun flushPendingSync() =
        syncEngine.flushPendingQueue()

    suspend fun clearLocalDataBeforeSignOut() {
        syncEngine.stop()
        db.reminderDao().getAllSync().forEach { TaskFlowScheduler.cancelReminder(appContext, it.id) }
        db.alarmDao().getAllSync().forEach { TaskFlowScheduler.cancelAlarm(appContext, it.id) }
        db.clearAllUserData()
        preferencesRepo.clearSessionTimestamps()
    }

    suspend fun deleteAllCloudData(): Result<Unit> = syncEngine.deleteAllCloudData()
}
