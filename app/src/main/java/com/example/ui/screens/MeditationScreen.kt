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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.BlossomPink
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.MintGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TealAccent
import kotlinx.coroutines.delay

@Composable
fun MeditationScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val player = remember { MeditationAudioPlayer() }

    var selectedSound by remember { mutableStateOf(MeditationSound.RAIN) }
    var customSoundKey by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(0.7f) }
    var selectedMinutes by remember { mutableIntStateOf(10) } // 0 = continuous
    var remainingSeconds by remember { mutableIntStateOf(10 * 60) }
    var breathPhaseIndex by remember { mutableIntStateOf(0) }

    val breathLabels = remember { listOf("Inhale slowly", "Hold gently", "Exhale softly") }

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
            selectedSound = MeditationSound.CUSTOM
            if (isPlaying) {
                player.startCustom(context, savedKey, volume) {
                    isPlaying = false
                    Toast.makeText(context, "Could not play selected audio file.", Toast.LENGTH_SHORT).show()
                }
            }
            Toast.makeText(context, "Loaded: ${CustomRingtoneHelper.labelFor(context, savedKey)}", Toast.LENGTH_SHORT).show()
        }
    }

    // Stop playback cleanly when leaving the screen
    DisposableEffect(Unit) {
        onDispose {
            player.stop()
        }
    }

    // Countdown timer & breathing guide ticker
    LaunchedEffect(isPlaying, selectedMinutes) {
        if (!isPlaying) return@LaunchedEffect
        var tick = 0
        while (isPlaying) {
            delay(1000L)
            tick++
            breathPhaseIndex = (tick / 4) % 3
            if (selectedMinutes > 0) {
                if (remainingSeconds > 0) {
                    remainingSeconds--
                } else {
                    player.stop()
                    isPlaying = false
                    remainingSeconds = selectedMinutes * 60
                    Toast.makeText(context, "Meditation session complete!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun startOrPause() {
        if (isPlaying) {
            player.stop()
            isPlaying = false
        } else {
            if (selectedMinutes > 0 && remainingSeconds <= 0) {
                remainingSeconds = selectedMinutes * 60
            }
            isPlaying = true
            if (selectedSound == MeditationSound.CUSTOM) {
                val key = customSoundKey
                if (key == null) {
                    isPlaying = false
                    audioPicker.launch(arrayOf("audio/*"))
                    return
                }
                player.startCustom(context, key, volume) {
                    isPlaying = false
                    Toast.makeText(context, "Could not play that audio file.", Toast.LENGTH_SHORT).show()
                }
            } else {
                player.startBuiltIn(selectedSound, volume)
            }
        }
    }

    fun stopSession() {
        player.stop()
        isPlaying = false
        breathPhaseIndex = 0
        remainingSeconds = selectedMinutes * 60
    }

    val infinite = rememberInfiniteTransition(label = "breathAnim")
    val breathScale by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = if (isPlaying) 1.16f else 0.94f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    val haloAlpha by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = if (isPlaying) 0.55f else 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloAlpha"
    )

    val customLabel = customSoundKey?.let { CustomRingtoneHelper.labelFor(context, it) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Meditation",
            subtitle = "Calm pastel sound sanctuary",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Watercolor Card + Breathing Circle
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(30.dp), ambientColor = SkyBlue.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(30.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(30.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_meditation_hero),
                        contentDescription = "Peaceful pastel lotus ripples",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.48f),
                                        Color(0xFFF0F9FF).copy(alpha = 0.62f),
                                        Color(0xFFFFF1F6).copy(alpha = 0.58f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(196.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(170.dp)
                                    .scale(breathScale)
                                    .alpha(haloAlpha)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(BlossomPink.copy(alpha = 0.45f), SkyBlue.copy(alpha = 0.35f), MintGreen.copy(alpha = 0.20f))
                                        )
                                    )
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.92f),
                                shadowElevation = 6.dp,
                                border = BorderStroke(2.dp, SkyBlue.copy(alpha = 0.38f)),
                                modifier = Modifier
                                    .size(138.dp)
                                    .scale(if (isPlaying) 0.95f + (breathScale - 0.88f) * 0.3f else 1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Spa,
                                        contentDescription = null,
                                        tint = BlossomPink,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (selectedMinutes == 0) "∞"
                                        else "%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60),
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isPlaying) breathLabels[breathPhaseIndex] else "Ready",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (selectedSound == MeditationSound.CUSTOM) (customLabel ?: "My Audio File") else selectedSound.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (selectedSound == MeditationSound.CUSTOM) "Looping from your phone storage"
                            else selectedSound.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(18.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = ::stopSession,
                                shape = CircleShape,
                                color = Color.White,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 2.dp,
                                modifier = Modifier.size(54.dp).testTag("meditation_stop_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop session", tint = BlossomPink, modifier = Modifier.size(26.dp))
                                }
                            }
                            Surface(
                                onClick = ::startOrPause,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 8.dp,
                                modifier = Modifier.size(72.dp).testTag("meditation_play_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause meditation" else "Play meditation",
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.size(54.dp))
                        }
                    }
                }
            }

            // Timer Presets
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Session Duration", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10, 15, 20, 30, 0).forEach { mins ->
                                FilterChip(
                                    selected = selectedMinutes == mins,
                                    onClick = {
                                        selectedMinutes = mins
                                        remainingSeconds = mins * 60
                                    },
                                    label = { Text(if (mins == 0) "Continuous" else "${mins} min") }
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Volume",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Slider(
                                value = volume,
                                onValueChange = {
                                    volume = it
                                    player.setVolume(it)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${(volume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(38.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                }
            }

            // Built-in Calming Sounds
            item {
                Text(
                    "Calming Sounds",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            val builtIns = listOf(
                Triple(MeditationSound.RAIN, Icons.Rounded.WaterDrop, SkyBlue),
                Triple(MeditationSound.OCEAN, Icons.Rounded.Waves, Color(0xFF3B82F6)),
                Triple(MeditationSound.OM, Icons.Rounded.SelfImprovement, LavenderAccent),
                Triple(MeditationSound.BOWL, Icons.Rounded.MusicNote, BlossomPink),
                Triple(MeditationSound.FOREST, Icons.Rounded.Air, MintGreen)
            )
            items(builtIns.chunked(2).size) { rowIndex ->
                val pair = builtIns.chunked(2)[rowIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { (sound, icon, tint) ->
                        MeditationSoundCard(
                            title = sound.title,
                            subtitle = sound.subtitle,
                            icon = icon,
                            tint = tint,
                            selected = selectedSound == sound,
                            onClick = {
                                selectedSound = sound
                                if (isPlaying) {
                                    player.startBuiltIn(sound, volume)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Pick Your Own Audio File
            item {
                StyledCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (selectedSound == MeditationSound.CUSTOM) BlossomPink.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(BlossomPink.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = BlossomPink, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Choose Audio from File", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = customLabel ?: "Play any relaxing MP3, WAV or audio file from your phone",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("meditation_pick_file_button")
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (customLabel != null) "Change Audio File" else "Select from Phone Files")
                        }
                        if (customSoundKey != null && selectedSound != MeditationSound.CUSTOM) {
                            Surface(
                                onClick = {
                                    selectedSound = MeditationSound.CUSTOM
                                    if (isPlaying) {
                                        player.startCustom(context, customSoundKey!!, volume) {
                                            isPlaying = false
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = TealAccent.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Use saved file: $customLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TealAccent,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MeditationSoundCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (selected) tint else MaterialTheme.colorScheme.outlineVariant,
        label = "medBorder"
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (selected) tint.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 3.dp else 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint.copy(alpha = if (selected) 0.24f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
