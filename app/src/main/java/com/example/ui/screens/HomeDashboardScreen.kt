package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserPreferences
import com.example.notifications.CustomRingtoneHelper
import com.example.ui.components.AccentBadge
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.PriorityPill
import com.example.ui.components.StyledCard
import com.example.ui.components.weatherIconForCode
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.BlossomPink
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.MintGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TealAccent
import com.example.ui.theme.taskFlowHeroGradient
import com.example.util.TimeUtils
import com.example.viewmodel.FocusState
import com.example.viewmodel.StopwatchState
import com.example.viewmodel.TimerState
import com.example.viewmodel.WeatherUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ToolShortcut(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String,
    val icon: ImageVector,
    val tint: Color,
    val section: String = "Essentials"
)

val ALL_TASKFLOW_TOOLS = listOf(
    ToolShortcut("reminders", "Reminders", "Smart alerts & schedules", TaskFlowRoutes.REMINDERS, Icons.Rounded.NotificationsActive, ElectricBlue, "Daily Essentials"),
    ToolShortcut("tasks", "Tasks", "Daily to-dos & goals", TaskFlowRoutes.TASKS, Icons.Rounded.TaskAlt, MintGreen, "Daily Essentials"),
    ToolShortcut("alarm", "Alarms", "Custom audio wake-ups", TaskFlowRoutes.ALARMS, Icons.Rounded.Alarm, BlossomPink, "Daily Essentials"),
    ToolShortcut("calendar", "Calendar", "Events & dates", TaskFlowRoutes.CALENDAR, Icons.Rounded.CalendarMonth, LavenderAccent, "Daily Essentials"),
    ToolShortcut("notes", "Notes", "Colorful notebooks", TaskFlowRoutes.NOTES, Icons.Rounded.Cloud, SkyBlue, "Daily Essentials"),
    ToolShortcut("timer", "Timer", "Custom countdown", TaskFlowRoutes.TIMER_STOPWATCH, Icons.Rounded.Timer, Color(0xFF0EA5E9), "Time & Focus"),
    ToolShortcut("stopwatch", "Stopwatch", "Lap recording", TaskFlowRoutes.STOPWATCH, Icons.Rounded.AvTimer, TealAccent, "Time & Focus"),
    ToolShortcut("world_clock", "World Clock", "Global time zones", TaskFlowRoutes.WORLD_CLOCK, Icons.Rounded.Alarm, LavenderAccent, "Time & Focus"),
    ToolShortcut("focus", "Focus Mode", "Calm Pomodoro timer", TaskFlowRoutes.FOCUS, Icons.Rounded.SelfImprovement, MintGreen, "Time & Focus"),
    ToolShortcut("meditation", "Meditation", "Calming sounds & breathing", TaskFlowRoutes.MEDITATION, Icons.Rounded.Spa, BlossomPink, "Wellness & Smart"),
    ToolShortcut("weather", "Weather", "Live India forecast", TaskFlowRoutes.WEATHER, Icons.Rounded.Cloud, SkyBlue, "Wellness & Smart"),
    ToolShortcut("habits", "Habits", "Streaks & daily rings", TaskFlowRoutes.HABITS, Icons.Rounded.CheckCircle, Color(0xFFF59E0B), "Wellness & Smart"),
    ToolShortcut("reports", "Reports", "Weekly insights", TaskFlowRoutes.REPORTS, Icons.Rounded.CheckCircle, Color(0xFFEC4899), "Wellness & Smart")
)

