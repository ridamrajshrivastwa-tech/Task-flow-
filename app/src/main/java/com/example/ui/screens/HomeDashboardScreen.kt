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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.Add
import com.example.data.local.AlarmEntity
import com.example.data.local.BrahmastraAnalytics
import com.example.data.local.CalendarEventEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserPreferences
import com.example.data.local.WorldClockEntity
import com.example.ui.components.AccentBadge
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.PriorityPill
import com.example.ui.components.StyledCard
import com.example.ui.components.TaskFlowBrandMark
import com.example.ui.components.weatherIconForCode
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.BlossomPink
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LocalRrThemeConfig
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

// 15-item RR REMINDER Feature Grid (NO Recovery, NO Reports)
val ALL_TASKFLOW_TOOLS = listOf(
    ToolShortcut("reminders", "Reminders", "Smart alerts & voice", TaskFlowRoutes.REMINDERS, Icons.Rounded.NotificationsActive, Color(0xFF2563EB), "Essentials"),
    ToolShortcut("tasks", "Tasks", "Daily to-dos & goals", TaskFlowRoutes.TASKS, Icons.Rounded.TaskAlt, Color(0xFF10B981), "Essentials"),
    ToolShortcut("alarm", "Alarms", "Wake-up & vibrate", TaskFlowRoutes.ALARMS, Icons.Rounded.Alarm, Color(0xFFEC4899), "Essentials"),
    ToolShortcut("calendar", "Calendar", "Events & dates", TaskFlowRoutes.CALENDAR, Icons.Rounded.CalendarMonth, Color(0xFF6366F1), "Essentials"),
    ToolShortcut("notes", "Notes", "PIN lock & summary", TaskFlowRoutes.NOTES, Icons.Rounded.EditNote, Color(0xFF7C3AED), "Essentials"),
    ToolShortcut("assistant", "Task AI", "Smart life assistant", TaskFlowRoutes.ASSISTANT, Icons.Rounded.AutoAwesome, Color(0xFF4F46E5), "Smart"),
    ToolShortcut("timer", "Timer", "Custom countdown", TaskFlowRoutes.TIMER_STOPWATCH, Icons.Rounded.Timer, Color(0xFF0EA5E9), "Time & Focus"),
    ToolShortcut("stopwatch", "Stopwatch", "Lap recording", TaskFlowRoutes.STOPWATCH, Icons.Rounded.AvTimer, Color(0xFF14B8A6), "Time & Focus"),
    ToolShortcut("world_clock", "World Clock", "Global time zones", TaskFlowRoutes.WORLD_CLOCK, Icons.Rounded.Public, Color(0xFF6366F1), "Time & Focus"),
    ToolShortcut("habits", "Habits", "Streaks & daily rings", TaskFlowRoutes.HABITS, Icons.Rounded.TrackChanges, Color(0xFFF59E0B), "Wellness"),
    ToolShortcut("focus", "Focus", "Deep focus timer", TaskFlowRoutes.FOCUS, Icons.Rounded.SelfImprovement, Color(0xFF22C592), "Time & Focus"),
    ToolShortcut("weather", "Weather", "GPS & live forecast", TaskFlowRoutes.WEATHER, Icons.Rounded.Cloud, Color(0xFF38BDF8), "Wellness"),
    ToolShortcut("search", "Search", "Find anything fast", TaskFlowRoutes.SEARCH, Icons.Rounded.Search, Color(0xFF0284C7), "Smart"),
    ToolShortcut("meditation", "Meditation", "Tracks & SFX", TaskFlowRoutes.MEDITATION, Icons.Rounded.Spa, Color(0xFFA855F7), "Wellness"),
    ToolShortcut("theme_studio", "Theme Studio", "Colors & My Day", TaskFlowRoutes.THEME_STUDIO, Icons.Rounded.Palette, Color(0xFF7C3AED), "Smart")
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
    focusState: FocusState = FocusState(),
    habits: List<HabitEntity> = emptyList(),
    habitLogs: List<HabitLogEntity> = emptyList(),
    focusSessions: List<FocusSessionEntity> = emptyList(),
    notes: List<NoteEntity> = emptyList(),
    worldClocks: List<WorldClockEntity> = emptyList(),
    onQuickAdd: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val themeCfg = LocalRrThemeConfig.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val use24h = prefs.use24HourClock
    val timeMainFormat = remember(use24h) {
        SimpleDateFormat(if (use24h) "HH:mm" else "hh:mm", Locale.getDefault()).apply {
            timeZone = TimeUtils.INDIA_TIME_ZONE
        }
    }
    val secondsFormat = remember {
        SimpleDateFormat("ss", Locale.getDefault()).apply {
            timeZone = TimeUtils.INDIA_TIME_ZONE
        }
    }
    val amPmFormat = remember {
        SimpleDateFormat("a", Locale.getDefault()).apply {
            timeZone = TimeUtils.INDIA_TIME_ZONE
        }
    }
    val timeText = remember(nowMillis, use24h) { timeMainFormat.format(Date(nowMillis)) }
    val secondsText = remember(nowMillis) { secondsFormat.format(Date(nowMillis)) }
    val amPmText = remember(nowMillis) { amPmFormat.format(Date(nowMillis)).uppercase(Locale.getDefault()) }

    val visibleSections = remember(prefs.myDaySectionsCsv) {
        prefs.myDaySectionsCsv.split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
    }
    fun show(key: String) = visibleSections.isEmpty() || key in visibleSections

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
    val habitsDoneToday = remember(habits, habitLogs, todayKey) {
        habits.count { h -> habitLogs.any { it.habitId == h.id && it.dateKey == todayKey && it.completed } }
    }
    val focusTodayMinutes = remember(focusSessions, todayKey) {
        focusSessions.filter { TimeUtils.formatDateKey(it.completedAtMillis) == todayKey }.sumOf { it.durationMinutes }
    }

    val hasRunningTimer = timerState.isRunning || (timerState.remainingSeconds > 0L && timerState.remainingSeconds < timerState.totalSeconds)
    val hasRunningStopwatch = stopwatchState.isRunning || stopwatchState.elapsedMillis > 0L
    val hasRunningFocus = focusState.isRunning || (focusState.remainingSeconds > 0L && focusState.remainingSeconds < focusState.selectedMinutes * 60L)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .then(
                when {
                    themeCfg.hasImageBackground -> Modifier.background(Color.Transparent)
                    themeCfg.backgroundStyle == "GRADIENT" && !themeCfg.isDark -> Modifier.background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    else -> Modifier.background(MaterialTheme.colorScheme.background)
                }
            )
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded RR REMINDER Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TaskFlowBrandMark(sizeDp = 42)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${TimeUtils.greetingForHour()}${if (prefs.userName.isNotBlank()) ", ${prefs.userName}" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "TASK FLOW",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        Text(
                            text = TimeUtils.formatFullDate(nowMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = { onNavigate(TaskFlowRoutes.SEARCH) },
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Smart Search", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = { onNavigate(TaskFlowRoutes.THEME_STUDIO) },
                            modifier = Modifier.testTag("home_theme_studio_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Theme Studio & Settings", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // My Day Header + Customize Link
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "My Day",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    onClick = { onNavigate(TaskFlowRoutes.THEME_STUDIO) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.height(34.dp).testTag("my_day_customize_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Text("Customize", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // 1. Live Clock Hero Card
        if (show("CLOCK")) {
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
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
                                Text(
                                    text = "Your Smart Life Assistant",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                            Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
                                Text(
                                    text = if (use24h) "IST • 24H" else "IST • 12H",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = timeText,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 58.sp,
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
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                if (!use24h) {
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
            }
        }

        // Quick Shortcuts Row (Focus, Meditation, RR AI)
        if (show("SHORTCUTS")) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MyDayShortcutPill(
                        label = "Focus Room",
                        sub = "${focusTodayMinutes}m today",
                        icon = Icons.Rounded.SelfImprovement,
                        tint = BrandBlue,
                        onClick = { onNavigate(TaskFlowRoutes.FOCUS) },
                        modifier = Modifier.weight(1f).testTag("shortcut_focus")
                    )
                    MyDayShortcutPill(
                        label = "Meditation",
                        sub = "Breathing",
                        icon = Icons.Rounded.Spa,
                        tint = BrandPurple,
                        onClick = { onNavigate(TaskFlowRoutes.MEDITATION) },
                        modifier = Modifier.weight(1f).testTag("shortcut_meditation")
                    )
                    MyDayShortcutPill(
                        label = "Task AI",
                        sub = "Ask anything",
                        icon = Icons.Rounded.AutoAwesome,
                        tint = BrandCyan,
                        onClick = { onNavigate(TaskFlowRoutes.ASSISTANT) },
                        modifier = Modifier.weight(1f).testTag("shortcut_ai")
                    )
                }
            }
        }

        // 2. Live Weather Card
        if (show("WEATHER")) {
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
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(SkyBlue.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = weatherIconForCode(s.weatherCode, s.isDay),
                                        contentDescription = s.conditionLabel,
                                        tint = ElectricBlue,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.cityName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(s.conditionLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(5.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        WeatherMiniMeta(Icons.Rounded.Thermostat, "Feels ${s.feelsLikeC}°")
                                        WeatherMiniMeta(Icons.Rounded.WaterDrop, "${s.humidityPercent}%")
                                        WeatherMiniMeta(Icons.Rounded.Air, "${s.windKmh} km/h")
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${s.tempC}°C", fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open weather", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        is WeatherUiState.Loading -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Cloud, contentDescription = null, tint = SkyBlue)
                                Text("Loading weather for ${prefs.selectedWeatherCity}...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is WeatherUiState.Error -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Icon(Icons.Rounded.Cloud, contentDescription = null, tint = SkyBlue)
                                    Text("${prefs.selectedWeatherCity} • Tap to retry weather", style = MaterialTheme.typography.bodyMedium)
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open weather")
                            }
                        }
                    }
                }
            }
        }

        // Daily Productivity Score Ring & Quick-Add Chips
        item {
            val score = remember(tasks, reminders, habitsDoneToday, habits.size, focusTodayMinutes, prefs.dailyFocusTargetMinutes) {
                BrahmastraAnalytics.computeProductivityScore(
                    tasksCompleted = tasks.count { it.isCompleted },
                    tasksTotal = tasks.size,
                    remindersCompleted = reminders.count { it.isCompleted },
                    remindersTotal = reminders.size,
                    habitsDoneToday = habitsDoneToday,
                    habitsTotal = habits.size,
                    focusMinutesToday = focusTodayMinutes,
                    focusTargetMinutes = prefs.dailyFocusTargetMinutes
                )
            }
            val scoreTint = when {
                score >= 75 -> MintGreen
                score >= 40 -> ElectricBlue
                else -> BrandPurple
            }
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnimatedProgressRing(
                            progress = (score / 100f).coerceIn(0f, 1f),
                            size = 64.dp,
                            strokeWidth = 7.dp,
                            activeColor = scoreTint,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text("$score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scoreTint)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Daily Productivity Score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${tasks.count { it.isCompleted }}/${tasks.size} tasks • ${reminders.count { it.isCompleted }}/${reminders.size} reminders • ${focusTodayMinutes}m focus",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("TASK", "Task", MintGreen),
                            Triple("NOTE", "Note", BrandPurple),
                            Triple("ALARM", "Alarm", BlossomPink),
                            Triple("REMINDER", "Reminder", ElectricBlue),
                            Triple("HABIT", "Habit", Color(0xFFF59E0B))
                        ).forEach { (key, label, color) ->
                            Surface(
                                onClick = {
                                    if (key == "HABIT") onNavigate(TaskFlowRoutes.HABITS)
                                    else if (onQuickAdd != null) onQuickAdd(key)
                                    else onNavigate(
                                        when (key) {
                                            "TASK" -> TaskFlowRoutes.TASKS
                                            "NOTE" -> TaskFlowRoutes.NOTES
                                            "ALARM" -> TaskFlowRoutes.ALARMS
                                            else -> TaskFlowRoutes.REMINDERS
                                        }
                                    )
                                },
                                shape = CircleShape,
                                color = color.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = color)
                                }
                            }
                        }
                    }
                }
            }
        }

        // World Clock Preview Strip
        if (worldClocks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    worldClocks.take(5).forEach { clock ->
                        val info = TimeUtils.worldClockInfo(clock.timeZoneId, nowMillis, use24h)
                        StyledCard(onClick = { onNavigate(TaskFlowRoutes.WORLD_CLOCK) }) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(clock.city, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(info.timeText, fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(info.offsetLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Habit Progress Ring Card
        if (show("HABITS") && habits.isNotEmpty()) {
            item {
                val ratio = habitsDoneToday.toFloat() / habits.size.coerceAtLeast(1).toFloat()
                StyledCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigate(TaskFlowRoutes.HABITS) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedProgressRing(
                            progress = ratio,
                            size = 56.dp,
                            strokeWidth = 6.dp,
                            activeColor = MintGreen,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                "${(ratio * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Today's Habits", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("$habitsDoneToday of ${habits.size} completed today", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Open Habits", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Active live sessions (Timer / Stopwatch / Focus)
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

        // Upcoming Alarms
        if (show("ALARMS") && activeAlarms.isNotEmpty()) {
            items(activeAlarms.take(3), key = { "alarm_${it.id}" }) { alarm ->
                StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.ALARMS) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(BlossomPink.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = BlossomPink, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = TimeUtils.formatTime(alarm.hour, alarm.minute, use24h),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(alarm.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Switch(checked = alarm.isEnabled, onCheckedChange = { onToggleAlarm(alarm) })
                    }
                }
            }
        }

        // Today's Reminders
        if (show("REMINDERS") && pendingReminders.isNotEmpty()) {
            items(pendingReminders, key = { "rem_${it.id}" }) { reminder ->
                StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.REMINDERS) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleReminder(reminder) }) {
                            Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = "Complete reminder", tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reminder.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(TimeUtils.formatShortDateTime(reminder.triggerAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PriorityPill(reminder.priority)
                    }
                }
            }
        }

        // Pending Tasks
        if (show("TASKS") && pendingTasks.isNotEmpty()) {
            items(pendingTasks, key = { "task_${it.id}" }) { task ->
                StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.TASKS) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleTask(task) }) {
                            Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = "Complete task", tint = MintGreen)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Task • ${task.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PriorityPill(task.priority)
                    }
                }
            }
        }

        // Calendar Events
        if (show("EVENTS") && todayEvents.isNotEmpty()) {
            items(todayEvents, key = { "evt_${it.id}" }) { event ->
                StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.CALENDAR) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(LavenderAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${TimeUtils.formatTime(event.startHour, event.startMinute, use24h)} – ${TimeUtils.formatTime(event.endHour, event.endMinute, use24h)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AccentBadge("Today", LavenderAccent)
                    }
                }
            }
        }

        // Recent Notes Preview Card
        if (notes.isNotEmpty()) {
            item {
                val recentNotes = remember(notes) { notes.sortedByDescending { it.updatedAtMillis }.take(2) }
                StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(TaskFlowRoutes.NOTES) }) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = BrandPurple, modifier = Modifier.size(20.dp))
                                Text("Recent Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text("View all", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                        recentNotes.forEach { n ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    n.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                AccentBadge(n.category, BrandPurple)
                            }
                        }
                    }
                }
            }
        }

        // 15-Item All Features Grid
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All Features",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                AccentBadge("${ALL_TASKFLOW_TOOLS.size} tools", MaterialTheme.colorScheme.primary)
            }
        }

        val gridRows = ALL_TASKFLOW_TOOLS.chunked(3)
        items(gridRows.size, key = { "grid_row_$it" }) { idx ->
            val rowItems = gridRows[idx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { tool ->
                    FeatureGridTile(
                        tool = tool,
                        softIcon = themeCfg.iconStyle == "SOFT",
                        onClick = { onNavigate(tool.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun MyDayShortcutPill(
    label: String,
    sub: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    StyledCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FeatureGridTile(
    tool: ToolShortcut,
    softIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    StyledCard(
        modifier = modifier.testTag("home_feature_${tool.id}"),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        if (softIcon) Brush.linearGradient(listOf(tool.tint.copy(alpha = 0.16f), tool.tint.copy(alpha = 0.08f)))
                        else Brush.linearGradient(listOf(tool.tint, tool.tint.copy(alpha = 0.72f)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.title,
                    tint = if (softIcon) tool.tint else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = tool.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WeatherMiniMeta(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    StyledCard(modifier = Modifier.fillMaxWidth(), borderColor = tint.copy(alpha = 0.4f), onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tint.copy(alpha = 0.08f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Tap to open", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, color = tint)
        }
    }
}
