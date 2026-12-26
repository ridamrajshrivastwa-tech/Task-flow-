package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.BackupSnapshot
import com.example.data.cloud.CloudSyncEngine
import com.example.data.cloud.SyncBannerState
import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.data.local.RecentlyDeletedEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskFlowDatabase
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WorldClockEntity
import com.example.data.repository.TaskFlowRepository
import com.example.notifications.TaskFlowScheduler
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
    val isFinished: Boolean = false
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

    override fun onCleared() {
        syncEngine.stop()
        super.onCleared()
    }

    // --- Live Timer ---
    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    fun setTimerDuration(seconds: Long, label: String = "Countdown Timer") {
        timerJob?.cancel()
        TaskFlowScheduler.cancelTimer(appContext)
        _timerState.value = TimerState(
            totalSeconds = seconds.coerceAtLeast(1L),
            remainingSeconds = seconds.coerceAtLeast(1L),
            isRunning = false,
            label = label,
            isFinished = false
        )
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
            TaskFlowScheduler.scheduleTimer(appContext, endAt, current.label)
            _timerState.value = current.copy(remainingSeconds = remaining, isRunning = true, isFinished = false)
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerState.value.remainingSeconds > 0L && _timerState.value.isRunning) {
                    delay(1000L)
                    val next = (_timerState.value.remainingSeconds - 1L).coerceAtLeast(0L)
                    _timerState.value = _timerState.value.copy(
                        remainingSeconds = next,
                        isRunning = next > 0L,
                        isFinished = next == 0L
                    )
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
    fun toggleTask(item: TaskEntity) = viewModelScope.launch { repository.toggleTaskComplete(item) }
    fun deleteTask(id: Int) = viewModelScope.launch { repository.deleteTask(id) }

    fun saveAlarm(item: AlarmEntity) = viewModelScope.launch { repository.saveAlarm(item) }
    fun toggleAlarm(item: AlarmEntity) = viewModelScope.launch { repository.toggleAlarm(item) }
    fun deleteAlarm(id: Int) = viewModelScope.launch { repository.deleteAlarm(id) }

    fun saveEvent(item: CalendarEventEntity) = viewModelScope.launch { repository.saveEvent(item) }
    fun deleteEvent(id: Int) = viewModelScope.launch { repository.deleteEvent(id) }

    fun saveNote(item: NoteEntity) = viewModelScope.launch { repository.saveNote(item) }
    fun toggleNotePin(item: NoteEntity) = viewModelScope.launch { repository.toggleNotePin(item) }
    fun deleteNote(id: Int) = viewModelScope.launch { repository.deleteNote(id) }

    fun saveHabit(item: HabitEntity) = viewModelScope.launch { repository.saveHabit(item) }
    fun deleteHabit(id: Int) = viewModelScope.launch { repository.deleteHabit(id) }
    fun toggleHabitLog(habitId: Int, dateKey: String, currentlyCompleted: Boolean) =
        viewModelScope.launch { repository.toggleHabitLog(habitId, dateKey, currentlyCompleted) }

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
