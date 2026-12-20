package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.cloud.SyncBannerState
import com.example.data.cloud.SyncStatus
import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserPreferences
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.weatherIconForCode
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils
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
    val tint: Color
)

val ALL_TASKFLOW_TOOLS = listOf(
    ToolShortcut("alarm", "Alarm", "Smart wake-ups", TaskFlowRoutes.ALARMS, Icons.Rounded.Alarm, Color(0xFF1D4ED8)),
    ToolShortcut("timer", "Timer", "Custom countdown", TaskFlowRoutes.TIMER_STOPWATCH, Icons.Rounded.Timer, Color(0xFF0EA5E9)),
    ToolShortcut("stopwatch", "Stopwatch", "Lap recording", TaskFlowRoutes.STOPWATCH, Icons.Rounded.AvTimer, Color(0xFF0284C7)),
    ToolShortcut("world_clock", "World Clock", "Global zones", TaskFlowRoutes.WORLD_CLOCK, Icons.Rounded.Public, Color(0xFF4F46E5)),
    ToolShortcut("calendar", "Calendar", "Events & dates", TaskFlowRoutes.CALENDAR, Icons.Rounded.CalendarMonth, Color(0xFF2563EB)),
    ToolShortcut("weather", "Weather", "All Indian states", TaskFlowRoutes.WEATHER, Icons.Rounded.Cloud, Color(0xFF06B6D4)),
    ToolShortcut("notes", "Notes", "Rich notebooks", TaskFlowRoutes.NOTES, Icons.Rounded.EditNote, Color(0xFF7C3AED)),
    ToolShortcut("tasks", "Tasks", "Daily to-dos", TaskFlowRoutes.TASKS, Icons.Rounded.TaskAlt, Color(0xFF10B981)),
    ToolShortcut("habits", "Habits", "Streaks & goals", TaskFlowRoutes.HABITS, Icons.Rounded.TrackChanges, Color(0xFFF59E0B)),
    ToolShortcut("focus", "Focus Mode", "Deep work timer", TaskFlowRoutes.FOCUS, Icons.Rounded.SelfImprovement, Color(0xFF0F766E))
)