@Composable
fun HomeDashboardScreen(
    prefs: UserPreferences,
    reminders: List<ReminderEntity>,
    tasks: List<TaskEntity>,
    events: List<CalendarEventEntity>,
    weatherState: WeatherUiState,
    onNavigate: (String) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    alarms: List<AlarmEntity> = emptyList(),
    onToggleAlarm: (AlarmEntity) -> Unit = {},
    timerState: TimerState = TimerState(),
    stopwatchState: StopwatchState = StopwatchState(),
    focusState: FocusState = FocusState()
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val timeMainFormat = remember { SimpleDateFormat("hh:mm", Locale.getDefault()) }
    val secondsFormat = remember { SimpleDateFormat("ss", Locale.getDefault()) }
    val amPmFormat = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val timeText = remember(nowMillis) { timeMainFormat.format(Date(nowMillis)) }
    val secondsText = remember(nowMillis) { secondsFormat.format(Date(nowMillis)) }
    val amPmText = remember(nowMillis) { amPmFormat.format(Date(nowMillis)).uppercase(Locale.getDefault()) }

    val activeAlarms = remember(alarms) { alarms.filter { it.isEnabled } }
    val pendingReminders = remember(reminders) {
        reminders.filter { !it.isCompleted }.sortedBy { it.triggerAtMillis }.take(4)
    }
    val pendingTasks = remember(tasks) {
        tasks.filter { !it.isCompleted }.take(4)
    }
    val todayKey = remember(nowMillis) { TimeUtils.formatDateKey(nowMillis) }
    val todayEvents = remember(events, todayKey) {
        events.filter { it.dateKey == todayKey }.sortedBy { it.startHour * 60 + it.startMinute }.take(3)
    }

    val hasRunningTimer = timerState.isRunning || (timerState.remainingSeconds > 0L && timerState.remainingSeconds < timerState.totalSeconds)
    val hasRunningStopwatch = stopwatchState.isRunning || stopwatchState.elapsedMillis > 0L
    val hasRunningFocus = focusState.isRunning || (focusState.remainingSeconds > 0L && focusState.remainingSeconds < focusState.selectedMinutes * 60L)

    val nothingActive = activeAlarms.isEmpty() &&
        pendingReminders.isEmpty() &&
        pendingTasks.isEmpty() &&
        todayEvents.isEmpty() &&
        !hasRunningTimer &&
        !hasRunningStopwatch &&
        !hasRunningFocus

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = TimeUtils.greetingForHour(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = prefs.userName.ifBlank { "TaskFlow" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = { onNavigate(TaskFlowRoutes.PROFILE) },
                        modifier = Modifier.testTag("dashboard_account_button")
                    ) {
                        val initial = prefs.userName.trim().firstOrNull()?.uppercase()
                        if (initial != null) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(Icons.Rounded.Person, contentDescription = "Profile", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 1. Live Time Hero Card
        item {
            GradientHeroCard(
                colors = taskFlowHeroGradient(),
                cornerRadius = 30.dp,
                modifier = Modifier
                    .clickable { onNavigate(TaskFlowRoutes.WORLD_CLOCK) }
                    .testTag("home_live_time_screen")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.24f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = TimeUtils.formatFullDate(nowMillis),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeText,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 60.sp,
                            letterSpacing = (-2).sp,
                            color = Color.White,
                            maxLines = 1
                        )
                        Column(
                            modifier = Modifier.padding(start = 8.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = ":$secondsText",
                                fontFamily = MonoFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = amPmText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // 2. Live Weather Card
        item {
            StyledCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_weather_card"),
                onClick = { onNavigate(TaskFlowRoutes.WEATHER) }
            ) {
                when (weatherState) {
                    is WeatherUiState.Success -> {
                        val s = weatherState.snapshot
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface,
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        )
                                    )
                                )
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(SkyBlue.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = weatherIconForCode(s.weatherCode, s.isDay),
                                    contentDescription = s.conditionLabel,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.cityName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = s.conditionLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    WeatherMiniMeta(Icons.Rounded.Thermostat, "Feels ${s.feelsLikeC}°")
                                    WeatherMiniMeta(Icons.Rounded.WaterDrop, "${s.humidityPercent}%")
                                    WeatherMiniMeta(Icons.Rounded.Air, "${s.windKmh} km/h")
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${s.tempC}°C",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open weather",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    is WeatherUiState.Loading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SkyBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Cloud, contentDescription = null, tint = SkyBlue)
                            }
                            Column {
                                Text(prefs.selectedWeatherCity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Loading live weather...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    is WeatherUiState.Error -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(SkyBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Cloud, contentDescription = null, tint = SkyBlue)
                                }
                                Column {
                                    Text(prefs.selectedWeatherCity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Tap to retry weather", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open weather")
                        }
                    }
                }
            }
        }

        // 3. Active Things Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Active Now",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val activeCount = activeAlarms.size + pendingReminders.size + pendingTasks.size +
                    todayEvents.size +
                    (if (hasRunningTimer) 1 else 0) +
                    (if (hasRunningStopwatch) 1 else 0) +
                    (if (hasRunningFocus) 1 else 0)
                if (activeCount > 0) {
                    AccentBadge("$activeCount active", MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Live Timer / Stopwatch / Focus if active
        if (hasRunningTimer) {
            item {
                ActiveLiveSessionCard(
                    title = if (timerState.isRunning) "Timer Running" else "Timer Paused",
                    value = TimeUtils.formatDurationHms(timerState.remainingSeconds),
                    icon = Icons.Rounded.Timer,
                    tint = ElectricBlue,
                    onClick = { onNavigate(TaskFlowRoutes.TIMER_STOPWATCH) }
                )
            }
        }
        if (hasRunningStopwatch) {
            item {
                ActiveLiveSessionCard(
                    title = if (stopwatchState.isRunning) "Stopwatch Recording" else "Stopwatch Paused",
                    value = TimeUtils.formatStopwatchMillis(stopwatchState.elapsedMillis),
                    icon = Icons.Rounded.AvTimer,
                    tint = TealAccent,
                    onClick = { onNavigate(TaskFlowRoutes.STOPWATCH) }
                )
            }
        }
        if (hasRunningFocus) {
            item {
                ActiveLiveSessionCard(
                    title = "Focus • ${focusState.mode}",
                    value = TimeUtils.formatDurationHms(focusState.remainingSeconds),
                    icon = Icons.Rounded.SelfImprovement,
                    tint = MintGreen,
                    onClick = { onNavigate(TaskFlowRoutes.FOCUS) }
                )
            }
        }

        // Active Alarms
        if (activeAlarms.isNotEmpty()) {
            items(activeAlarms, key = { "alarm_${it.id}" }) { alarm ->
                val soundLabel = remember(alarm.soundKey) { CustomRingtoneHelper.labelFor(context, alarm.soundKey) }
                StyledCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(TaskFlowRoutes.ALARMS) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(BlossomPink.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = BlossomPink, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = TimeUtils.formatTime12h(alarm.hour, alarm.minute),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = alarm.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                AccentBadge(soundLabel, BlossomPink, icon = Icons.Rounded.MusicNote)
                            }
                        }
                        Switch(checked = alarm.isEnabled, onCheckedChange = { onToggleAlarm(alarm) })
                    }
                }
            }
        }

        // Pending Reminders
        if (pendingReminders.isNotEmpty()) {
            items(pendingReminders, key = { "rem_${it.id}" }) { reminder ->
                StyledCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(TaskFlowRoutes.REMINDERS) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleReminder(reminder) }) {
                            Icon(
                                imageVector = Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Complete reminder",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reminder.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(13.dp))
                                Text(
                                    text = TimeUtils.formatShortDateTime(reminder.triggerAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        PriorityPill(reminder.priority)
                    }
                }
            }
        }

        // Pending Tasks
        if (pendingTasks.isNotEmpty()) {
            items(pendingTasks, key = { "task_${it.id}" }) { task ->
                StyledCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(TaskFlowRoutes.TASKS) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleTask(task) }) {
                            Icon(
                                imageVector = Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Complete task",
                                tint = MintGreen
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Task • ${task.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        PriorityPill(task.priority)
                    }
                }
            }
        }

        // Today's Calendar Events
        if (todayEvents.isNotEmpty()) {
            items(todayEvents, key = { "evt_${it.id}" }) { event ->
                StyledCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(TaskFlowRoutes.CALENDAR) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(LavenderAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${TimeUtils.formatTime12h(event.startHour, event.startMinute)} – ${TimeUtils.formatTime12h(event.endHour, event.endMinute)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AccentBadge("Today", LavenderAccent)
                    }
                }
            }
        }

        // Calm empty state when nothing is active
        if (nothingActive) {
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(MintGreen.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Spa, contentDescription = null, tint = MintGreen, modifier = Modifier.size(30.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "All calm right now",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "No active alarms, timers, or pending items. Open Apps to launch any feature.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherMiniMeta(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ActiveLiveSessionCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    StyledCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = tint.copy(alpha = 0.4f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tint.copy(alpha = 0.08f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Tap to open", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = tint
            )
        }
    }
}
