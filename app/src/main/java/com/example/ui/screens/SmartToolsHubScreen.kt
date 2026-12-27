package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.SubScreenTopBar
import com.example.ui.navigation.TaskFlowRoutes

private data class AppLauncherTile(
    val id: String,
    val title: String,
    val route: String,
    val icon: ImageVector,
    val gradStart: Color,
    val gradEnd: Color,
    val badge: String? = null
)

private data class AppSection(
    val heading: String,
    val tiles: List<AppLauncherTile>
)

@Composable
fun AppsHubScreen(
    pendingRemindersCount: Int = 0,
    pendingTasksCount: Int = 0,
    activeAlarmsCount: Int = 0,
    appLockEnabled: Boolean = false,
    onOpenTool: (String) -> Unit,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {}
) {
    val sections = remember(pendingRemindersCount, pendingTasksCount, activeAlarmsCount, appLockEnabled) {
        listOf(
            AppSection(
                heading = "Daily Essentials",
                tiles = listOf(
                    AppLauncherTile("reminders", "Reminders", TaskFlowRoutes.REMINDERS, Icons.Rounded.NotificationsActive, Color(0xFF3B82F6), Color(0xFF7DD3FC), pendingRemindersCount.takeIf { it > 0 }?.toString()),
                    AppLauncherTile("tasks", "Tasks", TaskFlowRoutes.TASKS, Icons.Rounded.TaskAlt, Color(0xFF10B981), Color(0xFF6EE7B7), pendingTasksCount.takeIf { it > 0 }?.toString()),
                    AppLauncherTile("alarms", "Alarms", TaskFlowRoutes.ALARMS, Icons.Rounded.Alarm, Color(0xFFEC4899), Color(0xFFF9A8D4), activeAlarmsCount.takeIf { it > 0 }?.toString()),
                    AppLauncherTile("calendar", "Calendar", TaskFlowRoutes.CALENDAR, Icons.Rounded.CalendarMonth, Color(0xFF7C8AF2), Color(0xFFC4B5FD)),
                    AppLauncherTile("notes", "Notes", TaskFlowRoutes.NOTES, Icons.Rounded.EditNote, Color(0xFF8B5CF6), Color(0xFFD8B4FE)),
                    AppLauncherTile("search", "Search", TaskFlowRoutes.SEARCH, Icons.Rounded.Search, Color(0xFF0EA5E9), Color(0xFF67E8F9))
                )
            ),
            AppSection(
                heading = "Time & Focus",
                tiles = listOf(
                    AppLauncherTile("timer", "Timer", TaskFlowRoutes.TIMER_STOPWATCH, Icons.Rounded.Timer, Color(0xFF0EA5E9), Color(0xFF7DD3FC)),
                    AppLauncherTile("stopwatch", "Stopwatch", TaskFlowRoutes.STOPWATCH, Icons.Rounded.AvTimer, Color(0xFF14B8A6), Color(0xFF5EEAD4)),
                    AppLauncherTile("world_clock", "World Clock", TaskFlowRoutes.WORLD_CLOCK, Icons.Rounded.Public, Color(0xFF6366F1), Color(0xFFA5B4FC)),
                    AppLauncherTile("focus", "Focus", TaskFlowRoutes.FOCUS, Icons.Rounded.SelfImprovement, Color(0xFF22C592), Color(0xFF7DD3FC)),
                    AppLauncherTile("habits", "Habits", TaskFlowRoutes.HABITS, Icons.Rounded.TrackChanges, Color(0xFFF59E0B), Color(0xFFFDE68A)),
                    AppLauncherTile("theme_studio", "Theme Studio", TaskFlowRoutes.THEME_STUDIO, Icons.Rounded.Palette, Color(0xFF7C3AED), Color(0xFF2563EB))
                )
            ),
            AppSection(
                heading = "Wellness & Smart",
                tiles = listOf(
                    AppLauncherTile("meditation", "Meditation", TaskFlowRoutes.MEDITATION, Icons.Rounded.Spa, Color(0xFFEC4899), Color(0xFF6EE7B7)),
                    AppLauncherTile("weather", "Weather", TaskFlowRoutes.WEATHER, Icons.Rounded.Cloud, Color(0xFF38BDF8), Color(0xFFBAE6FD)),
                    AppLauncherTile("assistant", "Task AI", TaskFlowRoutes.ASSISTANT, Icons.Rounded.AutoAwesome, Color(0xFF3B82F6), Color(0xFFA78BFA)),
                    AppLauncherTile("app_lock", "App Lock", TaskFlowRoutes.APP_LOCK, Icons.Rounded.Lock, Color(0xFF059669), Color(0xFF34D399), if (appLockEnabled) "ON" else null),
                    AppLauncherTile("profile", "Profile", TaskFlowRoutes.PROFILE, Icons.Rounded.Person, Color(0xFF14B8A6), Color(0xFF67E8F9))
                )
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (showBackButton) {
            SubScreenTopBar(
                title = "Apps",
                subtitle = "Tap any feature icon to open",
                onBack = onBack
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "All Task Flow tools in one place",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = if (showBackButton) 36.dp else 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            sections.forEach { section ->
                item(key = "header_${section.heading}") {
                    Text(
                        text = section.heading,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }
                val rows = section.tiles.chunked(3)
                items(rows.size, key = { "${section.heading}_row_$it" }) { rowIndex ->
                    val rowItems = rows[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { tile ->
                            PastelAppIconCard(
                                tile = tile,
                                onClick = { onOpenTool(tile.route) },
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
    }
}

@Composable
private fun PastelAppIconCard(
    tile: AppLauncherTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "appTileScale"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .scale(scale)
            .aspectRatio(0.96f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("apps_icon_${tile.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!tile.badge.isNullOrBlank()) {
                Surface(
                    color = tile.gradStart.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = tile.badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tile.gradStart,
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
                        .size(54.dp)
                        .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = tile.gradStart.copy(alpha = 0.30f), spotColor = tile.gradStart.copy(alpha = 0.30f))
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(tile.gradStart, tile.gradEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = Color.White,
                        modifier = Modifier.size(27.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tile.title,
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

// Legacy wrapper kept for safety if anything calls SmartToolsHubScreen
@Composable
fun SmartToolsHubScreen(
    favoriteToolIds: List<String> = emptyList(),
    onToggleFavorite: (String) -> Unit = {},
    onOpenTool: (String) -> Unit,
    onBack: () -> Unit
) {
    AppsHubScreen(
        onOpenTool = onOpenTool,
        showBackButton = true,
        onBack = onBack
    )
}