private data class HomeFunctionTile(
    val id: String,
    val label: String,
    val route: String,
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color,
    val badgeText: String? = null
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
    onQuickAddReminder: () -> Unit,
    onQuickAddTask: () -> Unit,
    syncState: SyncBannerState = SyncBannerState(),
    alarms: List<AlarmEntity> = emptyList()
) {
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

    val activeAlarmsCount = remember(alarms) { alarms.count { it.isEnabled } }
    val pendingRemindersCount = remember(reminders) { reminders.count { !it.isCompleted } }
    val pendingTasksCount = remember(tasks) { tasks.count { !it.isCompleted } }
    val todayKey = remember(nowMillis) { TimeUtils.formatDateKey(nowMillis) }
    val todayEventsCount = remember(events, todayKey) { events.count { it.dateKey == todayKey } }

    val totalItems = tasks.size + reminders.size
    val doneItems = tasks.count { it.isCompleted } + reminders.count { it.isCompleted }
    val progressRatio = if (totalItems == 0) 0f else doneItems.toFloat() / totalItems.toFloat()

    val tiles = remember(pendingRemindersCount, pendingTasksCount, activeAlarmsCount, todayEventsCount) {
        listOf(
            HomeFunctionTile("reminders", "Reminders", TaskFlowRoutes.REMINDERS, Icons.Rounded.NotificationsActive, Color(0xFF1D4ED8), Color(0xFF38BDF8), pendingRemindersCount.takeIf { it > 0 }?.toString()),
            HomeFunctionTile("tasks", "Tasks", TaskFlowRoutes.TASKS, Icons.Rounded.TaskAlt, Color(0xFF047857), Color(0xFF34D399), pendingTasksCount.takeIf { it > 0 }?.toString()),
            HomeFunctionTile("alarms", "Alarms", TaskFlowRoutes.ALARMS, Icons.Rounded.Alarm, Color(0xFF2563EB), Color(0xFF60A5FA), activeAlarmsCount.takeIf { it > 0 }?.toString()),
            HomeFunctionTile("calendar", "Calendar", TaskFlowRoutes.CALENDAR, Icons.Rounded.CalendarMonth, Color(0xFF4338CA), Color(0xFF818CF8), todayEventsCount.takeIf { it > 0 }?.toString()),
            HomeFunctionTile("notes", "Notes", TaskFlowRoutes.NOTES, Icons.Rounded.EditNote, Color(0xFF6D28D9), Color(0xFFC084FC)),
            HomeFunctionTile("assistant", "Assistant", TaskFlowRoutes.ASSISTANT, Icons.Rounded.AutoAwesome, Color(0xFF0F2557), Color(0xFF3B82F6)),
            HomeFunctionTile("timer", "Timer", TaskFlowRoutes.TIMER_STOPWATCH, Icons.Rounded.Timer, Color(0xFF0284C7), Color(0xFF22D3EE)),
            HomeFunctionTile("stopwatch", "Stopwatch", TaskFlowRoutes.STOPWATCH, Icons.Rounded.AvTimer, Color(0xFF0369A1), Color(0xFF38BDF8)),
            HomeFunctionTile("world_clock", "World Clock", TaskFlowRoutes.WORLD_CLOCK, Icons.Rounded.Public, Color(0xFF4F46E5), Color(0xFFA78BFA)),
            HomeFunctionTile("habits", "Habits", TaskFlowRoutes.HABITS, Icons.Rounded.TrackChanges, Color(0xFFD97706), Color(0xFFFBBF24)),
            HomeFunctionTile("focus", "Focus", TaskFlowRoutes.FOCUS, Icons.Rounded.SelfImprovement, Color(0xFF0F766E), Color(0xFF2DD4BF)),
            HomeFunctionTile("weather", "Weather", TaskFlowRoutes.WEATHER, Icons.Rounded.Cloud, Color(0xFF0891B2), Color(0xFF67E8F9)),
            HomeFunctionTile("reports", "Reports", TaskFlowRoutes.REPORTS, Icons.Rounded.BarChart, Color(0xFFBE185D), Color(0xFFF472B6)),
            HomeFunctionTile("search", "Search", TaskFlowRoutes.SEARCH, Icons.Rounded.Search, Color(0xFF334155), Color(0xFF64748B)),
            HomeFunctionTile("recovery", "Recovery", TaskFlowRoutes.RECOVERY_CENTRE, Icons.Rounded.RestoreFromTrash, Color(0xFF0D9488), Color(0xFF5EEAD4))
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Personalized Top Header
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
                        text = prefs.userName.ifBlank { "Welcome back" },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val (syncTint, syncText, syncIcon) = when (syncState.status) {
                        SyncStatus.SYNCED -> Triple(SuccessEmerald, "Synced", Icons.Rounded.CloudDone)
                        SyncStatus.SYNCING -> Triple(ElectricBlue, "Syncing", Icons.Rounded.CloudSync)
                        SyncStatus.OFFLINE_PENDING -> Triple(WarningAmber, "${syncState.pendingCount} pending", Icons.Rounded.CloudOff)
                        SyncStatus.ERROR -> Triple(MaterialTheme.colorScheme.error, "Sync issue", Icons.Rounded.CloudOff)
                    }
                    Surface(
                        onClick = { onNavigate(TaskFlowRoutes.RECOVERY_CENTRE) },
                        shape = CircleShape,
                        color = syncTint.copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, syncTint.copy(alpha = 0.25f)),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_sync_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(syncIcon, contentDescription = "Sync status", tint = syncTint, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(syncText, style = MaterialTheme.typography.labelSmall, color = syncTint, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = { onNavigate(TaskFlowRoutes.ACCOUNT_SETTINGS) },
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
                                Icon(Icons.Rounded.Person, contentDescription = "Account Settings", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // Layered Premium Hero Card: Live Clock + Daily Progress Ring
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(30.dp), ambientColor = RoyalBlue.copy(alpha = 0.28f), spotColor = ElectricBlue.copy(alpha = 0.28f))
                    .clip(RoundedCornerShape(30.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(30.dp))
                    .clickable { onNavigate(TaskFlowRoutes.WORLD_CLOCK) }
                    .testTag("home_live_time_screen")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_dashboard_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    DeepNavy.copy(alpha = 0.92f),
                                    RoyalBlue.copy(alpha = 0.80f),
                                    ElectricBlue.copy(alpha = 0.72f),
                                    SkyBlue.copy(alpha = 0.58f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = TimeUtils.formatFullDate(nowMillis),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = timeText,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 46.sp,
                                    letterSpacing = (-1.5).sp,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Column(
                                    modifier = Modifier.padding(start = 6.dp, bottom = 7.dp),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Text(
                                        text = ":$secondsText",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = amPmText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                        AnimatedProgressRing(
                            progress = progressRatio,
                            size = 78.dp,
                            strokeWidth = 8.dp,
                            activeColor = Color.White,
                            trackColor = Color.White.copy(alpha = 0.22f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(progressRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }

                    // Bottom tappable live status pills
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeStatusPill(
                            icon = Icons.Rounded.Alarm,
                            label = "$activeAlarmsCount Alarms",
                            onClick = { onNavigate(TaskFlowRoutes.ALARMS) }
                        )
                        TimeStatusPill(
                            icon = Icons.Rounded.NotificationsActive,
                            label = "$pendingRemindersCount Alerts",
                            onClick = { onNavigate(TaskFlowRoutes.REMINDERS) }
                        )
                        TimeStatusPill(
                            icon = Icons.Rounded.TaskAlt,
                            label = "$doneItems/$totalItems Goals",
                            onClick = { onNavigate(TaskFlowRoutes.TASKS) }
                        )
                        when (weatherState) {
                            is WeatherUiState.Success -> TimeStatusPill(
                                icon = weatherIconForCode(weatherState.snapshot.weatherCode, weatherState.snapshot.isDay),
                                label = "${weatherState.snapshot.tempC}° ${weatherState.snapshot.cityName.take(10)}",
                                onClick = { onNavigate(TaskFlowRoutes.WEATHER) }
                            )
                            else -> TimeStatusPill(
                                icon = Icons.Rounded.Cloud,
                                label = prefs.selectedWeatherCity.take(10),
                                onClick = { onNavigate(TaskFlowRoutes.WEATHER) }
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Strip (wired to real creation & navigation handlers)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(Icons.Rounded.AddAlert, "New Reminder", ElectricBlue, onQuickAddReminder, "quick_add_reminder_pill")
                QuickActionPill(Icons.Rounded.AddTask, "New Task", SuccessEmerald, onQuickAddTask, "quick_add_task_pill")
                QuickActionPill(Icons.Rounded.AutoAwesome, "Ask AI", Color(0xFF4F46E5), { onNavigate(TaskFlowRoutes.ASSISTANT) }, "quick_ai_pill")
                QuickActionPill(Icons.Rounded.Search, "Search", CyanAccent, { onNavigate(TaskFlowRoutes.SEARCH) }, "quick_search_pill")
            }
        }

        item {
            SectionHeader(
                title = "Workspace Tools",
                actionLabel = "Customize",
                onAction = { onNavigate(TaskFlowRoutes.TOOLS_HUB) }
            )
        }

        // Redesigned 3-column Function Launcher Grid
        val rows = tiles.chunked(3)
        items(rows.size) { rowIndex ->
            val rowItems = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { tile ->
                    HomeFunctionIconCard(
                        tile = tile,
                        onClick = { onNavigate(tile.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TimeStatusPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        shape = CircleShape,
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeFunctionIconCard(
    tile: HomeFunctionTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tileScale"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .scale(scale)
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("home_icon_${tile.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!tile.badgeText.isNullOrBlank()) {
                Surface(
                    color = tile.gradientStart.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = tile.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tile.gradientStart,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(4.dp, RoundedCornerShape(17.dp), ambientColor = tile.gradientStart.copy(alpha = 0.35f), spotColor = tile.gradientStart.copy(alpha = 0.35f))
                        .clip(RoundedCornerShape(17.dp))
                        .background(Brush.linearGradient(listOf(tile.gradientStart, tile.gradientEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.label,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tile.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
