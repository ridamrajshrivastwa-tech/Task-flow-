package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FlutterDash
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.MeditationAudioPlayer
import com.example.audio.MeditationSound
import com.example.notifications.CustomRingtoneHelper
import com.example.ui.components.AccentBadge
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SuccessEmerald
import com.example.util.TimeUtils
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private data class SavedMix(
    val id: String,
    val name: String,
    val volumes: Map<String, Float>
)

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

private val BREATH_PATTERNS = listOf(
    BreathPattern("478", "4-7-8 Relax", "Ideal before sleep", listOf("Inhale" to 4, "Hold" to 7, "Exhale" to 8)),
    BreathPattern("box", "Box Breathing", "Focus & clarity", listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 4, "Hold" to 4)),
    BreathPattern("calm", "Calm Flow", "Everyday stress relief", listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 6))
)

private fun parseMixes(json: String): List<SavedMix> = try {
    val arr = JSONArray(json)
    buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val volObj = obj.optJSONObject("volumes") ?: JSONObject()
            val map = mutableMapOf<String, Float>()
            volObj.keys().forEach { k -> map[k] = volObj.optDouble(k, 0.0).toFloat() }
            add(SavedMix(obj.optString("id"), obj.optString("name", "My Mix"), map))
        }
    }
} catch (_: Exception) {
    emptyList()
}

