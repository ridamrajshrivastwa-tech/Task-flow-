package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import com.example.util.TimeUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "TaskFlowAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiParsedCommand(
    val actionType: String,
    val title: String,
    val description: String,
    val dateKey: String,
    val hour: Int,
    val minute: Int,
    val durationMinutes: Int,
    val priority: String,
    val recurrence: String,
    val category: String,
    val targetQuery: String,
    val requiresConfirmation: Boolean,
    val replyText: String
)

class TaskFlowAiEngine {

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "actionType" to Schema.enumeration(
                values = listOf(
                    "CREATE_REMINDER",
                    "COMPLETE_REMINDER",
                    "DELETE_REMINDER",
                    "SHOW_REMINDERS",
                    "CREATE_ALARM",
                    "CANCEL_ALARM",
                    "SHOW_ALARMS",
                    "START_TIMER",
                    "PAUSE_TIMER",
                    "RESET_TIMER",
                    "CREATE_TASK",
                    "COMPLETE_TASK",
                    "DELETE_TASK",
                    "SHOW_TASKS",
                    "CREATE_NOTE",
                    "SEARCH_NOTES",
                    "READ_NOTE",
                    "CREATE_EVENT",
                    "SHOW_SCHEDULE",
                    "START_MEDITATION",
                    "SHOW_WEATHER",
                    "SHOW_HABITS",
                    "ADD_HABIT",
                    "WORLD_CLOCK_TIME",
                    "ANSWER"
                ),
                description = "The exact Task Flow action to execute"
            ),
            "title" to Schema.string(description = "Short title for reminder, task, alarm label, note, or event"),
            "description" to Schema.string(description = "Optional extra details or note content"),
            "dateKey" to Schema.string(description = "Date in yyyy-MM-dd format"),
            "hour" to Schema.integer(description = "Hour 0-23 in local time"),
            "minute" to Schema.integer(description = "Minute 0-59"),
            "durationMinutes" to Schema.integer(description = "Duration in minutes for timers or focus sessions"),
            "priority" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Priority level"
            ),
            "recurrence" to Schema.enumeration(
                values = listOf("NONE", "DAILY", "WEEKLY", "MONTHLY", "YEARLY"),
                description = "Recurrence for reminders"
            ),
            "category" to Schema.string(description = "Category like Study, Work, Personal, Shopping, Health"),
            "targetQuery" to Schema.string(description = "Title keyword to match when completing, searching, reading, cancelling, or deleting an item"),
            "requiresConfirmation" to Schema.boolean(description = "MUST be true for DELETE_REMINDER, DELETE_TASK, or CANCEL_ALARM"),
            "replyText" to Schema.string(description = "Friendly, concise confirmation or answer suitable to be spoken aloud")
        ),
        optionalProperties = listOf("description", "targetQuery")
    )

    private fun systemPromptText(): String {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm (EEEE)", Locale.US)
            .apply { timeZone = TimeUtils.INDIA_TIME_ZONE }
            .format(Date())
        return """
            You are Task Flow AI, a sharp, concise voice & text smart life assistant inside the Task Flow Android app.
            Current India Standard Time (IST, Asia/Kolkata): $now.
            Understand English and Hindi/Hinglish commands naturally (and ignore optional wake phrase "Hey Reminder").
            Convert the user's command into the exact structured action JSON:
            - "Remind me to ..." -> CREATE_REMINDER (fill dateKey, hour 0-23, minute 0-59, recurrence, priority).
            - "Mark/complete reminder ..." -> COMPLETE_REMINDER (fill targetQuery).
            - "Show my upcoming reminders" -> SHOW_REMINDERS.
            - "Set an alarm for ..." -> CREATE_ALARM (fill hour 0-23, minute 0-59, title label).
            - "Cancel/delete/turn off alarm ..." -> CANCEL_ALARM with requiresConfirmation=true and targetQuery (or label/time).
            - "Show my alarms" -> SHOW_ALARMS.
            - "Start a X-minute timer" -> START_TIMER (fill durationMinutes).
            - "Pause/stop timer" -> PAUSE_TIMER.
            - "Reset timer" -> RESET_TIMER.
            - "Create a ... task" / "Add task ..." -> CREATE_TASK (fill title, category, priority, optional dateKey).
            - "Complete/finish/done task ..." -> COMPLETE_TASK (fill targetQuery).
            - "Show pending tasks" -> SHOW_TASKS.
            - "Write/take/create a note ..." -> CREATE_NOTE (fill title, description with full note text).
            - "Search/find notes about ..." -> SEARCH_NOTES (fill targetQuery).
            - "Read my note ..." / "Read aloud ..." -> READ_NOTE (fill targetQuery).
            - "Add event ..." / "Schedule meeting ..." -> CREATE_EVENT (fill title, dateKey, hour, minute).
            - "What is on my schedule today?" / "Show upcoming events" -> SHOW_SCHEDULE.
            - "Start meditation" / "Breathing exercise" / "Relax" -> START_MEDITATION.
            - "Weather" / "Forecast" / "Temperature" -> SHOW_WEATHER (if a specific city is mentioned like "Delhi weather", put city in targetQuery).
            - "Habits" / "Habit tracker" / "Streaks" -> SHOW_HABITS.
            - "Add habit ..." / "Track habit ..." -> ADD_HABIT (fill title with habit name).
            - "What time is it in London/Tokyo/New York/..." -> WORLD_CLOCK_TIME (fill targetQuery with city name).
            - Any delete/remove command -> DELETE_REMINDER, DELETE_TASK, or CANCEL_ALARM with requiresConfirmation=true and targetQuery.
            - If the user asks to create a reminder/alarm without a clear time or missing crucial info, use ANSWER to ask a brief follow-up question.
            - Otherwise -> ANSWER with a helpful short replyText.
            Always set requiresConfirmation=true for any destructive delete or cancel action.
        """.trimIndent()
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPromptText()) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = commandSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun interpretCommand(userPrompt: String, contextSummary: String): AiParsedCommand {
        val fullPrompt = if (contextSummary.isBlank()) {
            userPrompt
        } else {
            "Current user data summary:\n$contextSummary\n\nUser command: $userPrompt"
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI assistant returned an empty response.")
        }

        val obj = JSONObject(jsonText)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .apply { timeZone = TimeUtils.INDIA_TIME_ZONE }
            .format(Date())
        return AiParsedCommand(
            actionType = obj.optString("actionType", "ANSWER"),
            title = obj.optString("title", "New Item"),
            description = obj.optString("description", ""),
            dateKey = obj.optString("dateKey", today).ifBlank { today },
            hour = obj.optInt("hour", 9).coerceIn(0, 23),
            minute = obj.optInt("minute", 0).coerceIn(0, 59),
            durationMinutes = obj.optInt("durationMinutes", 20).coerceIn(1, 240),
            priority = obj.optString("priority", "MEDIUM"),
            recurrence = obj.optString("recurrence", "NONE"),
            category = obj.optString("category", "Personal"),
            targetQuery = obj.optString("targetQuery", ""),
            requiresConfirmation = obj.optBoolean("requiresConfirmation", false),
            replyText = obj.optString("replyText", "Done!")
        )
    }
}
