package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NoteEditorSheet
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    onSave: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = remember(notes, query, categoryFilter) {
        notes.filter { n ->
            val qOk = query.isBlank() || n.title.contains(query, true) || n.content.contains(query, true)
            val cOk = categoryFilter == "All" || n.category == categoryFilter
            qOk && cOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Notes",
            subtitle = "${notes.size} notes saved",
            onBack = onBack,
            actions = {
                IconButton(onClick = { editing = null; showEditor = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add note", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search notes...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "General", "Work", "Study", "Ideas", "Personal").forEach { cat ->
                        FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.EditNote,
                        title = "No notes yet",
                        subtitle = "Capture ideas, meeting points, or study notes and pin the important ones.",
                        buttonLabel = "New Note",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { note ->
                    StyledCard(modifier = Modifier.fillMaxWidth(), onClick = { editing = note; showEditor = true }) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${note.category} • ${TimeUtils.formatShortDateTime(note.updatedAtMillis)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onTogglePin(note) }) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                                        tint = if (note.isPinned) ElectricBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editing = note; showEditor = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit note")
                                }
                                IconButton(onClick = { onDelete(note.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (note.content.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(note.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        NoteEditorSheet(
            existing = editing,
            onDismiss = { showEditor = false },
            onSave = {
                onSave(it)
                showEditor = false
            }
        )
    }
}

@Composable
fun HabitTrackerScreen(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    onSaveHabit: (HabitEntity) -> Unit,
    onDeleteHabit: (Int) -> Unit,
    onToggleLog: (Int, String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val todayKey = remember { TimeUtils.todayDateKey() }
    val last7Days = remember { TimeUtils.lastNDaysKeys(7) }
    val last30Days = remember { TimeUtils.lastNDaysKeys(30) }

    val doneTodayCount = habits.count { h -> logs.any { it.habitId == h.id && it.dateKey == todayKey && it.completed } }
    val monthlyPossible = (habits.size * 30).coerceAtLeast(1)
    val monthlyDone = logs.count { it.dateKey in last30Days && it.completed }
    val monthlyRate = if (habits.isEmpty()) 0f else monthlyDone.toFloat() / monthlyPossible.toFloat()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Habit Tracker",
            subtitle = "$doneTodayCount / ${habits.size} done today",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add habit", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Monthly Consistency", style = MaterialTheme.typography.titleMedium)
                            Text("${(monthlyRate * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { monthlyRate },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }

            if (habits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.TrackChanges,
                        title = "Start building streaks",
                        subtitle = "Create daily habits like Read 20 mins, Workout, or Drink Water.",
                        buttonLabel = "Add Habit",
                        onButtonClick = { showAddDialog = true }
                    )
                }
            } else {
                items(habits, key = { it.id }) { habit ->
                    val completedKeys = logs.filter { it.habitId == habit.id && it.completed }.map { it.dateKey }.toSet()
                    val doneToday = todayKey in completedKeys
                    val streak = TimeUtils.computeStreak(completedKeys)
                    val weekDone = last7Days.count { it in completedKeys }

                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (doneToday) SuccessEmerald else MaterialTheme.colorScheme.primaryContainer)
                                        .clickable { onToggleLog(habit.id, todayKey, doneToday) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Mark habit complete",
                                        tint = if (doneToday) Color.White else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.name, style = MaterialTheme.typography.titleMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("$streak day streak • $weekDone/7 this week", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                last7Days.forEach { dayKey ->
                                    val done = dayKey in completedKeys
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onToggleLog(habit.id, dayKey, done) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Text(TimeUtils.formatDayLetter(dayKey), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(if (done) ElectricBlue else MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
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

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Daily Habit") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveHabit(HabitEntity(name = name.trim()))
                            showAddDialog = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
