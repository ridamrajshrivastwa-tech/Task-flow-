package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import com.example.data.local.CustomMultiTimer
import com.example.notifications.CustomRingtoneHelper
import com.example.ui.components.AnimatedProgressRing
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FocusSessionEntity
import com.example.ui.components.AccentBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.AuroraGradient
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.taskFlowHeroGradient
import com.example.ui.theme.ForestGradient
import com.example.ui.theme.MistGradient
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OceanGradient
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.util.TimeUtils
import com.example.viewmodel.FocusState
import com.example.viewmodel.StopwatchState
import com.example.viewmodel.TimerState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TimerStopwatchScreen(
    timerState: TimerState,
    stopwatchState: StopwatchState,
    onSetTimer: (Long, String) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onBack: () -> Unit,
    initialTab: String = "TIMER",
    multiTimers: List<CustomMultiTimer> = emptyList(),
    onSetTimerSound: (String) -> Unit = {},
    onToggleTimerRepeat: () -> Unit = {},
    onAddMultiTimer: (String, Long, String, Boolean) -> Unit = { _, _, _, _ -> },
    onToggleMultiTimer: (String) -> Unit = {},
    onResetMultiTimer: (String) -> Unit = {},
    onDeleteMultiTimer: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showAddMultiDialog by remember { mutableStateOf(false) }
    var previewingSound by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { CustomRingtoneHelper.stopSound() }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = if (tab == "TIMER") "Countdown Timer" else "Stopwatch",
            subtitle = if (tab == "TIMER") timerState.label else "Precision lap chronometer",
            onBack = onBack
        )
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            SegmentedPillRow(
                options = listOf("TIMER" to "Timer", "STOPWATCH" to "Stopwatch"),
                selectedKey = tab,
                onSelect = { tab = it }
            )
            Spacer(Modifier.height(14.dp))

            if (tab == "TIMER") {
                val rawProgress = if (timerState.totalSeconds == 0L) 0f
                else timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()
                val animatedProgress by animateFloatAsState(
                    targetValue = rawProgress.coerceIn(0f, 1f),
                    animationSpec = tween(400),
                    label = "timerArc"
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(250.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = MaterialTheme.colorScheme.outlineVariant
                            val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 6.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(238.dp)
                            ) {}
                            Canvas(modifier = Modifier.size(218.dp)) {
                                val radius = size.minDimension / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)
                                for (i in 0 until 60) {
                                    val angle = (i * 6.0 - 90.0) * (PI / 180.0)
                                    val major = i % 5 == 0
                                    val rOuter = radius - 4.dp.toPx()
                                    val rInner = rOuter - (if (major) 10.dp.toPx() else 5.dp.toPx())
                                    drawLine(
                                        color = tickColor,
                                        start = Offset(center.x + (rInner * cos(angle)).toFloat(), center.y + (rInner * sin(angle)).toFloat()),
                                        end = Offset(center.x + (rOuter * cos(angle)).toFloat(), center.y + (rOuter * sin(angle)).toFloat()),
                                        strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                                val arcPad = 16.dp.toPx()
                                val arcSize = size.copy(width = size.width - arcPad * 2, height = size.height - arcPad * 2)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(arcPad, arcPad),
                                    size = arcSize,
                                    style = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        if (timerState.isFinished) listOf(SuccessEmerald, Color(0xFF34D399), SuccessEmerald)
                                        else listOf(RoyalBlue, ElectricBlue, SkyBlue, RoyalBlue)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    topLeft = Offset(arcPad, arcPad),
                                    size = arcSize,
                                    style = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = TimeUtils.formatDurationHms(timerState.remainingSeconds),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 36.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                AccentBadge(
                                    text = if (timerState.isFinished) "Time's Up!" else if (timerState.isRunning) (if (timerState.repeat) "Looping" else "Counting down") else timerState.label,
                                    tint = if (timerState.isFinished) SuccessEmerald else ElectricBlue
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5 to "5m", 10 to "10m", 20 to "20m", 30 to "30m").forEach { (mins, label) ->
                                val active = timerState.totalSeconds == mins * 60L
                                Surface(
                                    onClick = { onSetTimer(mins * 60L, "$mins min Timer") },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showCustomDialog = true },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Custom", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showSoundDialog = true },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sound", maxLines = 1)
                            }
                            FilterChip(
                                selected = timerState.repeat,
                                onClick = onToggleTimerRepeat,
                                leadingIcon = { Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Repeat", maxLines = 1) }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onResetTimer,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 2.dp,
                                modifier = Modifier.size(58.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(26.dp))
                                }
                            }
                            Surface(
                                onClick = onToggleTimer,
                                shape = CircleShape,
                                color = if (timerState.isRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                shadowElevation = 8.dp,
                                modifier = Modifier.size(76.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (timerState.isRunning) "Pause timer" else "Start timer",
                                        tint = Color.White,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.size(58.dp))
                        }
                    }

                    // Multiple Custom Timers Section
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Multi-Timers (${multiTimers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { showAddMultiDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Timer")
                            }
                        }
                    }

                    if (multiTimers.isEmpty()) {
                        item {
                            StyledCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Create extra independent timers (e.g., Tea 3m, Workout 45s, Laundry 35m).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(multiTimers, key = { it.id }) { mt ->
                            StyledCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mt.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            TimeUtils.formatDurationHms(mt.remainingSeconds),
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (mt.isFinished) SuccessEmerald else MaterialTheme.colorScheme.primary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (mt.repeat) AccentBadge("Repeat", ElectricBlue)
                                            if (mt.isFinished) AccentBadge("Done!", SuccessEmerald)
                                        }
                                    }
                                    IconButton(onClick = { onToggleMultiTimer(mt.id) }) {
                                        Icon(
                                            if (mt.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Start or pause ${mt.label}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onResetMultiTimer(mt.id) }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset ${mt.label}")
                                    }
                                    IconButton(onClick = { onDeleteMultiTimer(mt.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete ${mt.label}", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Professional Precision Stopwatch View
                val fastestLap = remember(stopwatchState.laps) { stopwatchState.laps.minOrNull() }
                val slowestLap = remember(stopwatchState.laps) { stopwatchState.laps.maxOrNull() }

                GradientHeroCard(
                    colors = taskFlowHeroGradient(),
                    cornerRadius = 28.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 38.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(color = Color.White.copy(alpha = 0.16f), shape = CircleShape) {
                            Text(
                                text = if (stopwatchState.isRunning) "RECORDING" else if (stopwatchState.elapsedMillis > 0L) "PAUSED" else "READY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = TimeUtils.formatStopwatchMillis(stopwatchState.elapsedMillis),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 44.sp,
                            color = Color.White,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${stopwatchState.laps.size} lap${if (stopwatchState.laps.size == 1) "" else "s"} recorded",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = if (stopwatchState.isRunning) onLapStopwatch else onResetStopwatch,
                        modifier = Modifier.weight(1f).height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(if (stopwatchState.isRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (stopwatchState.isRunning) "Lap" else "Reset", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onToggleStopwatch,
                        modifier = Modifier.weight(1.4f).height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(if (stopwatchState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (stopwatchState.isRunning) "Pause" else if (stopwatchState.elapsedMillis > 0L) "Resume" else "Start",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (stopwatchState.laps.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("LAP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("STATUS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("SPLIT TIME", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(stopwatchState.laps) { idx, lapMs ->
                        val lapNum = stopwatchState.laps.size - idx
                        val isFastest = stopwatchState.laps.size >= 2 && lapMs == fastestLap
                        val isSlowest = stopwatchState.laps.size >= 2 && lapMs == slowestLap && lapMs != fastestLap
                        StyledCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = when {
                                isFastest -> SuccessEmerald.copy(alpha = 0.45f)
                                isSlowest -> DangerRose.copy(alpha = 0.4f)
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Lap #$lapNum", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                when {
                                    isFastest -> AccentBadge("Fastest", SuccessEmerald)
                                    isSlowest -> AccentBadge("Slowest", DangerRose)
                                    else -> Spacer(Modifier.width(1.dp))
                                }
                                Text(
                                    TimeUtils.formatStopwatchMillis(lapMs),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isFastest) SuccessEmerald else if (isSlowest) DangerRose else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        var minutesText by remember { mutableStateOf("15") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Custom Timer Duration") },
            text = {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { c -> c.isDigit() } },
                    label = { Text("Minutes (1–360)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val m = minutesText.toLongOrNull()?.coerceIn(1, 360) ?: 15
                    onSetTimer(m * 60L, "$m min Timer")
                    showCustomDialog = false
                }) { Text("Set Timer") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSoundDialog) {
        AlertDialog(
            onDismissRequest = {
                CustomRingtoneHelper.stopSound()
                previewingSound = null
                showSoundDialog = false
            },
            title = { Text("Timer Sound", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (CustomRingtoneHelper.REMINDER_SOUNDS + CustomRingtoneHelper.ALARM_SOUNDS).forEach { opt ->
                        val selected = timerState.soundKey == opt.key
                        val playing = previewingSound == opt.key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth().clickable { onSetTimerSound(opt.key) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(opt.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(opt.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    if (playing) {
                                        CustomRingtoneHelper.stopSound()
                                        previewingSound = null
                                    } else {
                                        previewingSound = opt.key
                                        CustomRingtoneHelper.playPreview(context, opt.key, isAlarm = opt in CustomRingtoneHelper.ALARM_SOUNDS) {
                                            previewingSound = null
                                        }
                                    }
                                }) {
                                    Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = "Preview sound", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    CustomRingtoneHelper.stopSound()
                    previewingSound = null
                    showSoundDialog = false
                }) { Text("Done") }
            }
        )
    }

    if (showAddMultiDialog) {
        var labelText by remember { mutableStateOf("") }
        var minsText by remember { mutableStateOf("5") }
        var repeatChecked by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddMultiDialog = false },
            title = { Text("Add Custom Timer", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Label (e.g. Tea, Stretch)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = minsText,
                        onValueChange = { minsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes (1–240)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    FilterChip(
                        selected = repeatChecked,
                        onClick = { repeatChecked = !repeatChecked },
                        leadingIcon = { Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Repeat automatically") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val m = minsText.toLongOrNull()?.coerceIn(1, 240) ?: 5L
                    onAddMultiTimer(labelText.ifBlank { "$m min Timer" }, m * 60L, timerState.soundKey, repeatChecked)
                    showAddMultiDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddMultiDialog = false }) { Text("Cancel") } }
        )
    }
}

private data class FocusTheme(
    val name: String,
    val gradient: List<Color>,
    val swatch: Color
)

private val FOCUS_THEMES = listOf(
    FocusTheme("Sky", OceanGradient, Color(0xFF3B82F6)),
    FocusTheme("Blossom", MistGradient, Color(0xFFEC4899)),
    FocusTheme("Lavender", AuroraGradient, Color(0xFF8B5CF6)),
    FocusTheme("Mint", ForestGradient, Color(0xFF10B981))
)

@Composable
fun FocusModeScreen(
    focusState: FocusState,
    sessions: List<FocusSessionEntity>,
    dailyTargetMinutes: Int = 60,
    onSetDailyTarget: (Int) -> Unit = {},
    onConfigure: (String, Int) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onDeleteSession: (Int) -> Unit,
    onBack: () -> Unit
) {
    var showCustomFocusDialog by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }
    var themeIndex by remember { mutableIntStateOf(0) }
    var distractionFree by remember { mutableStateOf(false) }
    val activeTheme = FOCUS_THEMES[themeIndex]

    val todayKey = remember { TimeUtils.todayDateKey() }
    val todayMinutes = remember(sessions, todayKey) {
        sessions.filter { TimeUtils.formatDateKey(it.completedAtMillis) == todayKey }.sumOf { it.durationMinutes }
    }
    val totalMinutes = remember(sessions) { sessions.sumOf { it.durationMinutes } }
    val targetProgress = (todayMinutes.toFloat() / dailyTargetMinutes.coerceAtLeast(10)).coerceIn(0f, 1f)
    val totalSec = focusState.selectedMinutes * 60f
    val rawProgress = if (totalSec <= 0f) 0f else focusState.remainingSeconds / totalSec
    val progress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(450),
        label = "focusArc"
    )

    val breath by rememberInfiniteTransition(label = "breath").animateFloat(
        initialValue = 1f,
        targetValue = if (focusState.isRunning) 1.07f else 1f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "bScale"
    )

    if (distractionFree) {
        BackHandler { distractionFree = false }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(activeTheme.gradient))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                Text("FOCUS ROOM", style = MaterialTheme.typography.labelLarge, letterSpacing = 2.sp, color = Color.White.copy(alpha = 0.85f))
                Text(
                    TimeUtils.formatDurationHms(focusState.remainingSeconds),
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 62.sp,
                    color = Color.White
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onToggle,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = activeTheme.swatch),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(if (focusState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (focusState.isRunning) "Pause" else "Resume", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { distractionFree = false },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit full screen", tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Exit", color = Color.White)
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Focus Room",
            subtitle = "$todayMinutes / $dailyTargetMinutes min daily goal",
            onBack = onBack,
            actions = {
                IconButton(onClick = { distractionFree = true }) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = "Distraction-free mode", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Daily Focus Goal Ring
            item {
                StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { showTargetDialog = true }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnimatedProgressRing(
                            progress = targetProgress,
                            size = 58.dp,
                            strokeWidth = 6.dp,
                            activeColor = activeTheme.swatch
                        ) {
                            Text("${(targetProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Focus Target", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("$todayMinutes of $dailyTargetMinutes min completed • Tap to edit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }



            // Relaxing Theme Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FOCUS_THEMES.forEachIndexed { idx, theme ->
                        val selected = idx == themeIndex
                        Surface(
                            onClick = { themeIndex = idx },
                            shape = CircleShape,
                            color = if (selected) theme.swatch.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) theme.swatch else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(14.dp).clip(CircleShape).background(theme.swatch))
                                Spacer(Modifier.width(6.dp))
                                Text(theme.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Immersive Distraction-Free Focus Canvas
            item {
                GradientHeroCard(
                    colors = activeTheme.gradient,
                    cornerRadius = 30.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("WORK" to "Work 25m" to 25, "STUDY" to "Study 45m" to 45, "BREAK" to "Break 5m" to 5).forEach { (pair, mins) ->
                                val (mode, label) = pair
                                val selected = focusState.mode == mode && focusState.selectedMinutes == mins
                                Surface(
                                    onClick = { onConfigure(mode, mins) },
                                    shape = CircleShape,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.16f),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) activeTheme.swatch else Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(26.dp))
                        Box(modifier = Modifier.size(214.dp), contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(204.dp)
                                    .scale(breath)
                                    .alpha(0.18f)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Canvas(modifier = Modifier.size(196.dp)) {
                                drawArc(
                                    color = Color.White.copy(alpha = 0.2f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(13.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = Color.White,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(13.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    TimeUtils.formatDurationHms(focusState.remainingSeconds),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 40.sp,
                                    color = Color.White
                                )
                                Text(
                                    "${focusState.mode.lowercase().replaceFirstChar { it.uppercase() }} Session",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (focusState.completedBanner) {
                            Spacer(Modifier.height(14.dp))
                            Surface(color = Color.White.copy(alpha = 0.22f), shape = CircleShape) {
                                Text(
                                    "Session complete & saved!",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                onClick = onReset,
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reset", color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Button(
                                onClick = onToggle,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = activeTheme.swatch),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1.4f).height(52.dp)
                            ) {
                                Icon(if (focusState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (focusState.isRunning) "Pause" else "Begin Focus", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        TextButton(onClick = { showCustomFocusDialog = true }) {
                            Text("Customize duration (${focusState.selectedMinutes} min)", color = Color.White.copy(alpha = 0.9f))
                        }
                    }
                }
            }

            item {
                Text("Session History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            if (sessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.SelfImprovement,
                        title = "No sessions logged yet",
                        subtitle = "Complete a focus or study timer to track your deep-work progress."
                    )
                }
            } else {
                items(sessions, key = { it.id }) { s ->
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(activeTheme.swatch.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = activeTheme.swatch, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${s.label} • ${s.durationMinutes} min", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(TimeUtils.formatShortDateTime(s.completedAtMillis), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteSession(s.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomFocusDialog) {
        var minsInput by remember { mutableStateOf(focusState.selectedMinutes.toString()) }
        var modeChoice by remember { mutableStateOf(focusState.mode) }
        AlertDialog(
            onDismissRequest = { showCustomFocusDialog = false },
            title = { Text("Custom Focus Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("WORK" to "Work", "STUDY" to "Study", "BREAK" to "Break").forEach { (m, lbl) ->
                            FilterChip(
                                selected = modeChoice == m,
                                onClick = { modeChoice = m },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = minsInput,
                        onValueChange = { minsInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duration (minutes, 1–180)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val m = minsInput.toIntOrNull()?.coerceIn(1, 180) ?: focusState.selectedMinutes
                    onConfigure(modeChoice, m)
                    showCustomFocusDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showCustomFocusDialog = false }) { Text("Cancel") } }
        )
    }

    if (showTargetDialog) {
        var goalInput by remember { mutableStateOf(dailyTargetMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showTargetDialog = false },
            title = { Text("Daily Focus Target") },
            text = {
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Target minutes per day") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val m = goalInput.toIntOrNull()?.coerceIn(10, 480) ?: 60
                    onSetDailyTarget(m)
                    showTargetDialog = false
                }) { Text("Save Goal") }
            },
            dismissButton = { TextButton(onClick = { showTargetDialog = false }) { Text("Cancel") } }
        )
    }
}
