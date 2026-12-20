package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.FocusSessionEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.util.TimeUtils
import com.example.viewmodel.FocusState
import com.example.viewmodel.StopwatchState
import com.example.viewmodel.TimerState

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
    initialTab: String = "TIMER"
) {
    var tab by remember(initialTab) { mutableStateOf(initialTab) }
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(title = "Timer & Stopwatch", onBack = onBack)
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(selected = tab == "TIMER", onClick = { tab = "TIMER" }, label = { Text("Countdown Timer") }, modifier = Modifier.weight(1f))
                FilterChip(selected = tab == "STOPWATCH", onClick = { tab = "STOPWATCH" }, label = { Text("Stopwatch") }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))

            if (tab == "TIMER") {
                val progress = if (timerState.totalSeconds == 0L) 0f
                else timerState.remainingSeconds.toFloat() / timerState.totalSeconds.toFloat()

                Box(
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.outlineVariant
                    Canvas(modifier = Modifier.size(220.dp)) {
                        drawArc(trackColor, 0f, 360f, false, style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
                        drawArc(
                            brush = Brush.sweepGradient(listOf(ElectricBlue, SkyBlue, ElectricBlue)),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = TimeUtils.formatDurationHms(timerState.remainingSeconds),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (timerState.isFinished) "Finished!" else timerState.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (timerState.isFinished) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5 to "5m", 10 to "10m", 20 to "20m", 30 to "30m").forEach { (mins, label) ->
                        OutlinedButton(
                            onClick = { onSetTimer(mins * 60L, "$mins min Timer") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text(label) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showCustomDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Set Custom Duration") }

                Spacer(Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onResetTimer,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Reset")
                    }
                    Button(
                        onClick = onToggleTimer,
                        modifier = Modifier.weight(1.4f).height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (timerState.isRunning) "Pause" else "Start")
                    }
                }
            } else {
                // Stopwatch
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = TimeUtils.formatStopwatchMillis(stopwatchState.elapsedMillis),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Precision Stopwatch", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = if (stopwatchState.isRunning) onLapStopwatch else onResetStopwatch,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(if (stopwatchState.isRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (stopwatchState.isRunning) "Lap" else "Reset")
                    }
                    Button(
                        onClick = onToggleStopwatch,
                        modifier = Modifier.weight(1.4f).height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(if (stopwatchState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (stopwatchState.isRunning) "Pause" else if (stopwatchState.elapsedMillis > 0L) "Resume" else "Start")
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(stopwatchState.laps) { idx, lapMs ->
                        val lapNum = stopwatchState.laps.size - idx
                        StyledCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Lap $lapNum", style = MaterialTheme.typography.titleSmall)
                                Text(TimeUtils.formatStopwatchMillis(lapMs), fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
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
                    label = { Text("Minutes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val m = minutesText.toLongOrNull()?.coerceIn(1, 360) ?: 15
                    onSetTimer(m * 60L, "$m min Timer")
                    showCustomDialog = false
                }) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun FocusModeScreen(
    focusState: FocusState,
    sessions: List<FocusSessionEntity>,
    onConfigure: (String, Int) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onDeleteSession: (Int) -> Unit,
    onBack: () -> Unit
) {
    var showCustomFocusDialog by remember { mutableStateOf(false) }
    val todayKey = remember { TimeUtils.todayDateKey() }
    val todayMinutes = remember(sessions, todayKey) {
        sessions.filter { TimeUtils.formatDateKey(it.completedAtMillis) == todayKey }.sumOf { it.durationMinutes }
    }
    val totalSec = focusState.selectedMinutes * 60f
    val progress = if (totalSec <= 0f) 0f else focusState.remainingSeconds / totalSec

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Focus Mode",
            subtitle = "$todayMinutes min today • ${sessions.sumOf { it.durationMinutes }} min total",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("WORK" to "Work 25m" to 25, "STUDY" to "Study 45m" to 45, "BREAK" to "Break 5m" to 5).forEach { (pair, mins) ->
                        val (mode, label) = pair
                        FilterChip(
                            selected = focusState.mode == mode && focusState.selectedMinutes == mins,
                            onClick = { onConfigure(mode, mins) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showCustomFocusDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Custom Focus Duration (${focusState.selectedMinutes} min)")
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                            val trackColor = MaterialTheme.colorScheme.outlineVariant
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(trackColor, 0f, 360f, false, style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
                                drawArc(
                                    color = if (focusState.mode == "BREAK") SuccessEmerald else ElectricBlue,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(14.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    TimeUtils.formatDurationHms(focusState.remainingSeconds),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.displayLarge
                                )
                                Text(
                                    focusState.mode.lowercase().replaceFirstChar { it.uppercase() } + " Session",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (focusState.completedBanner) {
                            Spacer(Modifier.height(10.dp))
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                                Text("Session recorded in history!", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                                Text("Reset")
                            }
                            Button(onClick = onToggle, modifier = Modifier.weight(1.4f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
                                Icon(if (focusState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (focusState.isRunning) "Pause" else "Start Focus")
                            }
                        }
                    }
                }
            }

            item {
                Text("Session History", style = MaterialTheme.typography.titleLarge)
            }

            if (sessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.SelfImprovement,
                        title = "No sessions logged yet",
                        subtitle = "Complete a focus or study timer to build your session history."
                    )
                }
            } else {
                items(sessions, key = { it.id }) { s ->
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${s.label} • ${s.durationMinutes} min", style = MaterialTheme.typography.titleMedium)
                                Text(TimeUtils.formatShortDateTime(s.completedAtMillis), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteSession(s.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete session", tint = MaterialTheme.colorScheme.error)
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
                        singleLine = true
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
}
