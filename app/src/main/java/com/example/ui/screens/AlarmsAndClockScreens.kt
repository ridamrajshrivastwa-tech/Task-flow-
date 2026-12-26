package com.example.ui.screens

import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AlarmEntity
import com.example.data.local.AlarmHistoryEntry
import com.example.data.local.BedtimeSchedule
import com.example.data.local.BrahmastraAnalytics
import com.example.data.local.WorldClockEntity
import com.example.data.weather.WorldCityCatalog
import com.example.notifications.CustomRingtoneHelper
import com.example.ui.components.AccentBadge
import com.example.ui.components.AlarmEditorSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.taskFlowHeroGradient
import com.example.util.TimeUtils
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AlarmsScreen(
    alarms: List<AlarmEntity>,
    smartWakeAlarmIds: Set<Int> = emptySet(),
    use24HourClock: Boolean = false,
    alarmHistory: List<AlarmHistoryEntry> = emptyList(),
    bedtimeSchedule: BedtimeSchedule = BedtimeSchedule(),
    onSaveBedtime: (BedtimeSchedule) -> Unit = {},
    onClearAlarmHistory: () -> Unit = {},
    onSave: (AlarmEntity) -> Unit,
    onSaveWithSmartWake: ((AlarmEntity, Boolean) -> Unit)? = null,
    onToggle: (AlarmEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    var editing by remember { mutableStateOf<AlarmEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var previewingAlarmId by remember { mutableStateOf<Int?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    DisposableEffect(Unit) {
        onDispose { CustomRingtoneHelper.stopSound() }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val context = LocalContext.current
    val needsExactAlarmPermission = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am != null && !am.canScheduleExactAlarms()
        } else false
    }

    val nextAlarm = remember(alarms, nowMillis) {
        alarms.filter { it.isEnabled }
            .minByOrNull { TimeUtils.nextAlarmTriggerMillis(it.hour, it.minute, it.repeatDaysCsv) }
    }
    val nextAlarmCountdown = remember(nextAlarm, nowMillis) {
        if (nextAlarm == null) null
        else {
            val diffMin = ((TimeUtils.nextAlarmTriggerMillis(nextAlarm.hour, nextAlarm.minute, nextAlarm.repeatDaysCsv) - nowMillis) / 60_000L).coerceAtLeast(0L)
            val hrs = diffMin / 60
            val mins = diffMin % 60
            when {
                hrs > 0 -> "Rings in ${hrs}h ${mins}m"
                mins > 0 -> "Rings in ${mins} min"
                else -> "Rings very soon"
            }
        }
    }

    val dayOrder = remember {
        listOf(
            Calendar.MONDAY to "M",
            Calendar.TUESDAY to "T",
            Calendar.WEDNESDAY to "W",
            Calendar.THURSDAY to "T",
            Calendar.FRIDAY to "F",
            Calendar.SATURDAY to "S",
            Calendar.SUNDAY to "S"
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Alarm Clock",
            subtitle = "${alarms.count { it.isEnabled }} of ${alarms.size} active",
            onBack = onBack,
            actions = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(onClick = { editing = null; showEditor = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add alarm", tint = Color.White)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Next Alarm Hero Card
            item {
                GradientHeroCard(
                    colors = if (nextAlarm != null) taskFlowHeroGradient()
                    else listOf(Color(0xFF93C5FD), Color(0xFFBAE6FD))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = nextAlarmCountdown ?: "No active alarms",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = nextAlarm?.let { TimeUtils.formatTime(it.hour, it.minute, use24HourClock) } ?: "--:--",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 38.sp,
                                color = Color.White
                            )
                            Text(
                                text = nextAlarm?.label ?: "Tap + to schedule your next alarm",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (nextAlarm != null) Icons.Rounded.Alarm else Icons.Rounded.AlarmOff,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            // Bedtime & Wake-Up Schedule Card
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(IndigoAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text("Bedtime & Wake-Up", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    val sleepMins = run {
                                        val bedTotal = bedtimeSchedule.bedHour * 60 + bedtimeSchedule.bedMinute
                                        val wakeTotal = bedtimeSchedule.wakeHour * 60 + bedtimeSchedule.wakeMinute
                                        ((wakeTotal - bedTotal) + 1440) % 1440
                                    }
                                    Text(
                                        "${sleepMins / 60}h ${sleepMins % 60}m sleep window",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = bedtimeSchedule.enabled,
                                onCheckedChange = { enabled ->
                                    val next = bedtimeSchedule.copy(enabled = enabled)
                                    onSaveBedtime(next)
                                    val existingWake = alarms.firstOrNull { it.label == "Wake-Up (Bedtime Schedule)" }
                                    if (enabled) {
                                        onSave(
                                            (existingWake ?: AlarmEntity(
                                                label = "Wake-Up (Bedtime Schedule)",
                                                hour = next.wakeHour,
                                                minute = next.wakeMinute,
                                                repeatDaysCsv = "2,3,4,5,6",
                                                soundKey = next.soundKey
                                            )).copy(
                                                hour = next.wakeHour,
                                                minute = next.wakeMinute,
                                                soundKey = next.soundKey,
                                                isEnabled = true
                                            )
                                        )
                                    } else if (existingWake != null && existingWake.isEnabled) {
                                        onSave(existingWake.copy(isEnabled = false))
                                    }
                                }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(context, { _, h, m ->
                                        onSaveBedtime(bedtimeSchedule.copy(bedHour = h, bedMinute = m))
                                    }, bedtimeSchedule.bedHour, bedtimeSchedule.bedMinute, use24HourClock).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.NightsStay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bed ${TimeUtils.formatTime(bedtimeSchedule.bedHour, bedtimeSchedule.bedMinute, use24HourClock)}")
                            }
                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(context, { _, h, m ->
                                        val next = bedtimeSchedule.copy(wakeHour = h, wakeMinute = m)
                                        onSaveBedtime(next)
                                        if (next.enabled) {
                                            val existingWake = alarms.firstOrNull { it.label == "Wake-Up (Bedtime Schedule)" }
                                            onSave(
                                                (existingWake ?: AlarmEntity(
                                                    label = "Wake-Up (Bedtime Schedule)",
                                                    hour = h,
                                                    minute = m,
                                                    repeatDaysCsv = "2,3,4,5,6",
                                                    soundKey = next.soundKey
                                                )).copy(
                                                    hour = h,
                                                    minute = m,
                                                    isEnabled = true
                                                )
                                            )
                                        }
                                    }, bedtimeSchedule.wakeHour, bedtimeSchedule.wakeMinute, use24HourClock).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Wake ${TimeUtils.formatTime(bedtimeSchedule.wakeHour, bedtimeSchedule.wakeMinute, use24HourClock)}")
                            }
                        }
                    }
                }
            }

            // Alarm History Expandable Card
            item {
                StyledCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showHistory = !showHistory }
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text("Alarm History (${alarmHistory.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            if (showHistory && alarmHistory.isNotEmpty()) {
                                TextButton(onClick = onClearAlarmHistory) { Text("Clear") }
                            } else {
                                Text(if (showHistory) "Hide" else "View", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (showHistory) {
                            if (alarmHistory.isEmpty()) {
                                Text(
                                    "Recent triggered, snoozed, and dismissed alarms appear here automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                alarmHistory.take(10).forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(TimeUtils.formatShortDateTime(entry.timestampMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        AccentBadge(
                                            entry.event,
                                            when {
                                                entry.event.startsWith("Dismissed") -> SuccessEmerald
                                                entry.event.startsWith("Snoozed") -> WarningAmber
                                                else -> ElectricBlue
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (needsExactAlarmPermission) {
                item {
                    StyledCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Exact Alarm permission needed",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                "Allow Alarms & Reminders in system settings so your alarms ring at the exact minute even when the screen is locked.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Enable Exact Alarms")
                            }
                        }
                    }
                }
            }

            if (alarms.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Alarm,
                        title = "No alarms set",
                        subtitle = "Create custom repeating alarms with snooze and vibration.",
                        buttonLabel = "Add Alarm",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    val repeatSet = remember(alarm.repeatDaysCsv) {
                        alarm.repeatDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
                    }
                    val borderTint by animateColorAsState(
                        targetValue = if (alarm.isEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                        label = "alarmBorder"
                    )
                    val cardTint by animateColorAsState(
                        targetValue = if (alarm.isEnabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        label = "alarmBg"
                    )
                    val timeFormatted = TimeUtils.formatTime(alarm.hour, alarm.minute, use24HourClock)
                    val parts = timeFormatted.split(" ")
                    val digitsPart = parts.firstOrNull() ?: timeFormatted
                    val amPmPart = if (use24HourClock) "" else parts.getOrNull(1).orEmpty()
                    val isSmartWake = alarm.id in smartWakeAlarmIds

                    StyledCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = cardTint,
                        borderColor = borderTint,
                        onClick = { editing = alarm; showEditor = true }
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = digitsPart,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 34.sp,
                                            color = if (alarm.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (amPmPart.isNotBlank()) {
                                            Text(
                                                text = amPmPart,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (alarm.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(start = 6.dp, bottom = 5.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        alarm.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (alarm.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = alarm.isEnabled, onCheckedChange = { onToggle(alarm) })
                            }
                            Spacer(Modifier.height(12.dp))
                            // Repeat Day Dot Indicators
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                dayOrder.forEach { (dayInt, letter) ->
                                    val active = dayInt in repeatSet
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    active && alarm.isEnabled -> MaterialTheme.colorScheme.primary
                                                    active -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            letter,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    AccentBadge(
                                        CustomRingtoneHelper.displayTitle(alarm.soundKey, isAlarm = true),
                                        ElectricBlue,
                                        icon = Icons.Rounded.MusicNote
                                    )
                                    if (isSmartWake) {
                                        AccentBadge("Smart Wake", Color(0xFF7C3AED))
                                    } else {
                                        AccentBadge("${alarm.snoozeMinutes}m", IndigoAccent, icon = Icons.Rounded.Snooze)
                                    }
                                }
                                Row {
                                    val isPreviewing = previewingAlarmId == alarm.id
                                    IconButton(onClick = {
                                        if (isPreviewing) {
                                            CustomRingtoneHelper.stopSound()
                                            previewingAlarmId = null
                                        } else {
                                            previewingAlarmId = alarm.id
                                            CustomRingtoneHelper.playPreview(context, alarm.soundKey, isAlarm = true) {
                                                previewingAlarmId = null
                                            }
                                        }
                                    }) {
                                        Icon(
                                            imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPreviewing) "Stop preview" else "Preview alarm ringtone",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { editing = alarm; showEditor = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit alarm", modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { onDelete(alarm.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete alarm", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AlarmEditorSheet(
            existing = editing,
            initialSmartWake = editing?.id in smartWakeAlarmIds,
            use24HourClock = use24HourClock,
            onDismiss = { showEditor = false },
            onSave = {
                onSave(it)
                showEditor = false
            },
            onSaveWithSmartWake = onSaveWithSmartWake?.let { cb ->
                { entity, smart ->
                    cb(entity, smart)
                    showEditor = false
                }
            }
        )
    }
}

private fun countryFlagEmoji(country: String): String = when {
    country.contains("India", true) -> "🇮🇳"
    country.contains("United States", true) || country.contains("USA", true) -> "🇺🇸"
    country.contains("United Kingdom", true) || country.contains("UK", true) -> "🇬🇧"
    country.contains("Japan", true) -> "🇯🇵"
    country.contains("UAE", true) || country.contains("Emirates", true) -> "🇦🇪"
    country.contains("Singapore", true) -> "🇸🇬"
    country.contains("Australia", true) -> "🇦🇺"
    country.contains("France", true) -> "🇫🇷"
    country.contains("Germany", true) -> "🇩🇪"
    country.contains("Canada", true) -> "🇨🇦"
    country.contains("China", true) -> "🇨🇳"
    country.contains("Korea", true) -> "🇰🇷"
    country.contains("Russia", true) -> "🇷🇺"
    country.contains("Brazil", true) -> "🇧🇷"
    country.contains("South Africa", true) -> "🇿🇦"
    country.contains("Italy", true) -> "🇮🇹"
    country.contains("Spain", true) -> "🇪🇸"
    country.contains("Netherlands", true) -> "🇳🇱"
    country.contains("Switzerland", true) -> "🇨🇭"
    country.contains("Thailand", true) -> "🇹🇭"
    country.contains("Indonesia", true) -> "🇮🇩"
    country.contains("New Zealand", true) -> "🇳🇿"
    country.contains("Saudi", true) -> "🇸🇦"
    country.contains("Egypt", true) -> "🇪🇬"
    country.contains("Turkey", true) -> "🇹🇷"
    country.contains("Mexico", true) -> "🇲🇽"
    country.contains("Argentina", true) -> "🇦🇷"
    country.contains("Malaysia", true) -> "🇲🇾"
    else -> "🌍"
}

private fun isDaytimeInZone(timeZoneId: String, nowMillis: Long): Boolean {
    val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply { timeInMillis = nowMillis }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    return hour in 6..17
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldClockScreen(
    clocks: List<WorldClockEntity>,
    favoriteClockIds: Set<Int> = emptySet(),
    use24HourClock: Boolean = false,
    onToggleFavorite: (Int) -> Unit = {},
    onToggle24Hour: (Boolean) -> Unit = {},
    onAddCity: (String, String, String) -> Unit,
    onDeleteCity: (Int) -> Unit,
    onBack: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showAnalogFace by remember { mutableStateOf(false) }
    var showDiffCalculator by remember { mutableStateOf(false) }
    var compareFromZone by remember { mutableStateOf("Asia/Kolkata") }
    var compareToZone by remember { mutableStateOf("Europe/London") }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val localTzName = remember { TimeUtils.INDIA_TIME_ZONE.id }
    val localDisplay = remember(nowMillis, use24HourClock) { TimeUtils.worldClockInfo(localTzName, nowMillis, use24HourClock) }
    val localIsDay = remember(nowMillis) { isDaytimeInZone(localTzName, nowMillis) }
    val sortedClocks = remember(clocks, favoriteClockIds) {
        clocks.sortedByDescending { it.id in favoriteClockIds }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "World Clock",
            subtitle = "${clocks.size} saved global time zones",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showAnalogFace = !showAnalogFace }) {
                    Icon(
                        Icons.Rounded.AccessTime,
                        contentDescription = "Toggle analog clock",
                        tint = if (showAnalogFace) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = { onToggle24Hour(!use24HourClock) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(end = 6.dp).minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = if (use24HourClock) "24H" else "12H",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(onClick = { showAddSheet = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add city", tint = Color.White)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Local Reference Time Hero Card (Digital + Optional Analog Face)
            item {
                GradientHeroCard(
                    colors = if (localIsDay) taskFlowHeroGradient()
                    else listOf(Color(0xFF7C8AF2), Color(0xFFA78BFA), Color(0xFFF472B6))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(22.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(color = Color.White.copy(alpha = 0.16f), shape = CircleShape) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (localIsDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                        contentDescription = null,
                                        tint = if (localIsDay) Color(0xFFFDE68A) else Color(0xFFC7D2FE),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("India Standard Time", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = localDisplay.timeText,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 36.sp,
                                color = Color.White
                            )
                            Text(
                                text = "${localDisplay.dateText} • $localTzName",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        if (showAnalogFace) {
                            AnalogClockFace(
                                timeZoneId = localTzName,
                                nowMillis = nowMillis,
                                modifier = Modifier.size(96.dp)
                            )
                        }
                    }
                }
            }

            // Time Difference Calculator Card
            item {
                val allZoneOptions = remember(clocks) {
                    (listOf("New Delhi" to "Asia/Kolkata") +
                        clocks.map { it.city to it.timeZoneId } +
                        WorldCityCatalog.cities.map { it.city to it.timeZoneId }).distinctBy { it.second }
                }
                val fromLabel = allZoneOptions.firstOrNull { it.second == compareFromZone }?.first ?: compareFromZone
                val toLabel = allZoneOptions.firstOrNull { it.second == compareToZone }?.first ?: compareToZone
                val diffText = remember(compareFromZone, compareToZone, nowMillis) {
                    BrahmastraAnalytics.timeDifferenceBetweenZones(compareFromZone, compareToZone, nowMillis)
                }
                val fromTime = TimeUtils.worldClockInfo(compareFromZone, nowMillis, use24HourClock).timeText
                val toTime = TimeUtils.worldClockInfo(compareToZone, nowMillis, use24HourClock).timeText

                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Time Difference Calculator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { showDiffCalculator = !showDiffCalculator }) {
                                Text(if (showDiffCalculator) "Done" else "Change")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(fromLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(fromTime, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            }
                            AccentBadge(diffText, ElectricBlue)
                            Column(horizontalAlignment = Alignment.End) {
                                Text(toLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(toTime, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        if (showDiffCalculator) {
                            val quickZones = listOf(
                                "IST" to "Asia/Kolkata",
                                "London" to "Europe/London",
                                "Dubai" to "Asia/Dubai",
                                "Singapore" to "Asia/Singapore",
                                "Tokyo" to "Asia/Tokyo",
                                "NYC" to "America/New_York",
                                "Sydney" to "Australia/Sydney"
                            )
                            Text("From:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                            ) {
                                quickZones.forEach { (lbl, tz) ->
                                    FilterChip(
                                        selected = compareFromZone == tz,
                                        onClick = { compareFromZone = tz },
                                        label = { Text(lbl, fontSize = 11.sp) }
                                    )
                                }
                            }
                            Text("To:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                            ) {
                                quickZones.forEach { (lbl, tz) ->
                                    FilterChip(
                                        selected = compareToZone == tz,
                                        onClick = { compareToZone = tz },
                                        label = { Text(lbl, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (clocks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Public,
                        title = "No cities saved",
                        subtitle = "Add cities around the world to compare local times, flags, and day/night status.",
                        buttonLabel = "Add City",
                        onButtonClick = { showAddSheet = true }
                    )
                }
            } else {
                items(sortedClocks, key = { it.id }) { item ->
                    val info = TimeUtils.worldClockInfo(item.timeZoneId, nowMillis, use24HourClock)
                    val isDay = isDaytimeInZone(item.timeZoneId, nowMillis)
                    val isFav = item.id in favoriteClockIds
                    val flag = remember(item.country) { countryFlagEmoji(item.country) }
                    val accentColors = if (isDay) listOf(Color(0xFFF59E0B), Color(0xFFFBBF24))
                    else listOf(LavenderAccent, Color(0xFFA78BFA))

                    StyledCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isFav) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.linearGradient(accentColors.map { it.copy(alpha = 0.16f) })),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = flag, fontSize = 24.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.city, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                        contentDescription = if (isDay) "Daytime" else "Nighttime",
                                        tint = if (isDay) WarningAmber else IndigoAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(item.country, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AccentBadge(info.dayDifferenceLabel, MaterialTheme.colorScheme.primary)
                                    AccentBadge(info.offsetLabel, if (isDay) WarningAmber else IndigoAccent)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    info.timeText,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(info.dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = { onToggleFavorite(item.id) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = if (isFav) "Remove favorite" else "Favorite city",
                                        tint = if (isFav) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteCity(item.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove city", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        var search by remember { mutableStateOf("") }
        val existingSet = clocks.map { "${it.city}|${it.timeZoneId}" }.toSet()
        val options = WorldCityCatalog.cities.filter {
            "${it.city}|${it.timeZoneId}" !in existingSet &&
                (search.isBlank() || it.city.contains(search, true) || it.country.contains(search, true))
        }
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Text("Add World City", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Compare local times and daylight across the globe", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search city or country") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(options) { opt ->
                        val info = TimeUtils.worldClockInfo(opt.timeZoneId, nowMillis)
                        val isDay = isDaytimeInZone(opt.timeZoneId, nowMillis)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onAddCity(opt.city, opt.country, opt.timeZoneId)
                                    showAddSheet = false
                                }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(countryFlagEmoji(opt.country), fontSize = 22.sp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(opt.city, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(opt.country, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                    contentDescription = null,
                                    tint = if (isDay) WarningAmber else IndigoAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(info.timeText, fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalogClockFace(
    timeZoneId: String,
    nowMillis: Long,
    modifier: Modifier = Modifier
) {
    val cal = remember(timeZoneId, nowMillis) {
        Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply { timeInMillis = nowMillis }
    }
    val hour = cal.get(Calendar.HOUR)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(color = Color.White.copy(alpha = 0.16f), radius = radius, center = center)
        drawCircle(color = Color.White.copy(alpha = 0.55f), radius = radius, center = center, style = Stroke(2.dp.toPx()))

        for (i in 0 until 12) {
            val ang = (i * 30.0 - 90.0) * (PI / 180.0)
            val rIn = radius * 0.80f
            val rOut = radius * 0.92f
            drawLine(
                color = Color.White.copy(alpha = 0.8f),
                start = Offset(center.x + (rIn * cos(ang)).toFloat(), center.y + (rIn * sin(ang)).toFloat()),
                end = Offset(center.x + (rOut * cos(ang)).toFloat(), center.y + (rOut * sin(ang)).toFloat()),
                strokeWidth = if (i % 3 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val hourAngle = ((hour + minute / 60.0) * 30.0 - 90.0) * (PI / 180.0)
        val minAngle = ((minute + second / 60.0) * 6.0 - 90.0) * (PI / 180.0)
        val secAngle = (second * 6.0 - 90.0) * (PI / 180.0)

        drawLine(
            color = Color.White,
            start = center,
            end = Offset(center.x + (radius * 0.48f * cos(hourAngle)).toFloat(), center.y + (radius * 0.48f * sin(hourAngle)).toFloat()),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = center,
            end = Offset(center.x + (radius * 0.70f * cos(minAngle)).toFloat(), center.y + (radius * 0.70f * sin(minAngle)).toFloat()),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFDE68A),
            start = center,
            end = Offset(center.x + (radius * 0.78f * cos(secAngle)).toFloat(), center.y + (radius * 0.78f * sin(secAngle)).toFloat()),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = center)
    }
}
