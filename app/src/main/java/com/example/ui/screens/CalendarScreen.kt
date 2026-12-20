package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.local.CalendarEventEntity
import com.example.data.local.ReminderEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EventEditorSheet
import com.example.ui.components.PriorityPill
import com.example.ui.components.StyledCard
import com.example.ui.theme.ElectricBlue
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
    val todayCal = remember { Calendar.getInstance() }
    var viewMode by remember { mutableStateOf("MONTH") } // DAY, WEEK, MONTH
    var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDateKey by remember { mutableStateOf(TimeUtils.todayDateKey()) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val monthCells = remember(displayYear, displayMonth) { TimeUtils.monthGridKeys(displayYear, displayMonth) }
    val weekCells = remember(selectedDateKey) { TimeUtils.weekDateKeys(selectedDateKey) }
    val todayKey = TimeUtils.todayDateKey()

    val eventsForSelected = events.filter { it.dateKey == selectedDateKey }
    val remindersForSelected = reminders.filter { TimeUtils.formatDateKey(it.triggerAtMillis) == selectedDateKey }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Smart Calendar", style = MaterialTheme.typography.headlineMedium)
                    Text(TimeUtils.formatDayLabel(selectedDateKey), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { editingEvent = null; showEditor = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add event", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DAY" to "Daily", "WEEK" to "Weekly", "MONTH" to "Monthly").forEach { (k, label) ->
                    FilterChip(selected = viewMode == k, onClick = { viewMode = k }, label = { Text(label) })
                }
            }
        }

        if (viewMode == "MONTH") {
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                if (displayMonth == 0) { displayMonth = 11; displayYear-- } else displayMonth--
                            }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month") }
                            Text(TimeUtils.formatMonthYear(displayYear, displayMonth), style = MaterialTheme.typography.titleMedium)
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
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (key != null) {
                                            val isSelected = key == selectedDateKey
                                            val isToday = key == todayKey
                                            val hasImportant = events.any { it.dateKey == key && it.isImportant }
                                            val hasAny = events.any { it.dateKey == key } || reminders.any { TimeUtils.formatDateKey(it.triggerAtMillis) == key }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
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
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (hasAny) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                when {
                                                                    isSelected -> Color.White
                                                                    hasImportant -> WarningAmber
                                                                    else -> ElectricBlue
                                                                }
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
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
                            val hasAny = events.any { it.dateKey == key } || reminders.any { TimeUtils.formatDateKey(it.triggerAtMillis) == key }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) ElectricBlue else Color.Transparent)
                                    .clickable { selectedDateKey = key }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(TimeUtils.formatDayLetter(key), style = MaterialTheme.typography.labelSmall, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text(TimeUtils.formatDayNumber(key), style = MaterialTheme.typography.titleMedium, color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Box(Modifier.size(5.dp).clip(CircleShape).background(if (hasAny) (if (isSelected) Color.White else ElectricBlue) else Color.Transparent))
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Schedule • ${eventsForSelected.size} events, ${remindersForSelected.size} reminders",
                style = MaterialTheme.typography.titleMedium
            )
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
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (ev.isImportant) WarningAmber else ElectricBlue)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ev.title, style = MaterialTheme.typography.titleMedium)
                            if (ev.isImportant) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.Star, contentDescription = "Important", tint = WarningAmber, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            "${TimeUtils.formatTime12h(ev.startHour, ev.startMinute)} – ${TimeUtils.formatTime12h(ev.endHour, ev.endMinute)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ev.description.isNotBlank()) {
                            Text(ev.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { editingEvent = ev; showEditor = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit event")
                    }
                    IconButton(onClick = { onDeleteEvent(ev.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        items(remindersForSelected, key = { "rem_${it.id}" }) { r ->
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.title, style = MaterialTheme.typography.titleMedium)
                        Text("Reminder • ${TimeUtils.formatTime12h(r.triggerAtMillis)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PriorityPill(r.priority)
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
