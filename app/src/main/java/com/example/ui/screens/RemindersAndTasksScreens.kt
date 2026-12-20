package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PriorityPill
import com.example.ui.components.ReminderEditorSheet
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TaskEditorSheet
import com.example.ui.theme.SuccessEmerald
import com.example.util.TimeUtils

@Composable
fun RemindersScreen(
    reminders: List<ReminderEntity>,
    defaultSound: String,
    onSave: (ReminderEntity) -> Unit,
    onToggleComplete: (ReminderEntity) -> Unit,
    onSnooze: (ReminderEntity, Int) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    var tab by remember { mutableStateOf("UPCOMING") } // UPCOMING, HISTORY
    var query by remember { mutableStateOf("") }
    var priorityFilter by remember { mutableStateOf("ALL") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filtered = remember(reminders, tab, query, priorityFilter, categoryFilter) {
        val q = query.trim()
        reminders.filter { r ->
            val tabOk = if (tab == "UPCOMING") !r.isCompleted else r.isCompleted
            val prioOk = priorityFilter == "ALL" || r.priority == priorityFilter
            val catOk = categoryFilter == "ALL" || r.category.equals(categoryFilter, ignoreCase = true)
            val qOk = q.isEmpty() ||
                r.title.contains(q, ignoreCase = true) ||
                r.description.contains(q, ignoreCase = true) ||
                r.category.contains(q, ignoreCase = true)
            tabOk && prioOk && catOk && qOk
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Smart Reminders",
            subtitle = "${reminders.count { !it.isCompleted }} upcoming • ${reminders.count { it.isCompleted }} completed",
            onBack = onBack,
            actions = {
                IconButton(onClick = { editing = null; showEditor = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add reminder", tint = MaterialTheme.colorScheme.primary)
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
                    placeholder = { Text("Search reminders...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = tab == "UPCOMING", onClick = { tab = "UPCOMING" }, label = { Text("Upcoming") })
                    FilterChip(selected = tab == "HISTORY", onClick = { tab = "HISTORY" }, label = { Text("History") })
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "HIGH" to "High", "MEDIUM" to "Medium", "LOW" to "Low").forEach { (k, label) ->
                        FilterChip(selected = priorityFilter == k, onClick = { priorityFilter = k }, label = { Text(label) })
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All Categories", "Personal" to "Personal", "Work" to "Work", "Study" to "Study", "Health" to "Health", "Shopping" to "Shopping", "Bills" to "Bills").forEach { (k, label) ->
                        FilterChip(selected = categoryFilter == k, onClick = { categoryFilter = k }, label = { Text(label) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = if (tab == "UPCOMING") "No upcoming reminders" else "No completed history yet",
                        subtitle = "Create a reminder with custom repeat, priority, and notification sound.",
                        buttonLabel = "Add Reminder",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { r ->
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleComplete(r) }) {
                                    Icon(
                                        imageVector = if (r.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Toggle reminder",
                                        tint = if (r.isCompleted) SuccessEmerald else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = r.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        textDecoration = if (r.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = "${TimeUtils.formatShortDateTime(r.snoozedUntilMillis ?: r.triggerAtMillis)} • ${r.category}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (r.description.isNotBlank()) {
                                        Text(r.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                PriorityPill(r.priority)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (r.recurrence != "NONE") {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 10.dp)) {
                                        Icon(Icons.Rounded.Repeat, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(4.dp))
                                        Text(r.recurrence.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                } else Spacer(Modifier.width(1.dp))
                                Row {
                                    if (!r.isCompleted) {
                                        TextButton(onClick = { onSnooze(r, 10) }) {
                                            Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("10m")
                                        }
                                    }
                                    IconButton(onClick = { editing = r; showEditor = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit reminder", modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDelete(r.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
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
        ReminderEditorSheet(
            existing = editing,
            defaultSound = defaultSound,
            onDismiss = { showEditor = false },
            onSave = {
                onSave(it)
                showEditor = false
            }
        )
    }
}

@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    onSave: (TaskEntity) -> Unit,
    onToggleComplete: (TaskEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") } // ALL, PENDING, DONE
    var editing by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val completedCount = tasks.count { it.isCompleted }
    val progress = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size.toFloat()

    val filtered = remember(tasks, query, filter) {
        tasks.filter { t ->
            val matchesQuery = query.isBlank() || t.title.contains(query, ignoreCase = true) || t.category.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                "PENDING" -> !t.isCompleted
                "DONE" -> t.isCompleted
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Task Manager",
            subtitle = "$completedCount of ${tasks.size} completed",
            onBack = onBack,
            actions = {
                IconButton(onClick = { editing = null; showEditor = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add task", tint = MaterialTheme.colorScheme.primary)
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
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Overall Progress", style = MaterialTheme.typography.titleSmall)
                            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search tasks or categories...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "PENDING" to "Pending", "DONE" to "Completed").forEach { (k, label) ->
                        FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(label) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.TaskAlt,
                        title = "No matching tasks",
                        subtitle = "Add a task with a deadline, priority, and category.",
                        buttonLabel = "Add Task",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { t ->
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleComplete(t) }) {
                                Icon(
                                    imageVector = if (t.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Complete task",
                                    tint = if (t.isCompleted) SuccessEmerald else MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (t.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = buildString {
                                        append(t.category)
                                        t.dueAtMillis?.let { append(" • Due ${TimeUtils.formatShortDate(it)}") }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (t.description.isNotBlank()) {
                                    Text(t.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                PriorityPill(t.priority)
                                Row {
                                    IconButton(onClick = { editing = t; showEditor = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit task", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDelete(t.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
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
        TaskEditorSheet(
            existing = editing,
            onDismiss = { showEditor = false },
            onSave = {
                onSave(it)
                showEditor = false
            }
        )
    }
}