private fun serializeMixes(list: List<SavedMix>): String {
    val arr = JSONArray()
    list.forEach { mix ->
        val obj = JSONObject()
        obj.put("id", mix.id)
        obj.put("name", mix.name)
        val vol = JSONObject()
        mix.volumes.forEach { (k, v) -> if (v > 0.01f) vol.put(k, v.toDouble()) }
        obj.put("volumes", vol)
        arr.put(obj)
    }
    return arr.toString()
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
    favoritesCsv: String = "rain,ocean,instrumental",
    savedMixesJson: String = "[]",
    historyJson: String = "[]",
    onToggleFavorite: (String) -> Unit = {},
    onSaveMixesJson: (String) -> Unit = {},
    onSaveHistoryJson: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val player = remember { MeditationAudioPlayer() }

    val favoriteSet = remember(favoritesCsv) {
        favoritesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val savedMixes = remember(savedMixesJson) { parseMixes(savedMixesJson) }
    val historyEntries = remember(historyJson) { parseHistory(historyJson) }

    var activeTab by remember { mutableStateOf("MIXER") } // MIXER, SOUNDS, BREATHE, GUIDED, HISTORY
    var isPlaying by remember { mutableStateOf(false) }
    var masterVolume by remember { mutableFloatStateOf(0.8f) }
    var selectedMinutes by remember { mutableIntStateOf(10) } // 0 = continuous
    var remainingSeconds by remember { mutableIntStateOf(10 * 60) }
    var customSoundKey by remember { mutableStateOf<String?>(null) }
    var showSaveMixDialog by remember { mutableStateOf(false) }
    var newMixName by remember { mutableStateOf("") }
    var selectedBreath by remember { mutableStateOf(BREATH_PATTERNS.first()) }
    var breathPhaseIdx by remember { mutableIntStateOf(0) }
    var breathCountdown by remember { mutableIntStateOf(BREATH_PATTERNS.first().phases.first().second) }
    var guidedStepIdx by remember { mutableIntStateOf(0) }

    val mixerLevels = remember {
        mutableStateMapOf(
            MeditationSound.RAIN.key to 0.5f,
            MeditationSound.OCEAN.key to 0f,
            MeditationSound.FOREST.key to 0f,
            MeditationSound.BIRDS.key to 0.3f,
            MeditationSound.WATERFALL.key to 0f,
            MeditationSound.WIND.key to 0f,
            MeditationSound.INSTRUMENTAL.key to 0.25f,
            MeditationSound.GUIDED.key to 0f,
            MeditationSound.CUSTOM.key to 0f
        )
    }

    val soundCatalog = remember {
        listOf(
            Triple(MeditationSound.RAIN, Icons.Rounded.WaterDrop, BrandBlue),
            Triple(MeditationSound.OCEAN, Icons.Rounded.Waves, BrandCyan),
            Triple(MeditationSound.FOREST, Icons.Rounded.Forest, SuccessEmerald),
            Triple(MeditationSound.BIRDS, Icons.Rounded.FlutterDash, Color(0xFF0EA5E9)),
            Triple(MeditationSound.WATERFALL, Icons.Rounded.Water, Color(0xFF2563EB)),
            Triple(MeditationSound.WIND, Icons.Rounded.Air, BrandIndigo),
            Triple(MeditationSound.INSTRUMENTAL, Icons.Rounded.MusicNote, BrandPurple),
            Triple(MeditationSound.GUIDED, Icons.Rounded.SelfImprovement, Color(0xFFEC4899))
        )
    }

    val guidedSteps = remember {
        listOf(
            "Find a comfortable seat" to "Rest your shoulders down and soften your jaw. Close your eyes gently if comfortable.",
            "Notice your natural breath" to "Feel the cool air entering your nostrils and the warm air leaving without forcing it.",
            "Release tension" to "Relax your forehead, neck, hands, and feet. Let each exhale carry away hurry.",
            "Anchor in calm awareness" to "Listen softly to the ambient soundscape. Whenever thoughts drift, kindly return to your breath.",
            "Carry calm forward" to "Take one deep breath in, open your eyes slowly, and continue your day with clarity."
        )
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val savedKey = CustomRingtoneHelper.importAndPersistCustomAudio(
                context = context,
                uri = uri,
                subDir = "meditation_audio"
            )
            customSoundKey = savedKey
            mixerLevels[MeditationSound.CUSTOM.key] = 0.65f
            player.setTrackVolume(MeditationSound.CUSTOM.key, 0.65f)
            if (isPlaying) {
                player.ensureCustomStarted(context, savedKey) {
                    Toast.makeText(context, "Could not play that audio file.", Toast.LENGTH_SHORT).show()
                }
            }
            Toast.makeText(context, "Loaded: ${CustomRingtoneHelper.labelFor(context, savedKey)}", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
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

    LaunchedEffect(isPlaying, selectedMinutes, selectedBreath) {
        if (!isPlaying) return@LaunchedEffect
        var phaseElapsed = 0
        var totalElapsed = 0
        breathPhaseIdx = 0
        breathCountdown = selectedBreath.phases.first().second
        while (isPlaying) {
            delay(1000L)
            totalElapsed++
            phaseElapsed++
            val currentPhase = selectedBreath.phases[breathPhaseIdx % selectedBreath.phases.size]
            val remPhase = currentPhase.second - phaseElapsed
            if (remPhase <= 0) {
                breathPhaseIdx = (breathPhaseIdx + 1) % selectedBreath.phases.size
                phaseElapsed = 0
                breathCountdown = selectedBreath.phases[breathPhaseIdx].second
            } else {
                breathCountdown = remPhase
            }
            guidedStepIdx = (totalElapsed / 35) % guidedSteps.size
            if (selectedMinutes > 0) {
                if (remainingSeconds > 0) {
                    remainingSeconds--
                } else {
                    player.stop()
                    isPlaying = false
                    val sessionTitle = when (activeTab) {
                        "BREATHE" -> selectedBreath.title
                        "GUIDED" -> "Guided Meditation"
                        else -> "Custom Sound Mix"
                    }
                    recordSession(sessionTitle, selectedMinutes)
                    remainingSeconds = selectedMinutes * 60
                    Toast.makeText(context, "Meditation session saved to history!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun startCurrentMix() {
        val anyActive = mixerLevels.values.any { it > 0.01f }
        if (!anyActive) {
            mixerLevels[MeditationSound.RAIN.key] = 0.5f
        }
        if (selectedMinutes > 0 && remainingSeconds <= 0) {
            remainingSeconds = selectedMinutes * 60
        }
        player.startMixer(
            context = context,
            volumes = mixerLevels.toMap(),
            customSoundKey = customSoundKey,
            master = masterVolume,
            onCustomError = {
                Toast.makeText(context, "Custom audio could not play.", Toast.LENGTH_SHORT).show()
            }
        )
        isPlaying = true
    }

    fun togglePlay() {
        if (isPlaying) {
            player.stop()
            isPlaying = false
        } else {
            startCurrentMix()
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
        isPlaying = false
        remainingSeconds = selectedMinutes * 60
        breathPhaseIdx = 0
    }

    val infinite = rememberInfiniteTransition(label = "rrBreathAnim")
    val breathScale by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = if (isPlaying) 1.18f else 0.94f,
        animationSpec = infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathScale"
    )
    val haloAlpha by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = if (isPlaying) 0.58f else 0.28f,
        animationSpec = infiniteRepeatable(tween(3800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloAlpha"
    )
    val currentBreathLabel = selectedBreath.phases[breathPhaseIdx % selectedBreath.phases.size].first
    val customLabel = customSoundKey?.let { CustomRingtoneHelper.labelFor(context, it) }
    val activeTracksCount = mixerLevels.entries.count { it.value > 0.01f }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Meditation",
            subtitle = "Sound mixer, breathing & sleep timer",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Sanctuary Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = BrandBlue.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_meditation_hero),
                        contentDescription = "Meditation sanctuary background",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        BrandBlue.copy(alpha = 0.72f),
                                        BrandIndigo.copy(alpha = 0.78f),
                                        BrandPurple.copy(alpha = 0.84f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(156.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(144.dp)
                                    .scale(breathScale)
                                    .alpha(haloAlpha)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.42f))
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.20f),
                                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.6f)),
                                modifier = Modifier.size(120.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Spa, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = if (selectedMinutes == 0) "∞"
                                        else "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60),
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (isPlaying) "$currentBreathLabel ${breathCountdown}s" else "$activeTracksCount active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = ::stopSession,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(50.dp).testTag("meditation_stop_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop session", tint = Color.White)
                                }
                            }
                            Surface(
                                onClick = ::togglePlay,
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(66.dp).testTag("meditation_play_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = BrandPurple,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { showSaveMixDialog = true },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(50.dp).testTag("meditation_save_mix_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save mix", tint = Color.White)
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Master volume", tint = Color.White, modifier = Modifier.size(18.dp))
                            Slider(
                                value = masterVolume,
                                onValueChange = {
                                    masterVolume = it
                                    player.setVolume(it)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Text("${(masterVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.width(34.dp))
                        }
                    }
                }
            }

            // Sleep Timer Strip
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sleep:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(5, 10, 15, 20, 30, 60, 0).forEach { mins ->
                        FilterChip(
                            selected = selectedMinutes == mins,
                            onClick = {
                                selectedMinutes = mins
                                remainingSeconds = mins * 60
                            },
                            label = { Text(if (mins == 0) "∞" else "${mins}m") }
                        )
                    }
                }
            }

            // Mode Tabs
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "MIXER" to ("Mixer" to Icons.Rounded.Tune),
                        "SOUNDS" to ("Sounds" to Icons.Rounded.MusicNote),
                        "BREATHE" to ("Breathe" to Icons.Rounded.Air),
                        "GUIDED" to ("Guided" to Icons.Rounded.SelfImprovement),
                        "HISTORY" to ("History" to Icons.Rounded.History)
                    ).forEach { (key, meta) ->
                        FilterChip(
                            selected = activeTab == key,
                            onClick = { activeTab = key },
                            leadingIcon = { Icon(meta.second, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(meta.first) },
                            modifier = Modifier.testTag("meditation_tab_${key.lowercase()}")
                        )
                    }
                }
            }

            when (activeTab) {
                "MIXER" -> {
                    if (savedMixes.isNotEmpty()) {
                        item {
                            Text("Saved Favourite Mixes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                savedMixes.forEach { mix ->
                                    Surface(
                                        onClick = {
                                            mixerLevels.keys.forEach { mixerLevels[it] = 0f }
                                            mix.volumes.forEach { (k, v) -> mixerLevels[k] = v }
                                            if (isPlaying) startCurrentMix()
                                            Toast.makeText(context, "Loaded \"${mix.name}\"", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(mix.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                            Spacer(Modifier.width(6.dp))
                                            IconButton(
                                                onClick = { onSaveMixesJson(serializeMixes(savedMixes.filterNot { it.id == mix.id })) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete mix", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Custom Sound Mixer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Blend sounds together in real time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = { showSaveMixDialog = true }) {
                                        Text("Save Mix")
                                    }
                                }
                                soundCatalog.forEach { (sound, icon, tint) ->
                                    val vol = mixerLevels[sound.key] ?: 0f
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(tint.copy(alpha = if (vol > 0.01f) 0.22f else 0.10f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = sound.title, tint = tint, modifier = Modifier.size(18.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(sound.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                                Text("${(vol * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                            }
                                            Slider(
                                                value = vol,
                                                onValueChange = {
                                                    mixerLevels[sound.key] = it
                                                    player.setTrackVolume(sound.key, it)
                                                },
                                                modifier = Modifier.height(28.dp)
                                            )
                                        }
                                    }
                                }
                                // Custom Audio File row
                                val cVol = mixerLevels[MeditationSound.CUSTOM.key] ?: 0f
                                OutlinedButton(
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("meditation_pick_file_button")
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(customLabel ?: "Add Audio File from Phone", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (customSoundKey != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("My File", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(64.dp))
                                        Slider(
                                            value = cVol,
                                            onValueChange = {
                                                mixerLevels[MeditationSound.CUSTOM.key] = it
                                                player.setTrackVolume(MeditationSound.CUSTOM.key, it)
                                                if (isPlaying && it > 0.01f) {
                                                    player.ensureCustomStarted(context, customSoundKey!!)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("${(cVol * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                "SOUNDS" -> {
                    val sorted = soundCatalog.sortedByDescending { it.first.key in favoriteSet }
                    items(sorted.chunked(2).size) { idx ->
                        val pair = sorted.chunked(2)[idx]
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { (sound, icon, tint) ->
                                val isFav = sound.key in favoriteSet
                                val isSelected = (mixerLevels[sound.key] ?: 0f) > 0.01f
                                val borderColor by animateColorAsState(
                                    if (isSelected) tint else MaterialTheme.colorScheme.outlineVariant,
                                    label = "sndBorder"
                                )
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (isSelected) tint.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable {
                                            mixerLevels.keys.forEach { mixerLevels[it] = 0f }
                                            mixerLevels[sound.key] = 0.85f
                                            startCurrentMix()
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(icon, contentDescription = sound.title, tint = tint, modifier = Modifier.size(22.dp))
                                            }
                                            IconButton(onClick = { onToggleFavorite(sound.key) }) {
                                                Icon(
                                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                    contentDescription = if (isFav) "Unfavorite" else "Favorite",
                                                    tint = if (isFav) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Text(sound.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(sound.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                "BREATHE" -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BREATH_PATTERNS.forEach { pattern ->
                                val selected = selectedBreath.key == pattern.key
                                StyledCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    onClick = {
                                        selectedBreath = pattern
                                        breathPhaseIdx = 0
                                        breathCountdown = pattern.phases.first().second
                                        if (!isPlaying) startCurrentMix()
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

                "GUIDED" -> {
                    item {
                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AccentBadge("Step ${guidedStepIdx + 1} of ${guidedSteps.size}", BrandPurple, icon = Icons.Rounded.SelfImprovement)
                                Text(guidedSteps[guidedStepIdx].first, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(guidedSteps[guidedStepIdx].second, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { guidedStepIdx = (guidedStepIdx - 1 + guidedSteps.size) % guidedSteps.size },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("Previous") }
                                    Button(
                                        onClick = {
                                            guidedStepIdx = (guidedStepIdx + 1) % guidedSteps.size
                                            if (!isPlaying) startCurrentMix()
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
                            StyledCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Total Mindful Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                        Text("$totalMin minutes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    AccentBadge("${historyEntries.size} sessions", BrandPurple)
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

    if (showSaveMixDialog) {
        AlertDialog(
            onDismissRequest = { showSaveMixDialog = false },
            title = { Text("Save Favourite Mix") },
            text = {
                OutlinedTextField(
                    value = newMixName,
                    onValueChange = { newMixName = it },
                    label = { Text("Mix name (e.g. Rainy Study)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val name = newMixName.trim().ifBlank { "Calm Mix ${savedMixes.size + 1}" }
                    val activeMap = mixerLevels.filterValues { it > 0.01f }.toMap()
                    val updated = listOf(SavedMix("mix_${System.currentTimeMillis()}", name, activeMap)) + savedMixes
                    onSaveMixesJson(serializeMixes(updated))
                    newMixName = ""
                    showSaveMixDialog = false
                    Toast.makeText(context, "Saved \"$name\"", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveMixDialog = false }) { Text("Cancel") }
            }
        )
    }
}
