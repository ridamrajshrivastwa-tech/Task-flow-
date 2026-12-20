package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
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
import com.example.ui.components.weatherIconForCode
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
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
    ToolShortcut("notes", "Notes", "Quick memos", TaskFlowRoutes.NOTES, Icons.Rounded.EditNote, Color(0xFF6366F1)),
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
    val gradientEnd: Color
)

private val HOME_FUNCTION_TILES = listOf(
    HomeFunctionTile("reminders", "Reminders", TaskFlowRoutes.REMINDERS, Icons.Rounded.NotificationsActive, Color(0xFF2563EB), Color(0xFF38BDF8)),
    HomeFunctionTile("tasks", "Tasks", TaskFlowRoutes.TASKS, Icons.Rounded.TaskAlt, Color(0xFF059669), Color(0xFF34D399)),
    HomeFunctionTile("alarms", "Alarms", TaskFlowRoutes.ALARMS, Icons.Rounded.Alarm, Color(0xFF1D4ED8), Color(0xFF60A5FA)),
    HomeFunctionTile("timer", "Timer", TaskFlowRoutes.TIMER_STOPWATCH, Icons.Rounded.Timer, Color(0xFF0284C7), Color(0xFF22D3EE)),
    HomeFunctionTile("stopwatch", "Stopwatch", TaskFlowRoutes.STOPWATCH, Icons.Rounded.AvTimer, Color(0xFF0369A1), Color(0xFF38BDF8)),
    HomeFunctionTile("calendar", "Calendar", TaskFlowRoutes.CALENDAR, Icons.Rounded.CalendarMonth, Color(0xFF4F46E5), Color(0xFF818CF8)),
    HomeFunctionTile("world_clock", "World Clock", TaskFlowRoutes.WORLD_CLOCK, Icons.Rounded.Public, Color(0xFF6366F1), Color(0xFFA78BFA)),
    HomeFunctionTile("weather", "Weather", TaskFlowRoutes.WEATHER, Icons.Rounded.Cloud, Color(0xFF0891B2), Color(0xFF2DD4BF)),
    HomeFunctionTile("notes", "Notes", TaskFlowRoutes.NOTES, Icons.Rounded.EditNote, Color(0xFF7C3AED), Color(0xFFC084FC)),
    HomeFunctionTile("habits", "Habits", TaskFlowRoutes.HABITS, Icons.Rounded.TrackChanges, Color(0xFFD97706), Color(0xFFFBBF24)),
    HomeFunctionTile("focus", "Focus", TaskFlowRoutes.FOCUS, Icons.Rounded.SelfImprovement, Color(0xFF0F766E), Color(0xFF2DD4BF)),
    HomeFunctionTile("assistant", "Assistant", TaskFlowRoutes.ASSISTANT, Icons.Rounded.AutoAwesome, Color(0xFF1E40AF), Color(0xFF3B82F6)),
    HomeFunctionTile("reports", "Reports", TaskFlowRoutes.REPORTS, Icons.Rounded.BarChart, Color(0xFFDB2777), Color(0xFFF472B6)),
    HomeFunctionTile("search", "Search", TaskFlowRoutes.SEARCH, Icons.Rounded.Search, Color(0xFF475569), Color(0xFF94A3B8)),
    HomeFunctionTile("recovery", "Recovery", TaskFlowRoutes.RECOVERY_CENTRE, Icons.Rounded.RestoreFromTrash, Color(0xFF0D9488), Color(0xFF5EEAD4))
)

/**
 * Minimalist premium Home Screen displaying ONLY the live time screen
 * and clean function icon grid — tapping any icon opens that feature directly.
 */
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

    val timeMainFormat = remember { SimpleDateFormat("hh:mm:ss", Locale.getDefault()) }
    val amPmFormat = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val timeText = remember(nowMillis) { timeMainFormat.format(Date(nowMillis)) }
    val amPmText = remember(nowMillis) { amPmFormat.format(Date(nowMillis)).uppercase(Locale.getDefault()) }

    val activeAlarmsCount = remember(alarms) { alarms.count { it.isEnabled } }
    val pendingRemindersCount = remember(reminders) { reminders.count { !it.isCompleted } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Minimal Header: Greeting + live Cloud Sync pill + Account button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${TimeUtils.greetingForHour()}, ${prefs.userName.ifBlank { "Friend" }}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    val (syncTint, syncText) = when (syncState.status) {
                        SyncStatus.SYNCED -> SuccessEmerald to "Synced"
                        SyncStatus.SYNCING -> ElectricBlue to "Syncing..."
                        SyncStatus.OFFLINE_PENDING -> Color(0xFFD97706) to "${syncState.pendingCount} offline"
                        SyncStatus.ERROR -> MaterialTheme.colorScheme.error to "Sync issue"
                    }
                    Surface(
                        onClick = { onNavigate(TaskFlowRoutes.RECOVERY_CENTRE) },
                        shape = CircleShape,
                        color = syncTint.copy(alpha = 0.12f),
                        modifier = Modifier.testTag("dashboard_sync_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CloudDone,
                                contentDescription = "Cloud sync status",
                                tint = syncTint,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = syncText,
                                style = MaterialTheme.typography.labelSmall,
                                color = syncTint,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = { onNavigate(TaskFlowRoutes.ACCOUNT_SETTINGS) },
                        modifier = Modifier.testTag("dashboard_account_button")
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = "Account Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Premium Live Time Screen Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(30.dp)
                    )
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
                                    DeepNavy.copy(alpha = 0.90f),
                                    RoyalBlue.copy(alpha = 0.78f),
                                    ElectricBlue.copy(alpha = 0.68f),
                                    SkyBlue.copy(alpha = 0.56f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = TimeUtils.formatFullDate(nowMillis),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.95f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = timeText,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 44.sp,
                            letterSpacing = (-1).sp,
                            color = Color.White,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(bottom = 7.dp)
                        ) {
                            Text(
                                text = amPmText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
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
                        when (weatherState) {
                            is WeatherUiState.Success -> TimeStatusPill(
                                icon = weatherIconForCode(weatherState.snapshot.weatherCode, weatherState.snapshot.isDay),
                                label = "${weatherState.snapshot.tempC}° ${weatherState.snapshot.cityName.take(9)}",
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

        // Clean 3-column Function Icons Grid
        val rows = HOME_FUNCTION_TILES.chunked(3)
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
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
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
private fun HomeFunctionIconCard(
    tile: HomeFunctionTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed) 0.94f else 1f, label = "tileScale")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
        modifier = modifier
            .scale(scale)
            .aspectRatio(0.98f)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(24.dp)
            )
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("home_icon_${tile.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(tile.gradientStart, tile.gradientEnd)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.label,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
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
