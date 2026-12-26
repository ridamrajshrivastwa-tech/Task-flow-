package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.MeditationAudioPlayer
import com.example.audio.MeditationCatalog
import com.example.audio.MeditationSoundItem
import com.example.ui.components.AccentBadge
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SuccessEmerald
import com.example.util.TimeUtils
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import android.app.TimePickerDialog

private data class MeditationHistoryEntry(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    val completedAtMs: Long
)

private data class BreathPattern(
    val key: String,
    val title: String,
    val subtitle: String,
    val phases: List<Pair<String, Int>>
)

private data class SoundMixPreset(
    val title: String,
    val subtitle: String,
    val volumes: Map<String, Float>
)

private val BREATH_PATTERNS = listOf(
    BreathPattern("478", "4-7-8 Relax", "Ideal before sleep", listOf("Inhale" to 4, "Hold" to 7, "Exhale" to 8)),
    BreathPattern("box", "Box Breathing", "Focus & clarity", listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 4, "Hold" to 4)),
    BreathPattern("calm", "Calm Flow", "Everyday stress relief", listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 6))
)

private val MIX_PRESETS = listOf(
    SoundMixPreset(
        title = "Deep Stillness",
        subtitle = "Drone + Rain",
        volumes = mapOf("rr_drone_bell" to 0.75f, "sfx_soft_rain" to 0.35f)
    ),
    SoundMixPreset(
        title = "Coastal Piano",
        subtitle = "Piano + Ocean",
        volumes = mapOf("pure_piano" to 0.75f, "sfx_ocean_waves" to 0.45f)
    ),
    SoundMixPreset(
        title = "Zen Horizon",
        subtitle = "Ambient + Wind",
        volumes = mapOf("ambient_pad" to 0.7f, "sfx_gentle_wind" to 0.4f)
    ),
    SoundMixPreset(
        title = "Morning Uplift",
        subtitle = "Uplift + Rain",
        volumes = mapOf("uplifting_pad" to 0.72f, "sfx_soft_rain" to 0.25f)
    )
)

private fun meditationIcon(key: String): ImageVector = when (key) {
    "rr_drone_bell" -> Icons.Rounded.Spa
    "ambient_pad" -> Icons.Rounded.GraphicEq
    "pure_piano" -> Icons.Rounded.Piano
    "uplifting_pad" -> Icons.Rounded.MusicNote
    "sfx_soft_rain" -> Icons.Rounded.Water
    "sfx_ocean_waves" -> Icons.Rounded.Waves
    "sfx_gentle_wind" -> Icons.Rounded.Air
    else -> Icons.Rounded.MusicNote
}

private fun parseHistory(json: String): List<MeditationHistoryEntry> = try {
    val arr = JSONArray(json)
    buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            add(
                MeditationHistoryEntry(
                    id = obj.optString("id"),
                    title = obj.optString("title", "Meditation"),
                    durationMinutes = obj.optInt("durationMinutes", 5),
                    completedAtMs = obj.optLong("completedAtMs", System.currentTimeMillis())
                )
            )
        }
    }.sortedByDescending { it.completedAtMs }
} catch (_: Exception) {
    emptyList()
}

private fun serializeHistory(list: List<MeditationHistoryEntry>): String {
    val arr = JSONArray()
    list.take(40).forEach { entry ->
        val obj = JSONObject()
        obj.put("id", entry.id)
        obj.put("title", entry.title)
        obj.put("durationMinutes", entry.durationMinutes)
        obj.put("completedAtMs", entry.completedAtMs)
        arr.put(obj)
    }
    return arr.toString()
}

