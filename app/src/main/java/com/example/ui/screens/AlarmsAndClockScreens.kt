package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AlarmEntity
import com.example.data.local.WorldClockEntity
import com.example.data.weather.WorldCityCatalog
import com.example.ui.components.AlarmEditorSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.MonoFontFamily
import com.example.util.TimeUtils
import kotlinx.coroutines.delay

@Composable
fun AlarmsScreen(
    alarms: List<AlarmEntity>,
    onSave: (AlarmEntity) -> Unit,
    onToggle: (AlarmEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    var editing by remember { mutableStateOf<AlarmEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val needsExactAlarmPermission = remember(context) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val am = context.getSystemService(android.content.Context.ALARM_SERVICE) as? android.app.AlarmManager
            am != null && !am.canScheduleExactAlarms()
        } else false
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Alarm Clock",
            subtitle = "${alarms.count { it.isEnabled }} active alarms",
            onBack = onBack,
            actions = {
                IconButton(onClick = { editing = null; showEditor = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add alarm", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (needsExactAlarmPermission) {
                item {
                    StyledCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Exact Alarm permission needed",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                "Allow Alarms & Reminders in system settings so your alarms ring at the exact minute even when the screen is locked.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            androidx.compose.material3.Button(
                                onClick = {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                        val intent = android.content.Intent(
                                            android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                                        ).apply {
                                            data = android.net.Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(intent)
                                    }
                                }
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
                        subtitle = "Create custom repeating alarms with sound, snooze, and vibration.",
                        buttonLabel = "Add Alarm",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val soundLabel = remember(alarm.soundKey) {
                        com.example.notifications.CustomRingtoneHelper.labelFor(ctx, alarm.soundKey)
                    }
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = TimeUtils.formatTime12h(alarm.hour, alarm.minute),
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = if (alarm.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(alarm.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${TimeUtils.formatRepeatDaysSummary(alarm.repeatDaysCsv)} • Snooze ${alarm.snoozeMinutes}m • $soundLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = alarm.isEnabled, onCheckedChange = { onToggle(alarm) })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { editing = alarm; showEditor = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit alarm")
                                }
                                IconButton(onClick = { onDelete(alarm.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete alarm", tint = MaterialTheme.colorScheme.error)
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
            onDismiss = { showEditor = false },
            onSave = {
                onSave(it)
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldClockScreen(
    clocks: List<WorldClockEntity>,
    onAddCity: (String, String, String) -> Unit,
    onDeleteCity: (Int) -> Unit,
    onBack: () -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(10_000L)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "World Clock",
            subtitle = "Accurate local times & day differences",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showAddSheet = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add city", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (clocks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Public,
                        title = "No cities saved",
                        subtitle = "Add cities around the world to compare local times and dates.",
                        buttonLabel = "Add City",
                        onButtonClick = { showAddSheet = true }
                    )
                }
            } else {
                items(clocks, key = { it.id }) { item ->
                    val info = TimeUtils.worldClockInfo(item.timeZoneId, nowMillis)
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.city, style = MaterialTheme.typography.titleLarge)
                                Text(item.country, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "${info.dayDifferenceLabel} • ${info.offsetLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    info.timeText,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(info.dateText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteCity(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove city", tint = MaterialTheme.colorScheme.error)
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
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Text("Add City", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search city or country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(options) { opt ->
                        val info = TimeUtils.worldClockInfo(opt.timeZoneId, nowMillis)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAddCity(opt.city, opt.country, opt.timeZoneId)
                                    showAddSheet = false
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(opt.city, style = MaterialTheme.typography.titleMedium)
                                Text(opt.country, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(info.timeText, fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
