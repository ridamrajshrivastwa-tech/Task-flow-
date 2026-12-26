package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiParsedCommand
import com.example.ai.TaskFlowAiEngine
import com.example.data.local.AiMessageEntity
import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.HabitEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.weather.WorldCityCatalog
import com.example.notifications.CustomRingtoneHelper
import com.example.util.TimeUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AiAssistantViewModel"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Thinking : AiUiState
    data class Error(val message: String) : AiUiState
}

data class PendingConfirmation(
    val command: AiParsedCommand,
    val description: String,
    val matchedReminderId: Int? = null,
    val matchedTaskId: Int? = null,
    val matchedAlarmId: Int? = null
)

class AiAssistantViewModel(
    private val mainViewModel: TaskFlowViewModel
) : ViewModel() {

    private val engine = TaskFlowAiEngine()

    val messages: StateFlow<List<AiMessageEntity>> = mainViewModel.repository.aiMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _latestSpokenReply = MutableStateFlow<Pair<Long, String>?>(null)
    val latestSpokenReply: StateFlow<Pair<Long, String>?> = _latestSpokenReply.asStateFlow()

    private fun emitSpoken(text: String) {
        val clean = text.trim()
        if (clean.isNotEmpty()) {
            _latestSpokenReply.value = System.currentTimeMillis() to clean
        }
    }

    fun clearSpokenReply() {
        _latestSpokenReply.value = null
    }

    fun sendCommand(
        text: String,
        heyReminderEnabled: Boolean = true,
        onStartTimerRequested: () -> Unit = {},
        onStartMeditationRequested: () -> Unit = {},
        onShowWeatherRequested: () -> Unit = {},
        onShowWeatherCity: (String) -> Unit = {},
        onShowHabitsRequested: () -> Unit = {}
    ) {
        val raw = text.trim()
        if (raw.isEmpty()) return
        val trimmed = stripWakePhrase(raw, heyReminderEnabled)

        viewModelScope.launch {
            mainViewModel.repository.saveAiMessage(isUser = true, text = raw)
            _uiState.value = AiUiState.Thinking

            val activeReminders = mainViewModel.reminders.value.filter { !it.isCompleted }
            val activeTasks = mainViewModel.tasks.value.filter { !it.isCompleted }
            val allAlarms = mainViewModel.alarms.value
            val allNotes = mainViewModel.notes.value
            val todayKey = TimeUtils.todayDateKey()
            val todayEvents = mainViewModel.events.value.filter { it.dateKey == todayKey }
            val upcomingEvents = mainViewModel.events.value.filter { it.dateKey >= todayKey }.sortedBy { it.dateKey }

            val summary = buildString {
                appendLine("Upcoming reminders (${activeReminders.size}): " +
                    activeReminders.take(6).joinToString("; ") { "${it.title} at ${TimeUtils.formatShortDateTime(it.triggerAtMillis)}" })
                appendLine("Pending tasks (${activeTasks.size}): " +
                    activeTasks.take(6).joinToString("; ") { it.title })
                appendLine("Alarms (${allAlarms.size}): " +
                    allAlarms.take(6).joinToString("; ") { "${it.label} ${TimeUtils.formatTime12h(it.hour, it.minute)} (${if (it.isEnabled) "On" else "Off"})" })
                appendLine("Notes (${allNotes.size}): " +
                    allNotes.take(6).joinToString("; ") { it.title })
                appendLine("Today's events (${todayEvents.size}): " +
                    todayEvents.take(5).joinToString("; ") { "${it.title} (${TimeUtils.formatTime12h(it.startHour, it.startMinute)})" })
            }

            try {
                val cmd = engine.interpretCommand(trimmed, summary)
                _uiState.value = AiUiState.Idle
                handleParsedCommand(
                    cmd = cmd,
                    activeReminders = activeReminders,
                    activeTasks = activeTasks,
                    allAlarms = allAlarms,
                    allNotes = allNotes,
                    todayEvents = todayEvents,
                    upcomingEvents = upcomingEvents,
                    onStartTimerRequested = onStartTimerRequested,
                    onStartMeditationRequested = onStartMeditationRequested,
                    onShowWeatherRequested = onShowWeatherRequested,
                    onShowWeatherCity = onShowWeatherCity,
                    onShowHabitsRequested = onShowHabitsRequested
                )
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    Log.w(TAG, "AI timed out; falling back to local parser", e)
                    _uiState.value = AiUiState.Idle
                    val localCmd = parseOfflineCommand(trimmed, todayKey)
                    handleParsedCommand(
                        cmd = localCmd,
                        activeReminders = activeReminders,
                        activeTasks = activeTasks,
                        allAlarms = allAlarms,
                        allNotes = allNotes,
                        todayEvents = todayEvents,
                        upcomingEvents = upcomingEvents,
                        onStartTimerRequested = onStartTimerRequested,
                        onStartMeditationRequested = onStartMeditationRequested,
                        onShowWeatherRequested = onShowWeatherRequested,
                        onShowWeatherCity = onShowWeatherCity,
                        onShowHabitsRequested = onShowHabitsRequested
                    )
                } else {
                    throw e
                }
            } catch (e: Exception) {
                Log.w(TAG, "Cloud AI unavailable; using offline RR AI parser", e)
                _uiState.value = AiUiState.Idle
                val localCmd = parseOfflineCommand(trimmed, todayKey)
                handleParsedCommand(
                    cmd = localCmd,
                    activeReminders = activeReminders,
                    activeTasks = activeTasks,
                    allAlarms = allAlarms,
                    allNotes = allNotes,
                    todayEvents = todayEvents,
                    upcomingEvents = upcomingEvents,
                    onStartTimerRequested = onStartTimerRequested,
                    onStartMeditationRequested = onStartMeditationRequested,
                    onShowWeatherRequested = onShowWeatherRequested,
                    onShowWeatherCity = onShowWeatherCity,
                    onShowHabitsRequested = onShowHabitsRequested
                )
            }
        }
    }

    private suspend fun reply(text: String, actionSummary: String = "", speak: Boolean = true) {
        mainViewModel.repository.saveAiMessage(isUser = false, text = text, actionSummary = actionSummary)
        if (speak) emitSpoken(text)
    }

    private suspend fun handleParsedCommand(
        cmd: AiParsedCommand,
        activeReminders: List<ReminderEntity>,
        activeTasks: List<TaskEntity>,
        allAlarms: List<AlarmEntity>,
        allNotes: List<NoteEntity>,
        todayEvents: List<CalendarEventEntity>,
        upcomingEvents: List<CalendarEventEntity>,
        onStartTimerRequested: () -> Unit,
        onStartMeditationRequested: () -> Unit = {},
        onShowWeatherRequested: () -> Unit = {},
        onShowWeatherCity: (String) -> Unit = {},
        onShowHabitsRequested: () -> Unit = {}
    ) {
        when (cmd.actionType) {
            "CREATE_REMINDER" -> {
                var trigger = TimeUtils.combineDateAndTime(cmd.dateKey, cmd.hour, cmd.minute)
                if (trigger < System.currentTimeMillis()) trigger += 24 * 60 * 60_000L
                mainViewModel.repository.saveReminder(
                    ReminderEntity(
                        title = cmd.title,
                        description = cmd.description,
                        triggerAtMillis = trigger,
                        recurrence = cmd.recurrence,
                        priority = cmd.priority,
                        category = cmd.category,
                        soundKey = mainViewModel.preferences.value.defaultSoundKey
                            .takeIf { it.isNotBlank() && it != "default" }
                            ?: CustomRingtoneHelper.DEFAULT_REMINDER_SOUND
                    )
                )
                reply(cmd.replyText, "Reminder added: ${cmd.title} • ${TimeUtils.formatShortDateTime(trigger)}")
            }
            "COMPLETE_REMINDER" -> {
                val match = matchByQuery(activeReminders, cmd.targetQuery.ifBlank { cmd.title }) { it.title }
                if (match != null) {
                    mainViewModel.repository.toggleReminderComplete(match)
                    reply("Marked reminder \"${match.title}\" as completed.", "Reminder completed")
                } else {
                    reply("I couldn't find an upcoming reminder matching \"${cmd.targetQuery.ifBlank { cmd.title }}\".")
                }
            }
            "CREATE_ALARM" -> {
                mainViewModel.repository.saveAlarm(
                    AlarmEntity(
                        label = cmd.title.ifBlank { "Alarm" },
                        hour = cmd.hour,
                        minute = cmd.minute,
                        soundKey = CustomRingtoneHelper.DEFAULT_ALARM_SOUND
                    )
                )
                reply(cmd.replyText, "Alarm set: ${TimeUtils.formatTime12h(cmd.hour, cmd.minute)}")
            }
            "SHOW_ALARMS" -> {
                val listText = if (allAlarms.isEmpty()) {
                    "You have no alarms set right now."
                } else {
                    allAlarms.take(6).joinToString("\n") {
                        "• ${TimeUtils.formatTime12h(it.hour, it.minute)} — ${it.label} (${if (it.isEnabled) "On" else "Off"})"
                    }
                }
                reply(listText, "${allAlarms.count { it.isEnabled }} active alarm(s)")
            }
            "CANCEL_ALARM" -> {
                val q = cmd.targetQuery.ifBlank { cmd.title }
                val match = allAlarms.firstOrNull {
                    it.label.contains(q, ignoreCase = true) ||
                        q.contains(it.label, ignoreCase = true) ||
                        TimeUtils.formatTime12h(it.hour, it.minute).contains(q, ignoreCase = true)
                } ?: if (allAlarms.size == 1 && q.isBlank()) allAlarms.first() else null
                if (match != null) {
                    val desc = "Delete alarm \"${match.label}\" (${TimeUtils.formatTime12h(match.hour, match.minute)})?"
                    _pendingConfirmation.value = PendingConfirmation(
                        command = cmd,
                        description = desc,
                        matchedAlarmId = match.id
                    )
                    emitSpoken(desc)
                } else {
                    reply("I couldn't find an alarm matching \"$q\".")
                }
            }
            "CREATE_TASK" -> {
                mainViewModel.repository.saveTask(
                    TaskEntity(
                        title = cmd.title,
                        description = cmd.description,
                        priority = cmd.priority,
                        category = cmd.category
                    )
                )
                reply(cmd.replyText, "Task created: ${cmd.title}")
            }
            "COMPLETE_TASK" -> {
                val match = matchByQuery(activeTasks, cmd.targetQuery.ifBlank { cmd.title }) { it.title }
                if (match != null) {
                    mainViewModel.repository.toggleTaskComplete(match)
                    reply("Marked task \"${match.title}\" as completed.", "Task completed")
                } else {
                    reply("I couldn't find a pending task matching \"${cmd.targetQuery.ifBlank { cmd.title }}\".")
                }
            }
            "SHOW_TASKS" -> {
                val listText = if (activeTasks.isEmpty()) {
                    "You have no pending tasks right now. Great job!"
                } else {
                    activeTasks.take(8).joinToString("\n") { "• ${it.title} (${it.priority.lowercase()})" }
                }
                reply(listText, "${activeTasks.size} pending task(s)")
            }
            "CREATE_NOTE" -> {
                mainViewModel.repository.saveNote(
                    NoteEntity(
                        title = cmd.title,
                        content = cmd.description.ifBlank { cmd.title },
                        category = cmd.category
                    )
                )
                reply(cmd.replyText, "Note saved: ${cmd.title}")
            }
            "SEARCH_NOTES" -> {
                val q = cmd.targetQuery.ifBlank { cmd.title }.trim()
                val matches = if (q.isBlank()) allNotes.take(5) else allNotes.filter {
                    it.title.contains(q, ignoreCase = true) || it.content.contains(q, ignoreCase = true)
                }
                val text = if (matches.isEmpty()) {
                    "No notes matched \"$q\"."
                } else {
                    matches.take(5).joinToString("\n") { "• ${it.title}: ${it.content.take(70)}" }
                }
                reply(text, "${matches.size} note(s) found")
            }
            "READ_NOTE" -> {
                val q = cmd.targetQuery.ifBlank { cmd.title }.trim()
                val match = allNotes.firstOrNull {
                    it.title.contains(q, ignoreCase = true) ||
                        q.contains(it.title, ignoreCase = true) ||
                        it.content.contains(q, ignoreCase = true)
                } ?: allNotes.firstOrNull()
                if (match != null) {
                    val contentText = match.content.ifBlank { "(This note is empty.)" }
                    reply(
                        text = "${match.title}\n\n$contentText",
                        actionSummary = "Matched note"
                    )
                } else {
                    reply("You don't have any saved notes yet.")
                }
            }
            "CREATE_EVENT" -> {
                mainViewModel.repository.saveEvent(
                    CalendarEventEntity(
                        title = cmd.title,
                        description = cmd.description,
                        dateKey = cmd.dateKey,
                        startHour = cmd.hour,
                        startMinute = cmd.minute,
                        endHour = (cmd.hour + 1).coerceAtMost(23),
                        endMinute = cmd.minute,
                        category = cmd.category
                    )
                )
                reply(cmd.replyText, "Event scheduled: ${cmd.title} on ${cmd.dateKey}")
            }
            "START_TIMER" -> {
                mainViewModel.setTimerDuration(cmd.durationMinutes * 60L, cmd.title.ifBlank { "Timer" })
                mainViewModel.startOrPauseTimer()
                reply(cmd.replyText, "Started ${cmd.durationMinutes}-minute timer")
                onStartTimerRequested()
            }
            "PAUSE_TIMER" -> {
                if (mainViewModel.timerState.value.isRunning) {
                    mainViewModel.startOrPauseTimer()
                    reply("Paused your countdown timer.", "Timer paused")
                } else {
                    reply("No timer is currently running.")
                }
            }
            "RESET_TIMER" -> {
                mainViewModel.resetTimer()
                reply("Your timer has been reset.", "Timer reset")
            }
            "SHOW_REMINDERS" -> {
                val listText = if (activeReminders.isEmpty()) {
                    "You have no upcoming reminders right now."
                } else {
                    activeReminders.take(6).joinToString("\n") {
                        "• ${it.title} — ${TimeUtils.formatShortDateTime(it.triggerAtMillis)}"
                    }
                }
                reply(listText, "${activeReminders.size} upcoming")
            }
            "SHOW_SCHEDULE" -> {
                val scheduleText = buildString {
                    if (todayEvents.isEmpty() && upcomingEvents.isEmpty() && activeReminders.isEmpty() && activeTasks.isEmpty()) {
                        append("Your schedule today is completely clear!")
                    } else {
                        if (todayEvents.isNotEmpty()) {
                            appendLine("Events today:")
                            todayEvents.forEach { appendLine("• ${TimeUtils.formatTime12h(it.startHour, it.startMinute)} — ${it.title}") }
                        } else if (upcomingEvents.isNotEmpty()) {
                            appendLine("Upcoming events:")
                            upcomingEvents.take(4).forEach { appendLine("• ${it.dateKey} ${TimeUtils.formatTime12h(it.startHour, it.startMinute)} — ${it.title}") }
                        }
                        if (activeReminders.isNotEmpty()) {
                            appendLine("Reminders:")
                            activeReminders.take(4).forEach { appendLine("• ${it.title} (${TimeUtils.formatShortDateTime(it.triggerAtMillis)})") }
                        }
                        if (activeTasks.isNotEmpty()) {
                            appendLine("Pending tasks: ${activeTasks.size}")
                        }
                    }
                }.trim()
                reply(scheduleText, "Schedule overview")
            }
            "DELETE_REMINDER" -> {
                val match = matchByQuery(activeReminders, cmd.targetQuery.ifBlank { cmd.title }) { it.title }
                if (match != null) {
                    val desc = "Delete reminder \"${match.title}\"?"
                    _pendingConfirmation.value = PendingConfirmation(
                        command = cmd,
                        description = desc,
                        matchedReminderId = match.id
                    )
                    emitSpoken(desc)
                } else {
                    reply("I couldn't find a matching reminder for \"${cmd.targetQuery}\".")
                }
            }
            "DELETE_TASK" -> {
                val match = matchByQuery(activeTasks, cmd.targetQuery.ifBlank { cmd.title }) { it.title }
                if (match != null) {
                    val desc = "Delete task \"${match.title}\"?"
                    _pendingConfirmation.value = PendingConfirmation(
                        command = cmd,
                        description = desc,
                        matchedTaskId = match.id
                    )
                    emitSpoken(desc)
                } else {
                    reply("I couldn't find a matching task for \"${cmd.targetQuery}\".")
                }
            }
            "START_MEDITATION" -> {
                reply(cmd.replyText.ifBlank { "Opening Meditation Sanctuary." }, "Launching Meditation")
                onStartMeditationRequested()
            }
            "SHOW_WEATHER" -> {
                val city = cmd.targetQuery.trim()
                if (city.isNotBlank()) {
                    onShowWeatherCity(city)
                    reply("Showing live weather for $city.", "Weather: $city")
                } else {
                    reply(cmd.replyText.ifBlank { "Opening Weather." }, "Launching Weather")
                }
                onShowWeatherRequested()
            }
            "SHOW_HABITS" -> {
                reply(cmd.replyText.ifBlank { "Opening Habit Tracker." }, "Launching Habits")
                onShowHabitsRequested()
            }
            "ADD_HABIT" -> {
                val habitName = cmd.title.trim().ifBlank { "Daily Habit" }
                mainViewModel.repository.saveHabit(HabitEntity(name = habitName))
                reply("Added habit \"$habitName\" to your tracker.", "Habit added: $habitName")
            }
            "WORLD_CLOCK_TIME" -> {
                val q = cmd.targetQuery.ifBlank { cmd.title }.trim()
                val match = WorldCityCatalog.cities.firstOrNull {
                    it.city.contains(q, ignoreCase = true) ||
                        q.contains(it.city, ignoreCase = true) ||
                        it.country.contains(q, ignoreCase = true)
                }
                if (match != null) {
                    val info = TimeUtils.worldClockInfo(match.timeZoneId, use24h = mainViewModel.preferences.value.use24HourClock)
                    reply(
                        "It is currently ${info.timeText} (${info.dateText}) in ${match.city}, ${match.country} (${info.offsetLabel} vs IST).",
                        "World Clock: ${match.city}"
                    )
                } else {
                    val ist = TimeUtils.worldClockInfo(TimeUtils.INDIA_TIME_ZONE.id, use24h = mainViewModel.preferences.value.use24HourClock)
                    reply(
                        "Right now in India (IST) it is ${ist.timeText}. Try asking about London, Tokyo, Dubai, New York, or Singapore!",
                        "IST: ${ist.timeText}"
                    )
                }
            }
            else -> {
                reply(cmd.replyText)
            }
        }
    }

    private fun <T> matchByQuery(items: List<T>, query: String, label: (T) -> String): T? {
        val q = query.trim()
        if (q.isBlank()) return null
        return items.firstOrNull {
            val l = label(it)
            l.contains(q, ignoreCase = true) || q.contains(l, ignoreCase = true)
        }
    }

    fun confirmPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            pending.matchedReminderId?.let {
                mainViewModel.repository.deleteReminder(it)
                reply("Done, I deleted that reminder.", "Reminder deleted")
            }
            pending.matchedTaskId?.let {
                mainViewModel.repository.deleteTask(it)
                reply("Done, I deleted that task.", "Task deleted")
            }
            pending.matchedAlarmId?.let {
                mainViewModel.repository.deleteAlarm(it)
                reply("Done, I deleted that alarm.", "Alarm deleted")
            }
        }
    }

    fun cancelPendingAction() {
        _pendingConfirmation.value = null
        viewModelScope.launch {
            reply("Cancelled. Nothing was deleted.")
        }
    }

    fun clearHistory() = viewModelScope.launch {
        mainViewModel.repository.clearAiHistory()
    }

    fun dismissError() {
        _uiState.value = AiUiState.Idle
    }

    companion object {
        internal fun stripWakePhrase(raw: String, heyReminderEnabled: Boolean = true): String {
            val trimmed = raw.trim()
            if (!heyReminderEnabled) return trimmed
            val stripped = trimmed
                .replace(Regex("^(hey|hi|ok|okay|hello|सुनो|हे)\\s+(rr\\s+)?reminder[,\\s]*", RegexOption.IGNORE_CASE), "")
                .trim()
            return stripped.ifBlank { trimmed }
        }

        internal fun parseOfflineCommand(
            input: String,
            todayKey: String,
            nowMillis: Long = System.currentTimeMillis()
        ): AiParsedCommand {
            val lower = input.lowercase().trim()

            // Relative offset parser: "in 15 minutes", "in 2 hours", "10 min baad"
            val relRegex = Regex(
                "(?:in\\s+)?(\\d{1,3})\\s*(min|mins|minute|minutes|hr|hrs|hour|hours|ghante|ghanta)\\b(?:\\s*(baad|later))?",
                RegexOption.IGNORE_CASE
            )
            val isRelative = Regex("\\bin\\s+\\d{1,3}\\s*(min|mins|minute|minutes|hr|hrs|hour|hours)\\b|\\d{1,3}\\s*(min|mins|minute|minutes|ghante|ghanta)\\s*baad", RegexOption.IGNORE_CASE)
                .containsMatchIn(lower)
            val relMatch = if (isRelative) relRegex.find(lower) else null

            var dateKey = if ("tomorrow" in lower || Regex("\\bkal\\b").containsMatchIn(lower)) {
                TimeUtils.formatDateKey(nowMillis + 24 * 60 * 60_000L)
            } else {
                todayKey
            }

            var hour = 9
            var minute = 0
            var parsedExplicitTime = false

            if (relMatch != null) {
                val amount = relMatch.groupValues[1].toIntOrNull() ?: 10
                val unit = relMatch.groupValues[2].lowercase()
                val deltaMillis = if (unit.startsWith("h") || unit.startsWith("g")) {
                    amount * 60L * 60_000L
                } else {
                    amount * 60_000L
                }
                val targetCal = java.util.Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply {
                    timeInMillis = nowMillis + deltaMillis
                }
                hour = targetCal.get(java.util.Calendar.HOUR_OF_DAY)
                minute = targetCal.get(java.util.Calendar.MINUTE)
                dateKey = TimeUtils.formatDateKey(targetCal.timeInMillis)
                parsedExplicitTime = true
            } else {
                val timeRegex = Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|baje)?\\b", RegexOption.IGNORE_CASE)
                val tm = timeRegex.find(lower)
                if (tm != null) {
                    var h = tm.groupValues[1].toIntOrNull() ?: 9
                    val m = tm.groupValues[2].toIntOrNull() ?: 0
                    val mer = tm.groupValues[3].lowercase()
                    val isEveningHint = "evening" in lower || "night" in lower || "afternoon" in lower ||
                        "shaam" in lower || "sham" in lower || "raat" in lower || "dopahar" in lower
                    val isMorningHint = "morning" in lower || "subah" in lower || "savere" in lower
                    if (mer == "pm" && h in 1..11) h += 12
                    else if (mer == "am" && h == 12) h = 0
                    else if (mer != "am" && isEveningHint && h in 1..11) h += 12
                    else if (mer != "pm" && isMorningHint && h == 12) h = 0
                    if (h in 0..23 && m in 0..59) {
                        hour = h
                        minute = m
                        parsedExplicitTime = true
                    }
                } else if ("evening" in lower || "shaam" in lower || "sham" in lower) {
                    hour = 18; minute = 0
                } else if ("night" in lower || "raat" in lower) {
                    hour = 21; minute = 0
                } else if ("afternoon" in lower || "dopahar" in lower) {
                    hour = 14; minute = 0
                } else if ("morning" in lower || "subah" in lower) {
                    hour = 7; minute = 0
                }
            }

            val recurrence = when {
                "daily" in lower || "every day" in lower || "roz" in lower || "roj" in lower -> "DAILY"
                "weekly" in lower || "every week" in lower -> "WEEKLY"
                "monthly" in lower || "every month" in lower -> "MONTHLY"
                else -> "NONE"
            }

            fun base(
                actionType: String,
                title: String = input.take(48),
                desc: String = "",
                duration: Int = 20,
                target: String = "",
                confirm: Boolean = false,
                reply: String = "Done!"
            ) = AiParsedCommand(
                actionType = actionType,
                title = title.trim().ifBlank { "Item" },
                description = desc,
                dateKey = dateKey,
                hour = hour,
                minute = minute,
                durationMinutes = duration,
                priority = if ("urgent" in lower || "important" in lower || "high" in lower || "zaroori" in lower) "HIGH" else "MEDIUM",
                recurrence = recurrence,
                category = when {
                    "study" in lower || "exam" in lower || "padh" in lower -> "Study"
                    "work" in lower || "meeting" in lower || "office" in lower -> "Work"
                    "shop" in lower || "buy" in lower || "grocery" in lower || "milk" in lower -> "Shopping"
                    "health" in lower || "gym" in lower || "water" in lower || "medicine" in lower || "paani" in lower || "dawa" in lower -> "Health"
                    else -> "Personal"
                },
                targetQuery = target,
                requiresConfirmation = confirm,
                replyText = reply
            )

            val isQuestionOrList = lower.startsWith("show ") || lower.startsWith("list ") ||
                lower.startsWith("what ") || lower.startsWith("read ") || lower.startsWith("search ") ||
                lower.startsWith("find ") || "my " in lower
            val isCancelOrDelete = "cancel" in lower || "delete" in lower || "remove" in lower ||
                "turn off" in lower || "hatado" in lower || "hata do" in lower || "band kar" in lower
            val isComplete = "complete" in lower || "finish" in lower || "mark done" in lower ||
                "done with" in lower || "ho gaya" in lower

            val cleanTimeTokens = Regex(
                "\\b(at|for|on|in|tomorrow|today|kal|aaj|subah|shaam|sham|raat|dopahar|morning|afternoon|evening|night|daily|weekly|monthly|every day|baad|later|please|plz|set|create|add|new|a|an|the|my|to|laga\\s*do|laga\\s*de|lagao|yaad\\s*dila\\s*do|yaad\\s*dila\\s*de|yaad\\s*dilao|remind\\s*me|alarm|wake\\s*me\\s*up|task|todo|to-do|reminder|cancel|delete|remove|turn\\s*off|complete|finish|mark\\s*done|done\\s*with|event|schedule|baje)\\b|\\d{1,2}(:\\d{2})?\\s*(am|pm|min|mins|minute|minutes|hr|hrs|hour|hours)?",
                RegexOption.IGNORE_CASE
            )

            fun extractSubject(fallback: String): String =
                input.replace(cleanTimeTokens, " ").replace(Regex("\\s+"), " ").trim(' ', ',', '.', ':', '-').ifBlank { fallback }

            return when {
                "meditat" in lower || "breath" in lower || "relax" in lower || "calm" in lower || "dhyan" in lower ->
                    base("START_MEDITATION", "Meditation", reply = "Opening Meditation Sanctuary for you.")
                Regex("\\btime in\\s+([a-zA-Z\\s]{2,25})").containsMatchIn(lower) -> {
                    val city = Regex("\\btime in\\s+([a-zA-Z\\s]{2,25})").find(input)?.groupValues?.get(1)?.trim(' ', '?', '.', ',') ?: ""
                    base("WORLD_CLOCK_TIME", title = city, target = city, reply = "Checking time in $city.")
                }
                "weather" in lower || "forecast" in lower || "temperature" in lower || "mausam" in lower || "barish" in lower -> {
                    val cityMatch = Regex("(?:weather|forecast|temperature|mausam)\\s+(?:in|of|for)\\s+([a-zA-Z\\s]{2,25})", RegexOption.IGNORE_CASE).find(input)
                        ?: Regex("(?:show|check|get)?\\s*([a-zA-Z\\s]{2,20})\\s+(?:weather|forecast|mausam)", RegexOption.IGNORE_CASE).find(input)
                    val rawCity = cityMatch?.groupValues?.get(1)?.trim(' ', '?', '.', ',')
                        ?.replace(Regex("^(show|check|get|open|live|the|today|my|in|for|of)\\s+", RegexOption.IGNORE_CASE), "")
                        ?.trim() ?: ""
                    val validCity = rawCity.takeIf { it.length >= 2 && it.lowercase() !in setOf("the", "live", "today", "my", "open", "show", "check", "me") } ?: ""
                    base("SHOW_WEATHER", title = validCity.ifBlank { "Weather" }, target = validCity, reply = if (validCity.isNotBlank()) "Opening live weather for $validCity." else "Opening live Weather forecast.")
                }
                ("add" in lower || "create" in lower || "new" in lower || "start" in lower || "track" in lower) && "habit" in lower -> {
                    val name = input.replace(Regex("\\b(add|create|new|start|track|a|my|daily|habit|to|for|please)\\b", RegexOption.IGNORE_CASE), " ")
                        .replace(Regex("\\s+"), " ").trim(' ', ',', '.', ':', '-').ifBlank { "Daily Habit" }
                    base("ADD_HABIT", title = name, reply = "Adding habit \"$name\".")
                }
                "habit" in lower || "streak" in lower ->
                    base("SHOW_HABITS", "Habits", reply = "Opening your Habit Tracker.")
                "pause timer" in lower || "stop timer" in lower ->
                    base("PAUSE_TIMER", reply = "Pausing your timer.")
                "reset timer" in lower ->
                    base("RESET_TIMER", reply = "Resetting your timer.")
                "timer" in lower || "countdown" in lower || "focus" in lower || "pomodoro" in lower -> {
                    val mins = Regex("(\\d+)\\s*(min|mins|minute|minutes|m\\b)", RegexOption.IGNORE_CASE)
                        .find(lower)?.groupValues?.get(1)?.toIntOrNull()
                        ?: if ("focus" in lower || "pomodoro" in lower) 25 else 20
                    val label = if ("focus" in lower || "pomodoro" in lower) "Focus Session" else "Timer"
                    base("START_TIMER", label, duration = mins.coerceIn(1, 240), reply = "Starting a $mins-minute $label.")
                }
                isCancelOrDelete && "alarm" in lower -> {
                    val q = if (parsedExplicitTime) TimeUtils.formatTime12h(hour, minute) else extractSubject("")
                    base("CANCEL_ALARM", title = q, target = q, confirm = true, reply = "Confirm deleting alarm $q.")
                }
                isCancelOrDelete && "reminder" in lower -> {
                    val q = extractSubject("")
                    base("DELETE_REMINDER", title = q, target = q, confirm = true, reply = "Confirm deleting reminder $q.")
                }
                isCancelOrDelete && ("task" in lower || "todo" in lower || "to-do" in lower) -> {
                    val q = extractSubject("")
                    base("DELETE_TASK", title = q, target = q, confirm = true, reply = "Confirm deleting task $q.")
                }
                isComplete && "reminder" in lower -> {
                    val q = extractSubject("")
                    base("COMPLETE_REMINDER", title = q, target = q, reply = "Completing reminder $q.")
                }
                isComplete && ("task" in lower || "todo" in lower || "to-do" in lower || lower.startsWith("complete ") || lower.startsWith("finish ")) -> {
                    val q = extractSubject("")
                    base("COMPLETE_TASK", title = q, target = q, reply = "Completing task $q.")
                }
                ("show" in lower || "list" in lower || "what" in lower) && "alarm" in lower ->
                    base("SHOW_ALARMS", reply = "Here are your alarms.")
                ("show" in lower || "list" in lower || "what" in lower) && "reminder" in lower ->
                    base("SHOW_REMINDERS", reply = "Here are your upcoming reminders.")
                ("show" in lower || "list" in lower || "what" in lower) && "task" in lower ->
                    base("SHOW_TASKS", reply = "Here are your pending tasks.")
                ("read" in lower) && "note" in lower -> {
                    val q = input.replace(Regex("(read|my|the|note|about|aloud)", RegexOption.IGNORE_CASE), "").trim()
                    base("READ_NOTE", target = q, reply = "Reading your note.")
                }
                ("show" in lower || "list" in lower || "search" in lower || "find" in lower) && "note" in lower -> {
                    val q = input.replace(Regex("(show|list|search|find|my|all|notes|note|for|about)", RegexOption.IGNORE_CASE), "").trim()
                    base("SEARCH_NOTES", target = q, reply = "Searching your notes.")
                }
                ("what" in lower || "show" in lower) && ("schedule" in lower || "plan" in lower || "agenda" in lower || ("today" in lower && "event" in lower)) ->
                    base("SHOW_SCHEDULE", reply = "Here is your schedule.")
                "alarm" in lower || "wake me" in lower || "utha" in lower -> {
                    val label = extractSubject("Alarm")
                    base("CREATE_ALARM", title = label, reply = "Alarm set for ${TimeUtils.formatTime12h(hour, minute)} ($label).")
                }
                "event" in lower || "meeting" in lower || "calendar" in lower -> {
                    val title = extractSubject("Event")
                    base("CREATE_EVENT", title = title, reply = "Scheduled $title at ${TimeUtils.formatTime12h(hour, minute)}.")
                }
                "remind" in lower || "yaad" in lower -> {
                    val title = extractSubject("Reminder")
                    base("CREATE_REMINDER", title = title, reply = "Reminder created: $title at ${TimeUtils.formatTime12h(hour, minute)}.")
                }
                "task" in lower || "to-do" in lower || "todo" in lower -> {
                    val title = extractSubject("New Task")
                    base("CREATE_TASK", title = title, reply = "Added task: $title.")
                }
                "note" in lower -> {
                    val body = input.replace(Regex("(take|write|create|add|save|a|note|about|:)", RegexOption.IGNORE_CASE), "").trim().ifBlank { input }
                    base("CREATE_NOTE", title = body.take(36), desc = body, reply = "Saved note: ${body.take(36)}.")
                }
                isQuestionOrList && "schedule" in lower ->
                    base("SHOW_SCHEDULE", reply = "Here is your schedule.")
                else -> base(
                    "ANSWER",
                    reply = "Try saying: \"Remind me in 15 minutes to drink water\", \"Set alarm for 6:30 AM\", \"Subah 6 baje alarm laga do\", \"Start a 10 minute timer\", \"Add task buy groceries\", \"Show my notes\", \"Start meditation\", or \"Check weather\"."
                )
            }
        }
    }
}