@Composable
fun MeditationScreen(
    favoritesCsv: String = "",
    onToggleFavorite: (String) -> Unit = {},
    historyJson: String = "[]",
    onSaveHistoryJson: (String) -> Unit = {},
    onScheduleDailyReminder: (Int, Int) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val player = remember(context) { MeditationAudioPlayer(context) }
    val isPlaying by player.isPlaying.collectAsStateWithLifecycle()
    val volumes by player.volumes.collectAsStateWithLifecycle()

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    val historyEntries = remember(historyJson) { parseHistory(historyJson) }
    val favoriteSet = remember(favoritesCsv) {
        favoritesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    var activeTab by remember { mutableStateOf("SOUNDS") } // SOUNDS, BREATHE, GUIDED, HISTORY
    var soundCategory by remember { mutableStateOf("ALL") } // ALL, TRACKS, SFX, FAVS
    var immersiveMode by remember { mutableStateOf(false) }
    var selectedMinutes by remember { mutableIntStateOf(10) } // 0 = continuous
    var remainingSeconds by remember { mutableIntStateOf(10 * 60) }
    var bellIntervalMinutes by remember { mutableIntStateOf(2) } // 0 = off
    var selectedBreath by remember { mutableStateOf(BREATH_PATTERNS.first()) }
    var breathPhaseIdx by remember { mutableIntStateOf(0) }
    var breathCountdown by remember { mutableIntStateOf(BREATH_PATTERNS.first().phases.first().second) }
    var guidedStepIdx by remember { mutableIntStateOf(0) }
    var customAudioUri by remember { mutableStateOf<Uri?>(null) }
    var customAudioVolume by remember { mutableFloatStateOf(0.65f) }

    val audioFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            customAudioUri = uri
            player.setCustomAudioFile(uri, customAudioVolume)
            Toast.makeText(context, "Custom meditation audio added to mixer!", Toast.LENGTH_SHORT).show()
        }
    }

    val guidedSteps = remember {
        listOf(
            "Find a comfortable seat" to "Rest your shoulders down and soften your jaw. Close your eyes gently if comfortable.",
            "Listen to the ambience" to "Let the calm tones and soft nature effects wash over you without judging or analyzing.",
            "Notice your natural breath" to "Feel the cool air entering your nostrils and the warm air leaving without forcing it.",
            "Release tension" to "Relax your forehead, neck, hands, and feet. Let each exhale carry away hurry.",
            "Carry calm forward" to "Take one deep breath in, ring the singing bowl softly, and continue your day with clarity."
        )
    }

    fun recordSession(label: String, mins: Int) {
        val entry = MeditationHistoryEntry(
            id = "m_${System.currentTimeMillis()}",
            title = label,
            durationMinutes = mins.coerceAtLeast(1),
            completedAtMs = System.currentTimeMillis()
        )
        onSaveHistoryJson(serializeHistory(listOf(entry) + historyEntries))
    }

    val activeTrackCount = remember(volumes, customAudioUri) {
        volumes.count { it.value > 0.01f } + if (customAudioUri != null) 1 else 0
    }

    LaunchedEffect(isPlaying, selectedMinutes, selectedBreath, bellIntervalMinutes) {
        if (!isPlaying) return@LaunchedEffect
        var phaseElapsed = 0
        var totalElapsed = 0
        breathPhaseIdx = 0
        breathCountdown = selectedBreath.phases.first().second
        while (isPlaying) {
            delay(1000L)
            totalElapsed++
            phaseElapsed++

            // Breathing guidance
            val currentPhase = selectedBreath.phases[breathPhaseIdx % selectedBreath.phases.size]
            val remPhase = currentPhase.second - phaseElapsed
            if (remPhase <= 0) {
                breathPhaseIdx = (breathPhaseIdx + 1) % selectedBreath.phases.size
                phaseElapsed = 0
                breathCountdown = selectedBreath.phases[breathPhaseIdx].second
            } else {
                breathCountdown = remPhase
            }

            // Guided step progression
            guidedStepIdx = (totalElapsed / 35) % guidedSteps.size

            // Interval singing bowl bell
            if (bellIntervalMinutes > 0 && totalElapsed % (bellIntervalMinutes * 60) == 0 && remainingSeconds > 10) {
                player.playSingingBowlChime(0.65f)
            }

            // Sleep timer countdown + gentle 12-second fade-out
            if (selectedMinutes > 0) {
                if (remainingSeconds > 0) {
                    remainingSeconds--
                    if (remainingSeconds <= 12) {
                        player.setMasterFadeMultiplier((remainingSeconds / 12f).coerceIn(0f, 1f))
                    } else {
                        player.setMasterFadeMultiplier(1f)
                    }
                } else {
                    player.playSingingBowlChime(0.8f)
                    player.stop()
                    val sessionTitle = when (activeTab) {
                        "GUIDED" -> "Guided Audio Meditation"
                        "BREATHE" -> selectedBreath.title
                        else -> "Sound Mix Meditation"
                    }
                    recordSession(sessionTitle, selectedMinutes)
                    remainingSeconds = selectedMinutes * 60
                    Toast.makeText(context, "Meditation session complete & saved!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun toggleSession() {
        if (isPlaying) {
            player.pause()
        } else {
            if (selectedMinutes > 0 && remainingSeconds <= 0) {
                remainingSeconds = selectedMinutes * 60
            }
            player.play()
        }
    }

    fun stopSession() {
        if (isPlaying && selectedMinutes > 0) {
            val doneMin = ((selectedMinutes * 60) - remainingSeconds) / 60
            if (doneMin >= 1) {
                recordSession("Meditation Session", doneMin)
            }
        }
        player.stop()
        remainingSeconds = selectedMinutes * 60
        breathPhaseIdx = 0
        breathCountdown = selectedBreath.phases.first().second
    }

    val infinite = rememberInfiniteTransition(label = "rrBreathAnim")
    val breathScale by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = if (isPlaying) 1.18f else 0.94f,
        animationSpec = infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathScale"
    )
    val phaseLabel = selectedBreath.phases[breathPhaseIdx % selectedBreath.phases.size].first

    if (immersiveMode) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_meditation_hero),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(BrandBlue.copy(alpha = 0.65f), BrandPurple.copy(alpha = 0.88f))))
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.padding(28.dp)
            ) {
                Text("MEDITATION SANCTUARY", style = MaterialTheme.typography.labelLarge, letterSpacing = 2.sp, color = Color.White.copy(alpha = 0.85f))
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
                    Box(
                        modifier = Modifier
                            .size(180.dp)
                            .scale(breathScale)
                            .alpha(0.28f)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isPlaying) phaseLabel else "Stillness",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (selectedMinutes > 0) {
                            Text(
                                text = TimeUtils.formatDurationHms(remainingSeconds.toLong()),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 36.sp,
                                color = Color.White
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = { toggleSession() }, shape = RoundedCornerShape(18.dp), modifier = Modifier.height(54.dp)) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isPlaying) "Pause" else "Play", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { immersiveMode = false },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit immersive mode", tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Exit", color = Color.White)
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Meditation",
            subtitle = "4 tracks, real sound effects & breathing",
            onBack = onBack,
            actions = {
                IconButton(onClick = {
                    TimePickerDialog(context, { _, h, m ->
                        onScheduleDailyReminder(h, m)
                        Toast.makeText(context, "Daily meditation reminder set for ${TimeUtils.formatTime12h(h, m)}", Toast.LENGTH_SHORT).show()
                    }, 7, 30, false).show()
                }) {
                    Icon(Icons.Rounded.AlarmAdd, contentDescription = "Schedule daily meditation reminder", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { immersiveMode = true }) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = "Immersive full-screen player", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Player Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                        .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = BrandPurple.copy(alpha = 0.28f), spotColor = BrandBlue.copy(alpha = 0.24f))
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_meditation_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        BrandBlue.copy(alpha = 0.55f),
                                        BrandPurple.copy(alpha = 0.78f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Spa, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (isPlaying) "Playing • $activeTrackCount layers" else "Ready • Sound Mixer",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (selectedMinutes > 0) {
                                Text(
                                    text = TimeUtils.formatDurationHms(remainingSeconds.toLong()),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color.White
                                )
                            } else {
                                Text("∞ Loop", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPlaying && activeTab == "BREATHE") phaseLabel else if (isPlaying) "Sound Sanctuary" else "Calm & Restore",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isPlaying) "Sleep fade active • ${if (bellIntervalMinutes > 0) "Bell ${bellIntervalMinutes}m" else "No bell"}" else "Tap Play to blend tracks & effects",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = { toggleSession() },
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier.size(52.dp).testTag("meditation_play_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause meditation" else "Play meditation",
                                            tint = BrandPurple,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                if (isPlaying) {
                                    Surface(
                                        onClick = { stopSession() },
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.24f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                        modifier = Modifier.size(52.dp).testTag("meditation_stop_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Stop, contentDescription = "Stop meditation", tint = Color.White, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sleep Timer Presets
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sleep:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(5 to "5m", 10 to "10m", 15 to "15m", 20 to "20m", 30 to "30m", 0 to "∞").forEach { (mins, label) ->
                        FilterChip(
                            selected = selectedMinutes == mins,
                            onClick = {
                                selectedMinutes = mins
                                remainingSeconds = mins * 60
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Mode Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "SOUNDS" to "Sounds & SFX",
                        "BREATHE" to "Breathing",
                        "GUIDED" to "Guided",
                        "HISTORY" to "History (${historyEntries.size})"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = activeTab == key,
                            onClick = { activeTab = key },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }

            when (activeTab) {
                "SOUNDS" -> {
                    // Category Filter Chips
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("ALL" to "All", "TRACKS" to "Music Tracks", "SFX" to "Nature & SFX", "FAVS" to "Favorites").forEach { (key, lbl) ->
                                FilterChip(
                                    selected = soundCategory == key,
                                    onClick = { soundCategory = key },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }

                    // Quick Blend Presets
                    if (soundCategory == "ALL") {
                        item {
                            Text("Quick Mixes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MIX_PRESETS.forEach { preset ->
                                    Surface(
                                        onClick = {
                                            player.applyPreset(preset.volumes)
                                            if (!isPlaying) player.play()
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                            Text(preset.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4 Meditation Tracks
                    val visibleTracks = when (soundCategory) {
                        "SFX" -> emptyList()
                        "FAVS" -> MeditationCatalog.TRACKS.filter { it.key in favoriteSet }
                        else -> MeditationCatalog.TRACKS
                    }
                    if (visibleTracks.isNotEmpty()) {
                        item {
                            Text("Meditation Tracks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(visibleTracks.size) { idx ->
                            val item = visibleTracks[idx]
                            SoundMixerCard(
                                item = item,
                                volume = volumes[item.key] ?: 0f,
                                isFavorite = item.key in favoriteSet,
                                onVolumeChange = { player.setVolume(item.key, it) },
                                onQuickToggle = {
                                    val next = if ((volumes[item.key] ?: 0f) > 0.05f) 0f else 0.75f
                                    player.setVolume(item.key, next)
                                    if (next > 0f && !isPlaying) player.play()
                                },
                                onToggleFavorite = { onToggleFavorite(item.key) }
                            )
                        }
                    }

                    // Real Sound Effects & Singing Bowl
                    val visibleSfx = when (soundCategory) {
                        "TRACKS" -> emptyList()
                        "FAVS" -> MeditationCatalog.AMBIENT_EFFECTS.filter { it.key in favoriteSet }
                        else -> MeditationCatalog.AMBIENT_EFFECTS
                    }
                    if (visibleSfx.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Real Sound Effects", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                OutlinedButton(
                                    onClick = { player.playSingingBowlChime(0.9f) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("meditation_chime_button")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ring Bowl", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        items(visibleSfx.size) { idx ->
                            val item = visibleSfx[idx]
                            SoundMixerCard(
                                item = item,
                                volume = volumes[item.key] ?: 0f,
                                isFavorite = item.key in favoriteSet,
                                onVolumeChange = { player.setVolume(item.key, it) },
                                onQuickToggle = {
                                    val next = if ((volumes[item.key] ?: 0f) > 0.05f) 0f else 0.55f
                                    player.setVolume(item.key, next)
                                    if (next > 0f && !isPlaying) player.play()
                                },
                                onToggleFavorite = { onToggleFavorite(item.key) }
                            )
                        }
                    }

                    // Interval Bell & Custom Phone Audio
                    item {
                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Mindfulness Bell Interval", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(0 to "Off", 1 to "1m", 2 to "2m", 5 to "5m", 10 to "10m").forEach { (mins, label) ->
                                        FilterChip(
                                            selected = bellIntervalMinutes == mins,
                                            onClick = { bellIntervalMinutes = mins },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (customAudioUri == null) "Add Phone Audio" else "Change Audio")
                                    }
                                    if (customAudioUri != null) {
                                        IconButton(onClick = {
                                            customAudioUri = null
                                            player.setCustomAudioFile(null)
                                        }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove custom audio")
                                        }
                                    }
                                }
                                if (customAudioUri != null) {
                                    Slider(
                                        value = customAudioVolume,
                                        onValueChange = {
                                            customAudioVolume = it
                                            player.setCustomFileVolume(it)
                                        },
                                        valueRange = 0f..1f
                                    )
                                }
                            }
                        }
                    }
                }

                "BREATHE" -> {
                    item {
                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(164.dp)
                                            .scale(breathScale)
                                            .alpha(0.24f)
                                            .clip(CircleShape)
                                            .background(Brush.radialGradient(listOf(BrandCyan, BrandPurple)))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(128.dp)
                                            .scale(if (isPlaying) (0.94f + (breathScale - 0.88f) * 0.45f) else 1f)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(BrandBlue, BrandPurple))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = if (isPlaying) phaseLabel else "Ready",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            if (isPlaying) {
                                                Text(
                                                    text = "${breathCountdown}s",
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 26.sp,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    BREATH_PATTERNS.forEach { pattern ->
                                        val selected = selectedBreath.key == pattern.key
                                        StyledCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                                            borderColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                                            onClick = {
                                                selectedBreath = pattern
                                                breathPhaseIdx = 0
                                                breathCountdown = pattern.phases.first().second
                                                if (!isPlaying) player.play()
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(pattern.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    Text(pattern.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                AccentBadge(pattern.phases.joinToString("-") { "${it.second}s" }, MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "GUIDED" -> {
                    item {
                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AccentBadge("Step ${guidedStepIdx + 1} of ${guidedSteps.size}", BrandPurple, icon = Icons.Rounded.SelfImprovement)
                                Text(guidedSteps[guidedStepIdx].first, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(guidedSteps[guidedStepIdx].second, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            guidedStepIdx = (guidedStepIdx - 1 + guidedSteps.size) % guidedSteps.size
                                            player.playSingingBowlChime(0.6f)
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("Previous") }
                                    Button(
                                        onClick = {
                                            guidedStepIdx = (guidedStepIdx + 1) % guidedSteps.size
                                            player.playSingingBowlChime(0.6f)
                                            if (!isPlaying) player.play()
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("Next Step") }
                                }
                            }
                        }
                    }
                }

                "HISTORY" -> {
                    if (historyEntries.isEmpty()) {
                        item {
                            StyledCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("No sessions logged yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Complete a timed meditation session to track your calm streak.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else {
                        item {
                            val totalMin = historyEntries.sumOf { it.durationMinutes }
                            val last7 = remember { TimeUtils.lastNDaysKeys(7) }
                            val dailyMins = remember(historyEntries, last7) {
                                last7.map { dKey ->
                                    historyEntries.filter { TimeUtils.formatDateKey(it.completedAtMs) == dKey }.sumOf { it.durationMinutes }
                                }
                            }
                            val maxDay = (dailyMins.maxOrNull() ?: 1).coerceAtLeast(10)
                            StyledCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Total Mindful Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                            Text("$totalMin minutes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        AccentBadge("${historyEntries.size} sessions", BrandPurple)
                                    }
                                    Text("Last 7 Days", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(modifier = Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                                        last7.forEachIndexed { i, dKey ->
                                            val mins = dailyMins[i]
                                            val frac = (mins.toFloat() / maxDay.toFloat()).coerceIn(0.08f, 1f)
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.weight(1f)) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(18.dp)
                                                        .height((48f * frac).dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (mins > 0) BrandPurple else MaterialTheme.colorScheme.outlineVariant)
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(TimeUtils.formatDayLetter(dKey), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(historyEntries.size) { idx ->
                            val item = historyEntries[idx]
                            StyledCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(TimeUtils.formatShortDateTime(item.completedAtMs), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    AccentBadge("${item.durationMinutes} min", SuccessEmerald)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundMixerCard(
    item: MeditationSoundItem,
    volume: Float,
    isFavorite: Boolean,
    onVolumeChange: (Float) -> Unit,
    onQuickToggle: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val active = volume > 0.01f
    val pct = (volume * 100).toInt()
    val tint = if (item.isEffect) BrandCyan else BrandPurple

    StyledCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f) else MaterialTheme.colorScheme.surface,
        borderColor = if (active) tint.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onQuickToggle,
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) tint else tint.copy(alpha = 0.14f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = meditationIcon(item.key),
                            contentDescription = "Toggle ${item.title}",
                            tint = if (active) Color.White else tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AccentBadge("$pct%", if (active) tint else MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Favorite ${item.title}",
                        tint = if (isFavorite) RoseAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Slider(
                value = volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f
            )
        }
    }
}
