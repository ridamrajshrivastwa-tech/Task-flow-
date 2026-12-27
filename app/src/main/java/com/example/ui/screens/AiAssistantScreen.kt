package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.util.Locale
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AiMessageEntity
import com.example.ui.components.StyledCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.taskFlowHeroGradient
import com.example.viewmodel.AiUiState
import com.example.viewmodel.PendingConfirmation

private data class SuggestedCommand(
    val label: String,
    val prompt: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun AiAssistantScreen(
    messages: List<AiMessageEntity>,
    uiState: AiUiState,
    pendingConfirmation: PendingConfirmation?,
    onSendCommand: (String) -> Unit,
    onConfirmAction: () -> Unit,
    onCancelAction: () -> Unit,
    onClearHistory: () -> Unit,
    onDismissError: () -> Unit,
    language: String = "English",
    onLanguageChange: (String) -> Unit = {},
    heyReminderEnabled: Boolean = true,
    onToggleHeyReminder: (Boolean) -> Unit = {},
    latestSpokenReply: Pair<Long, String>? = null,
    onSpokenConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var voiceReplyEnabled by remember { mutableStateOf(true) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val speechLocaleTag = if (language.equals("Hindi", ignoreCase = true)) "hi-IN" else "en-IN"
    val ttsLocale = remember(language) {
        if (language.equals("Hindi", ignoreCase = true)) Locale("hi", "IN") else Locale("en", "IN")
    }

    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) { isSpeaking = true }
            override fun onDone(utteranceId: String?) { isSpeaking = false }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { isSpeaking = false }
        })
        ttsEngine = engine
        onDispose {
            runCatching { engine.stop() }
            runCatching { engine.shutdown() }
            ttsEngine = null
        }
    }

    LaunchedEffect(ttsReady, ttsLocale) {
        if (!ttsReady) return@LaunchedEffect
        val engine = ttsEngine ?: return@LaunchedEffect
        val res = engine.setLanguage(ttsLocale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.getDefault())
        }
        engine.setSpeechRate(1.0f)
        engine.setPitch(1.02f)
    }

    fun speakOut(rawText: String, userTriggered: Boolean = false) {
        val engine = ttsEngine
        if (engine == null || !ttsReady) {
            if (userTriggered) {
                Toast.makeText(context, "Voice reply is still loading. Try again in a second.", Toast.LENGTH_SHORT).show()
            }
            return
        }
        val spoken = rawText
            .replace(Regex("[•♪*_#]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (spoken.isBlank()) return
        val uttId = "rr_ai_${System.currentTimeMillis()}"
        engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, uttId)
    }

    fun stopSpeaking() {
        runCatching { ttsEngine?.stop() }
        isSpeaking = false
    }

    LaunchedEffect(latestSpokenReply, ttsReady, voiceReplyEnabled) {
        val pair = latestSpokenReply ?: return@LaunchedEffect
        if (!voiceReplyEnabled) {
            onSpokenConsumed()
        } else if (ttsReady) {
            speakOut(pair.second)
            onSpokenConsumed()
        }
    }

    fun buildSpeechIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocaleTag)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, speechLocaleTag)
        putExtra(RecognizerIntent.EXTRA_PROMPT, if (language.equals("Hindi", true)) "अपना कमांड बोलें..." else "Speak your Task Flow command...")
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
    }

    val voiceDialogLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            voiceStatus = null
            onSendCommand(spoken)
        } else if (result.resultCode == android.app.Activity.RESULT_OK) {
            voiceStatus = "Didn't catch that. Tap the mic to try again."
        } else {
            voiceStatus = null
        }
    }

    fun launchSystemVoiceDialog() {
        try {
            isListening = true
            voiceStatus = "Listening..."
            voiceDialogLauncher.launch(buildSpeechIntent())
        } catch (_: Exception) {
            isListening = false
            voiceStatus = "Voice input app is unavailable on this device. You can type commands below."
        }
    }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            try {
                SpeechRecognizer.createSpeechRecognizer(context)
            } catch (_: Exception) {
                null
            }
        } else null
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { voiceStatus = "Listening ($speechLocaleTag)..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                when (error) {
                    SpeechRecognizer.ERROR_CLIENT,
                    SpeechRecognizer.ERROR_AUDIO,
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                    SpeechRecognizer.ERROR_SERVER,
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        // Fall back cleanly to Android's built-in voice recognition prompt
                        launchSystemVoiceDialog()
                    }
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        voiceStatus = "Network error during voice recognition. Tap mic again or type below."
                    SpeechRecognizer.ERROR_NO_MATCH ->
                        voiceStatus = "Didn't catch that. Speak clearly or tap mic to retry."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        voiceStatus = "No speech detected. Tap the mic to try again."
                    else ->
                        launchSystemVoiceDialog()
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                voiceStatus = null
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    onSendCommand(spoken)
                } else {
                    voiceStatus = "No command recognized. Try again or type below."
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) voiceStatus = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            } catch (_: Exception) {}
        }
    }

    fun beginListening() {
        if (speechRecognizer == null) {
            launchSystemVoiceDialog()
            return
        }
        isListening = true
        voiceStatus = "Starting microphone..."
        try {
            speechRecognizer.startListening(buildSpeechIntent())
        } catch (_: Exception) {
            launchSystemVoiceDialog()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) beginListening() else voiceStatus = "Microphone permission denied. You can still type commands below."
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val active = isListening || uiState is AiUiState.Thinking
    val inf = rememberInfiniteTransition(label = "aiWave")
    val ring1 by inf.animateFloat(
        initialValue = 1f,
        targetValue = if (active) 1.42f else 1.12f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Restart),
        label = "r1"
    )
    val ring1Alpha by inf.animateFloat(
        initialValue = if (active) 0.45f else 0.22f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Restart),
        label = "r1a"
    )
    val orbScale by inf.animateFloat(
        initialValue = 1f,
        targetValue = if (active) 1.09f else 1.02f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "orbS"
    )

    val quickCards = remember {
        listOf(
            SuggestedCommand("Set a Reminder", "Remind me to study tomorrow at 5 PM", Icons.Rounded.NotificationsActive, ElectricBlue),
            SuggestedCommand("Create an Alarm", "Set an alarm for 6 AM", Icons.Rounded.Alarm, IndigoAccent),
            SuggestedCommand("Start a Timer", "Start a 20-minute timer", Icons.Rounded.Timer, CyanAccent),
            SuggestedCommand("Add a Task", "Create a shopping task", Icons.Rounded.TaskAlt, SuccessEmerald),
            SuggestedCommand("Start Meditation", "Start meditation", Icons.Rounded.Spa, VioletAccent),
            SuggestedCommand("Check Weather", "What is the weather?", Icons.Rounded.Cloud, SkyBlue),
            SuggestedCommand("Habit Tracker", "Show my habits", Icons.Rounded.TrackChanges, RoyalBlue),
            SuggestedCommand("Today's Schedule", "What is on my schedule today?", Icons.Rounded.CalendarMonth, IndigoAccent)
        )
    }

    fun triggerMic() {
        stopSpeaking()
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (isListening) {
                speechRecognizer?.stopListening()
                isListening = false
                voiceStatus = null
            } else beginListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
            .padding(bottom = 80.dp)
    ) {
        // AI Studio Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(taskFlowHeroGradient())),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Task Flow AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isListening) MaterialTheme.colorScheme.error else if (uiState is AiUiState.Thinking) ElectricBlue else SuccessEmerald)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = when {
                                    isListening -> "Listening..."
                                    uiState is AiUiState.Thinking -> "Thinking..."
                                    heyReminderEnabled -> "\"Hey Reminder\" • $language"
                                    else -> "Ready • $language"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = {
                            val next = !voiceReplyEnabled
                            voiceReplyEnabled = next
                            if (!next) stopSpeaking()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (voiceReplyEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(end = 6.dp).minimumInteractiveComponentSize().testTag("ai_voice_reply_toggle")
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (voiceReplyEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = if (voiceReplyEnabled) "Mute Task Flow AI voice replies" else "Unmute Task Flow AI voice replies",
                                tint = if (voiceReplyEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            val next = if (language.equals("Hindi", true)) "English" else "Hindi"
                            onLanguageChange(next)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_language_toggle")
                    ) {
                        Text(
                            text = if (language.equals("Hindi", true)) "HI" else "EN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = { stopSpeaking(); onClearHistory() }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear conversation")
                        }
                    }
                }
            }
        }

        if (messages.isEmpty()) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Spacer(Modifier.height(10.dp))
                    // Animated Multi-Ring Voice Orb
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(164.dp)) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .scale(ring1)
                                .alpha(ring1Alpha)
                                .clip(CircleShape)
                                .background(if (isListening) MaterialTheme.colorScheme.error else ElectricBlue)
                        )
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .scale(orbScale)
                                .shadow(14.dp, CircleShape, ambientColor = ElectricBlue.copy(alpha = 0.45f), spotColor = ElectricBlue.copy(alpha = 0.45f))
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        if (isListening) listOf(Color(0xFFF9A8D4), Color(0xFFEC487A))
                                        else taskFlowHeroGradient()
                                    )
                                )
                                .clickable { triggerMic() }
                                .testTag("ai_voice_orb_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (isListening) "Stop listening" else "Speak command",
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = voiceStatus ?: "How can I help today?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (heyReminderEnabled) "Say \"Hey Reminder\" or tap the mic — English & Hindi supported, even offline." else "Speak or type in English or Hindi to manage your day, even offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = { onToggleHeyReminder(!heyReminderEnabled) },
                        shape = CircleShape,
                        color = if (heyReminderEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (heyReminderEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_hey_reminder_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = if (heyReminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (heyReminderEnabled) "\"Hey Reminder\" Phrase: ON" else "\"Hey Reminder\" Phrase: OFF",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (heyReminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Categorized Suggestion Cards (2-column)
                items(quickCards.chunked(2)) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { cmd ->
                            StyledCard(
                                modifier = Modifier.weight(1f),
                                onClick = { onSendCommand(cmd.prompt) }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(cmd.tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(cmd.icon, contentDescription = null, tint = cmd.tint, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(cmd.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(cmd.prompt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Compact horizontal suggestions while chatting
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickCards.forEach { cmd ->
                    SuggestionChip(
                        onClick = { onSendCommand(cmd.prompt) },
                        label = { Text(cmd.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        if (!msg.isUser) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 8.dp, bottom = 2.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(RoyalBlue, SkyBlue))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                        Surface(
                            color = if (msg.isUser) ElectricBlue else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomStart = if (msg.isUser) 20.dp else 5.dp,
                                bottomEnd = if (msg.isUser) 5.dp else 20.dp
                            ),
                            border = if (msg.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 2.dp,
                            modifier = Modifier.widthIn(max = 286.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (!msg.isUser) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Task Flow AI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Surface(
                                            onClick = { speakOut(msg.text, userTriggered = true) },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = "Read reply aloud",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text("Speak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (msg.actionSummary.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        color = SuccessEmerald.copy(alpha = if (msg.isUser) 0.22f else 0.14f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (msg.isUser) Color.White else SuccessEmerald, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(msg.actionSummary, style = MaterialTheme.typography.labelSmall, color = if (msg.isUser) Color.White else SuccessEmerald, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Destructive action confirmation card
        if (pendingConfirmation != null) {
            StyledCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text("Confirm Action", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(pendingConfirmation.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onCancelAction) { Text("Cancel") }
                        Button(
                            onClick = onConfirmAction,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) { Text("Confirm Delete") }
                    }
                }
            }
        }



        if (isSpeaking) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Speaking reply aloud...", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(onClick = ::stopSpeaking, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                }
            }
        }

        if (uiState is AiUiState.Thinking) {
            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Assistant is thinking...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (uiState is AiUiState.Error) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable(onClick = onDismissError)
            ) {
                Text(
                    text = "${uiState.message} (Tap to dismiss)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (voiceStatus != null && messages.isNotEmpty()) {
            Text(
                text = voiceStatus!!,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Floating Voice & Text Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = ::triggerMic,
                    modifier = Modifier.testTag("ai_mic_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isListening) "Stop listening" else "Voice command",
                            tint = if (isListening) Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask or speak a command...") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.weight(1f).testTag("ai_text_input")
                )
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendCommand(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && uiState !is AiUiState.Thinking,
                    modifier = Modifier.testTag("ai_send_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (inputText.isNotBlank()) ElectricBlue else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send command",
                            tint = if (inputText.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
