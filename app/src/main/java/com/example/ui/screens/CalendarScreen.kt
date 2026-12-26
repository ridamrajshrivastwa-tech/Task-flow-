package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarEventEntity
import com.example.data.local.ReminderEntity
import com.example.ui.components.AccentBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EventEditorSheet
import com.example.ui.components.PriorityPill
import com.example.ui.components.StyledCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TealAccent
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils
import java.util.Calendar

@Composable
fun CalendarScreen(
    events: List<CalendarEventEntity>,
    reminders: List<ReminderEntity>,
    onSaveEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (Int) -> Unit
) {
    val todayCal = remember { Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE) }
    var viewMode by remember { mutableStateOf("MONTH") } // DAY, WEEK, MONTH
    var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateKey by remember { mutableStateOf(TimeUtils.todayDateKey()) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val monthCells = remember(displayYear, displayMonth) { TimeUtils.monthGridKeys(displayYear, displayMonth) }
    val weekCells = remember(selectedDateKey) { TimeUtils.weekDateKeys(selectedDateKey) }
    val todayKey = remember { TimeUtils.todayDateKey() }

    val eventsForSelected = remember(events, selectedDateKey) {
        events.filter { it.dateKey == selectedDateKey }.sortedBy { it.startHour * 60 + it.startMinute }
    }
    val remindersForSelected = remember(reminders, selectedDateKey) {
        reminders.filter { TimeUtils.formatDateKey(it.triggerAtMillis) == selectedDateKey }.sortedBy { it.triggerAtMillis }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 114.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Calendar Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Smart Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        TimeUtils.formatDayLabel(selectedDateKey),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = {
                            selectedDateKey = todayKey
                            displayYear = todayCal.get(Calendar.YEAR)
                            displayMonth = todayCal.get(Calendar.MONTH)
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Today, contentDescription = "Jump to today", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Today", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        IconButton(onClick = { editingEvent = null; showEditor = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add event", tint = Color.White)
                        }
                    }
                }
            }
        }

        // Smooth Segmented Mode Switcher
        item {
            SegmentedPillRow(
                options = listOf("DAY" to "Daily", "WEEK" to "Weekly", "MONTH" to "Monthly"),
                selectedKey = viewMode,
                onSelect = { viewMode = it }
            )
        }

        if (viewMode == "MONTH") {
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                if (displayMonth == 0) { displayMonth = 11; displayYear-- } else displayMonth--
                            }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month") }
                            Text(
                                TimeUtils.formatMonthYear(displayYear, displayMonth),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = {
                                if (displayMonth == 11) { displayMonth = 0; displayYear++ } else displayMonth++
                            }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month") }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                                Text(
                                    text = d,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        monthCells.chunked(7).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                row.forEach { key ->
                                    Box(
                                        modifier = Modifier.weight(1f).height(50.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (key != null) {
                                            val isSelected = key == selectedDateKey
                                            val isToday = key == todayKey
                                            val hasImportant = events.any { it.dateKey == key && it.isImportant }
                                            val hasNormalEvent = events.any { it.dateKey == key && !it.isImportant }
                                            val hasReminder = reminders.any { TimeUtils.formatDateKey(it.triggerAtMillis) == key }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        when {
                                                            isSelected -> ElectricBlue
                                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                                    .clickable { selectedDateKey = key }
                                            ) {
                                                Text(
                                                    text = TimeUtils.formatDayNumber(key),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (hasImportant || hasNormalEvent || hasReminder) {
                                                    Spacer(Modifier.height(2.dp))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        if (hasImportant) {
                                                            DotIndicator(if (isSelected) Color.White else WarningAmber)
                                                        }
                                                        if (hasNormalEvent) {
                                                            DotIndicator(if (isSelected) Color.White else ElectricBlue)
                                                        }
                                                        if (hasReminder) {
                                                            DotIndicator(if (isSelected) Color.White.copy(alpha = 0.85f) else TealAccent)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        // Color Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LegendDot(WarningAmber, "Important")
                            Spacer(Modifier.width(14.dp))
                            LegendDot(ElectricBlue, "Events")
                            Spacer(Modifier.width(14.dp))
                            LegendDot(TealAccent, "Reminders")
                        }
                    }
                }
            }
        } else if (viewMode == "WEEK") {
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        weekCells.forEach { key ->
                            val isSelected = key == selectedDateKey
                            val isToday = key == todayKey
                            val hasImportant = events.any { it.dateKey == key && it.isImportant }
                            val hasEvent = events.any { it.dateKey == key }
                            val hasReminder = reminders.any { TimeUtils.formatDateKey(it.triggerAtMillis) == key }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        when {
                                            isSelected -> ElectricBlue
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { selectedDateKey = key }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(TimeUtils.formatDayLetter(key), style = MaterialTheme.typography.labelSmall, color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text(TimeUtils.formatDayNumber(key), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (hasImportant) DotIndicator(if (isSelected) Color.White else WarningAmber)
                                    if (hasEvent && !hasImportant) DotIndicator(if (isSelected) Color.White else ElectricBlue)
                                    if (hasReminder) DotIndicator(if (isSelected) Color.White else TealAccent)
                                    if (!hasEvent && !hasReminder) Box(Modifier.size(5.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Daily date-navigation bar
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            val cal = TimeUtils.parseDateKey(selectedDateKey)
                            cal.add(Calendar.DAY_OF_YEAR, -1)
                            selectedDateKey = TimeUtils.formatDateKey(cal.timeInMillis)
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                TimeUtils.formatDayLabel(selectedDateKey),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${eventsForSelected.size + remindersForSelected.size} scheduled items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            val cal = TimeUtils.parseDateKey(selectedDateKey)
                            cal.add(Calendar.DAY_OF_YEAR, 1)
                            selectedDateKey = TimeUtils.formatDateKey(cal.timeInMillis)
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Timeline", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccentBadge("${eventsForSelected.size} Events", ElectricBlue)
                    AccentBadge("${remindersForSelected.size} Alerts", TealAccent)
                }
            }
        }

        if (eventsForSelected.isEmpty() && remindersForSelected.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Clear day ahead",
                    subtitle = "Add an event or highlight an important date on ${TimeUtils.formatDayLabel(selectedDateKey)}.",
                    buttonLabel = "Add Event",
                    onButtonClick = { editingEvent = null; showEditor = true }
                )
            }
        }

        items(eventsForSelected, key = { "ev_${it.id}" }) { ev ->
            val accent = if (ev.isImportant) WarningAmber else ElectricBlue
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top
            ) {
                // Time rail column
                Column(
                    modifier = Modifier.width(62.dp).padding(top = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        TimeUtils.formatTime12h(ev.startHour, ev.startMinute).substringBefore(" "),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        TimeUtils.formatTime12h(ev.startHour, ev.startMinute).substringAfter(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                StyledCard(
                    modifier = Modifier.weight(1f),
                    borderColor = if (ev.isImportant) WarningAmber.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                    onClick = { editingEvent = ev; showEditor = true }
                ) {
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(accent))
                        Row(
                            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (ev.isImportant) {
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.Rounded.Star, contentDescription = "Important", tint = WarningAmber, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    "${TimeUtils.formatTime12h(ev.startHour, ev.startMinute)} – ${TimeUtils.formatTime12h(ev.endHour, ev.endMinute)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                if (ev.description.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(ev.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = { editingEvent = ev; showEditor = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit event", modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }

        items(remindersForSelected, key = { "rem_${it.id}" }) { r ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.width(62.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        TimeUtils.formatTime12h(r.triggerAtMillis).substringBefore(" "),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = TealAccent
                    )
                    Text(
                        TimeUtils.formatTime12h(r.triggerAtMillis).substringAfter(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                StyledCard(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = TealAccent.copy(alpha = 0.14f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.25f)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = TealAccent, modifier = Modifier.size(19.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(r.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Reminder • ${r.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PriorityPill(r.priority)
                    }
                }
            }
        }
    }

    if (showEditor) {
        EventEditorSheet(
            existing = editingEvent,
            defaultDateKey = selectedDateKey,
            onDismiss = { showEditor = false },
            onSave = {
                onSaveEvent(it)
                showEditor = false
            }
        )
    }
}

@Composable
private fun DotIndicator(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DotIndicator(color)
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
