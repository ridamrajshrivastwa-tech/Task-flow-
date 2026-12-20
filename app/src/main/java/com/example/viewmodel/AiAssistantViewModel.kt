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

    fun sendCommand(text: String, onStartTimerRequested: () -> Unit = {}) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            mainViewModel.repository.saveAiMessage(isUser = true, text = trimmed)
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
                    onStartTimerRequested = onStartTimerRequested
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                _uiState.value = AiUiState.Error("Request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI command failed", e)
                val friendly = e.localizedMessage?.takeIf { it.isNotBlank() && it.length < 140 }
                    ?: "Assistant could not reach the AI service. Please try again."
                _uiState.value = AiUiState.Error(friendly)
            }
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
        onStartTimerRequested: () -> Unit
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
                reply("Done, I moved that reminder to Recently Deleted.", "Reminder deleted")
            }
            pending.matchedTaskId?.let {
                mainViewModel.repository.deleteTask(it)
                reply("Done, I moved that task to Recently Deleted.", "Task deleted")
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
