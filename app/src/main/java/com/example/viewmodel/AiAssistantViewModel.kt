package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiParsedCommand
import com.example.ai.TaskFlowAiEngine
import com.example.data.local.AiMessageEntity
import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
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
        if (text.isNotBlank()) {
            _latestSpokenReply.value = System.currentTimeMillis() to text
        }
    }

    fun sendCommand(
        text: String,
        heyReminderEnabled: Boolean = true,
        onStartTimerRequested: () -> Unit = {},
        onStartMeditationRequested: () -> Unit = {},
        onShowWeatherRequested: () -> Unit = {},
        onShowHabitsRequested: () -> Unit = {}
    ) {
        val raw = text.trim()
        if (raw.isEmpty()) return
        val stripped = if (heyReminderEnabled) {
            raw.replace(Regex("^(hey|hi|ok|okay)\\s+reminder[,\\s]*", RegexOption.IGNORE_CASE), "").trim()
        } else raw
        val trimmed = stripped.ifBlank { raw }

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
                    onShowHabitsRequested = onShowHabitsRequested
                )
            }
        }
    }

    private fun parseOfflineCommand(input: String, todayKey: String): AiParsedCommand {
        val lower = input.lowercase()
        val timeRegex = Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b", RegexOption.IGNORE_CASE)
        val tm = timeRegex.find(lower)
        var hour = 9
        var minute = 0
        if (tm != null) {
            var h = tm.groupValues[1].toIntOrNull() ?: 9
            val m = tm.groupValues[2].toIntOrNull() ?: 0
            val mer = tm.groupValues[3].lowercase()
            if (mer == "pm" && h in 1..11) h += 12
            if (mer == "am" && h == 12) h = 0
            if (h in 0..23 && m in 0..59) {
                hour = h; minute = m
            }
        }
        val dateKey = if ("tomorrow" in lower) {
            TimeUtils.formatDateKey(System.currentTimeMillis() + 24 * 60 * 60_000L)
        } else todayKey

        val recurrence = when {
            "daily" in lower || "every day" in lower -> "DAILY"
            "weekly" in lower || "every week" in lower -> "WEEKLY"
            "monthly" in lower || "every month" in lower -> "MONTHLY"
            else -> "NONE"
        }

        fun base(
            actionType: String,
            title: String = input.take(40),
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
            priority = if ("urgent" in lower || "important" in lower || "high" in lower) "HIGH" else "MEDIUM",
            recurrence = recurrence,
            category = when {
                "study" in lower || "exam" in lower -> "Study"
                "work" in lower || "meeting" in lower -> "Work"
                "shop" in lower || "buy" in lower || "grocery" in lower -> "Shopping"
                "health" in lower || "gym" in lower || "water" in lower || "medicine" in lower -> "Health"
                else -> "Personal"
            },
            targetQuery = target,
            requiresConfirmation = confirm,
            replyText = reply
        )

        return when {
            "meditat" in lower || "breath" in lower || "relax" in lower || "calm" in lower ->
                base("START_MEDITATION", "Meditation", reply = "Opening Meditation Sanctuary for you.")
            "weather" in lower || "forecast" in lower || "temperature" in lower || "rain" in lower ->
                base("SHOW_WEATHER", "Weather", reply = "Opening live Weather forecast.")
            "habit" in lower || "streak" in lower ->
                base("SHOW_HABITS", "Habits", reply = "Opening your Habit Tracker.")
            "pause timer" in lower || "stop timer" in lower ->
                base("PAUSE_TIMER", reply = "Pausing your timer.")
            "reset timer" in lower ->
                base("RESET_TIMER", reply = "Resetting your timer.")
            "timer" in lower -> {
                val mins = Regex("(\\d+)\\s*(min|minute|m\\b)", RegexOption.IGNORE_CASE)
                    .find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 20
                base("START_TIMER", "Timer", duration = mins.coerceIn(1, 240), reply = "Starting a $mins-minute timer.")
            }
            ("show" in lower || "list" in lower || "my" in lower) && "alarm" in lower ->
                base("SHOW_ALARMS", reply = "Here are your alarms.")
            ("show" in lower || "list" in lower || "my" in lower) && "reminder" in lower ->
                base("SHOW_REMINDERS", reply = "Here are your upcoming reminders.")
            ("show" in lower || "list" in lower || "my" in lower) && "task" in lower ->
                base("SHOW_TASKS", reply = "Here are your pending tasks.")
            "schedule" in lower || "today" in lower && ("plan" in lower || "agenda" in lower || "event" in lower) ->
                base("SHOW_SCHEDULE", reply = "Here is your schedule.")
            "read" in lower && "note" in lower ->
                base("READ_NOTE", target = lower.substringAfter("note", "").trim(), reply = "Reading your note.")
            "alarm" in lower || "wake me" in lower -> {
                val label = input.replace(Regex("(set|an|create|alarm|for|at|wake me up|\\d{1,2}(:\\d{2})?\\s*(am|pm)?)", RegexOption.IGNORE_CASE), "").trim().ifBlank { "Alarm" }
                base("CREATE_ALARM", title = label, reply = "Alarm set for ${TimeUtils.formatTime12h(hour, minute)} ($label).")
            }
            "remind" in lower -> {
                val title = input.replace(Regex("(remind me to|remind me|tomorrow|today|daily|weekly|monthly|at\\s+\\d{1,2}(:\\d{2})?\\s*(am|pm)?)", RegexOption.IGNORE_CASE), "").trim().ifBlank { "Reminder" }
                base("CREATE_REMINDER", title = title, reply = "Reminder created: $title at ${TimeUtils.formatTime12h(hour, minute)}.")
            }
            "task" in lower || "to-do" in lower || "todo" in lower -> {
                val title = input.replace(Regex("(create|add|new|a|task|todo|to-do)", RegexOption.IGNORE_CASE), "").trim().ifBlank { "New Task" }
                base("CREATE_TASK", title = title, reply = "Added task: $title.")
            }
            "note" in lower -> {
                val body = input.replace(Regex("(take|write|create|add|a|note|about|:)", RegexOption.IGNORE_CASE), "").trim().ifBlank { input }
                base("CREATE_NOTE", title = body.take(36), desc = body, reply = "Saved note: ${body.take(36)}.")
            }
            else -> base(
                "ANSWER",
                reply = "RR AI (Offline Mode) can help right now! Try: \"Remind me to study at 5 PM\", \"Set alarm for 6 AM\", \"Start a 15-minute timer\", \"Add task buy groceries\", \"Start meditation\", or \"Check weather\"."
            )
        }
    }

    private suspend fun reply(text: String, actionSummary: String = "", speakText: String = text) {
        mainViewModel.repository.saveAiMessage(isUser = false, text = text, actionSummary = actionSummary)
        emitSpoken(speakText)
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
                        category = cmd.category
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
                        minute = cmd.minute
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
                        actionSummary = "Reading note aloud",
                        speakText = "${match.title}. $contentText"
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
                reply(cmd.replyText.ifBlank { "Opening Weather." }, "Launching Weather")
                onShowWeatherRequested()
            }
            "SHOW_HABITS" -> {
                reply(cmd.replyText.ifBlank { "Opening Habit Tracker." }, "Launching Habits")
                onShowHabitsRequested()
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
}
