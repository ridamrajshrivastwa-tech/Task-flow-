package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.NoteEntity
import com.example.ui.components.AccentBadge
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.NoteContentCodec
import com.example.ui.components.NoteEditorSheet
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.taskFlowHeroGradient
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils

private fun noteCategoryPalette(category: String, isDark: Boolean): Pair<Color, Color> {
    val accent = when (category.lowercase()) {
        "work" -> ElectricBlue
        "study" -> IndigoAccent
        "ideas" -> WarningAmber
        "personal" -> TealAccent
        else -> VioletAccent
    }
    val softBg = accent.copy(alpha = 0.08f)
    return accent to softBg
}

private fun summarizeNoteText(title: String, body: String): String {
    val lines = body.lines().map { it.trim().removePrefix("•").removePrefix("☐").removePrefix("#").trim() }
        .filter { it.isNotBlank() }
    if (lines.isEmpty()) return "\"$title\" currently has no text content to summarize."
    val bullets = lines.take(4).joinToString("\n") { "• $it" }
    val wordCount = body.split(Regex("\\s+")).count { it.isNotBlank() }
    return "Key points ($wordCount words):\n\n$bullets"
}

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    privateNotePin: String = "",
    lockedNoteIds: Set<Int> = emptySet(),
    onSetPrivatePin: (String) -> Unit = {},
    onToggleNoteLock: (Int) -> Unit = {},
    onSave: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var summaryNote by remember { mutableStateOf<NoteEntity?>(null) }
    var pinDialogNote by remember { mutableStateOf<NoteEntity?>(null) }
    var pinDialogMode by remember { mutableStateOf("UNLOCK") } // SETUP, UNLOCK, TOGGLE_LOCK
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    val pinnedCount = remember(notes) { notes.count { it.isPinned } }

    val filtered = remember(notes, query, categoryFilter) {
        notes.filter { n ->
            val qOk = query.isBlank() || n.title.contains(query, true) || n.content.contains(query, true)
            val cOk = categoryFilter == "All" || n.category == categoryFilter
            qOk && cOk
        }
    }

    val quickTemplates = remember {
        listOf(
            NoteEntity(title = "Meeting Notes", content = "# Agenda\n• \n\n# Action Items\n☐ ", category = "Work"),
            NoteEntity(title = "Daily Plan", content = "# Top 3 Goals\n☐ \n☐ \n☐ ", category = "Personal"),
            NoteEntity(title = "Study Sheet", content = "# Topic\n\n# Key Points\n• ", category = "Study"),
            NoteEntity(title = "Fresh Idea", content = "# Concept\n\n# Why it matters\n• ", category = "Ideas")
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Notebooks",
            subtitle = "${notes.size} notes • $pinnedCount pinned",
            onBack = onBack,
            actions = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(onClick = { editing = null; showEditor = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add note", tint = Color.White)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search notebooks, headings, lists...") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                // Quick-start template pills
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    quickTemplates.forEach { tmpl ->
                        val (accent, _) = noteCategoryPalette(tmpl.category, isDark)
                        Surface(
                            onClick = { editing = tmpl; showEditor = true },
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(tmpl.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accent)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "General", "Work", "Study", "Ideas", "Personal").forEach { cat ->
                        FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.EditNote,
                        title = "Your notebook is empty",
                        subtitle = "Create rich notes with headings, checklists, templates, and photo attachments.",
                        buttonLabel = "New Note",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { note ->
                    val (accent, softBg) = noteCategoryPalette(note.category, isDark)
                    val isLocked = note.id in lockedNoteIds
                    val images = remember(note.content) { NoteContentCodec.extractImageUris(note.content) }
                    val cleanBody = remember(note.content) { NoteContentCodec.stripImageTags(note.content) }

                    StyledCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (note.isPinned) softBg else MaterialTheme.colorScheme.surface,
                        borderColor = if (note.isPinned) accent.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                        onClick = {
                            if (isLocked && privateNotePin.isNotBlank()) {
                                pinInput = ""
                                pinError = ""
                                pinDialogMode = "UNLOCK"
                                pinDialogNote = note
                            } else {
                                editing = note
                                showEditor = true
                            }
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            Box(modifier = Modifier.width(6.dp).fillMaxHeight().background(accent))
                            Column(modifier = Modifier.weight(1f).padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            note.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            AccentBadge(note.category, accent)
                                            if (note.isPinned) {
                                                AccentBadge("Pinned", accent, icon = Icons.Rounded.PushPin)
                                            }
                                            if (isLocked) {
                                                AccentBadge("Locked", MaterialTheme.colorScheme.primary, icon = Icons.Rounded.Lock)
                                            }
                                            if (!isLocked && images.isNotEmpty()) {
                                                AccentBadge("${images.size}", CyanAccent, icon = Icons.Rounded.Image)
                                            }
                                        }
                                    }
                                    if (!isLocked) {
                                        IconButton(onClick = { summaryNote = note }) {
                                            Icon(Icons.Rounded.Summarize, contentDescription = "Summarize note", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    IconButton(onClick = {
                                        if (privateNotePin.isBlank()) {
                                            pinInput = ""
                                            pinError = ""
                                            pinDialogMode = "SETUP"
                                            pinDialogNote = note
                                        } else {
                                            pinInput = ""
                                            pinError = ""
                                            pinDialogMode = "TOGGLE_LOCK"
                                            pinDialogNote = note
                                        }
                                    }) {
                                        Icon(
                                            imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = if (isLocked) "Unlock note" else "Lock note",
                                            tint = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(onClick = { onTogglePin(note) }) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                                            tint = if (note.isPinned) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDelete(note.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                                    }
                                }
                                if (isLocked) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "🔒 Private note protected by PIN. Tap to unlock.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    if (cleanBody.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = cleanBody,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (images.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            images.take(3).forEach { uriStr ->
                                                AsyncImage(
                                                    model = uriStr,
                                                    contentDescription = "Note attachment",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Updated ${TimeUtils.formatShortDateTime(note.updatedAtMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    summaryNote?.let { target ->
        AlertDialog(
            onDismissRequest = { summaryNote = null },
            title = { Text("Smart Summary") },
            text = { Text(summarizeNoteText(target.title, NoteContentCodec.stripImageTags(target.content))) },
            confirmButton = {
                Button(onClick = { summaryNote = null }) { Text("Done") }
            }
        )
    }

    pinDialogNote?.let { target ->
        AlertDialog(
            onDismissRequest = { pinDialogNote = null },
            title = {
                Text(
                    when (pinDialogMode) {
                        "SETUP" -> "Set 4-Digit Note PIN"
                        "TOGGLE_LOCK" -> if (target.id in lockedNoteIds) "Remove Note Lock" else "Lock Note with PIN"
                        else -> "Unlock Private Note"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(4); pinError = "" },
                        label = { Text("4-digit PIN") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (pinError.isNotBlank()) {
                        Text(pinError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinDialogMode == "SETUP") {
                        if (pinInput.length == 4) {
                            onSetPrivatePin(pinInput)
                            onToggleNoteLock(target.id)
                            pinDialogNote = null
                        } else {
                            pinError = "Enter exactly 4 digits"
                        }
                    } else if (pinInput == privateNotePin) {
                        if (pinDialogMode == "TOGGLE_LOCK") {
                            onToggleNoteLock(target.id)
                        } else {
                            editing = target
                            showEditor = true
                        }
                        pinDialogNote = null
                    } else {
                        pinError = "Incorrect PIN"
                    }
                }) { Text(if (pinDialogMode == "SETUP") "Save & Lock" else "Continue") }
            },
            dismissButton = { TextButton(onClick = { pinDialogNote = null }) { Text("Cancel") } }
        )
    }

    if (showEditor) {
        NoteEditorSheet(
            existing = editing?.takeIf { it.id != 0 } ?: editing,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                onSave(if (editing?.id == 0) saved.copy(id = 0) else saved)
                showEditor = false
            }
        )
    }
}

private data class HabitAchievement(
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val color: Color
)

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
    var expandedHabitId by remember { mutableStateOf<Int?>(null) }

    val todayKey = remember { TimeUtils.todayDateKey() }
    val last7Days = remember { TimeUtils.lastNDaysKeys(7) }
    val last30Days = remember { TimeUtils.lastNDaysKeys(30) }

    val doneTodayCount = remember(habits, logs, todayKey) {
        habits.count { h -> logs.any { it.habitId == h.id && it.dateKey == todayKey && it.completed } }
    }
    val monthlyPossible = (habits.size * 30).coerceAtLeast(1)
    val monthlyDone = remember(logs, last30Days) { logs.count { it.dateKey in last30Days && it.completed } }
    val monthlyRate = if (habits.isEmpty()) 0f else (monthlyDone.toFloat() / monthlyPossible.toFloat()).coerceIn(0f, 1f)
    val bestStreak = remember(habits, logs) {
        habits.maxOfOrNull { h ->
            TimeUtils.computeStreak(logs.filter { it.habitId == h.id && it.completed }.map { it.dateKey }.toSet())
        } ?: 0
    }

    val achievements = remember(habits.size, bestStreak, monthlyDone) {
        listOf(
            HabitAchievement("First Step", "1+ habit logged", monthlyDone >= 1, SuccessEmerald),
            HabitAchievement("3-Day Spark", "3-day streak", bestStreak >= 3, WarningAmber),
            HabitAchievement("Week Warrior", "7-day streak", bestStreak >= 7, ElectricBlue),
            HabitAchievement("Dedicated", "20+ check-ins", monthlyDone >= 20, VioletAccent)
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Habit Tracker",
            subtitle = "$doneTodayCount / ${habits.size} done today",
            onBack = onBack,
            actions = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add habit", tint = Color.White)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Consistency Hero Card
            item {
                GradientHeroCard(colors = taskFlowHeroGradient()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedProgressRing(
                            progress = monthlyRate,
                            size = 86.dp,
                            strokeWidth = 9.dp,
                            activeColor = Color.White,
                            trackColor = Color.White.copy(alpha = 0.22f)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${(monthlyRate * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("30d", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Monthly Consistency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("$monthlyDone check-ins in the last 30 days", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                            Surface(color = Color.White.copy(alpha = 0.18f), shape = CircleShape) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Best streak: $bestStreak days", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            // Achievement Badges Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    achievements.forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (badge.unlocked) badge.color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (badge.unlocked) badge.color.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (badge.unlocked) badge.color else MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (badge.unlocked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        badge.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (badge.unlocked) badge.color else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        badge.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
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
                    val isExpanded = expandedHabitId == habit.id
                    val checkScale by animateFloatAsState(
                        targetValue = if (doneToday) 1.08f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "habitCheck"
                    )
                    val checkBg by animateColorAsState(
                        targetValue = if (doneToday) SuccessEmerald else MaterialTheme.colorScheme.primaryContainer,
                        label = "habitCheckBg"
                    )

                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .scale(checkScale)
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(checkBg)
                                        .clickable { onToggleLog(habit.id, todayKey, doneToday) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Mark habit complete",
                                        tint = if (doneToday) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        AccentBadge("$streak day streak", WarningAmber, icon = Icons.Rounded.LocalFireDepartment)
                                        AccentBadge("$weekDone/7 week", ElectricBlue)
                                    }
                                }
                                IconButton(onClick = { expandedHabitId = if (isExpanded) null else habit.id }) {
                                    Icon(
                                        if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle 30-day calendar"
                                    )
                                }
                                IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            // Interactive 7-day calendar strip
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                last7Days.forEach { dayKey ->
                                    val done = dayKey in completedKeys
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onToggleLog(habit.id, dayKey, done) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            TimeUtils.formatDayLetter(dayKey),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (dayKey == todayKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (dayKey == todayKey) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Spacer(Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(if (done) ElectricBlue else MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                        }
                                    }
                                }
                            }
                            // Expandable 30-day calendar heatmap
                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("30-Day Activity Heatmap", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    last30Days.chunked(10).forEach { rowKeys ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowKeys.forEach { dKey ->
                                                val done = dKey in completedKeys
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(22.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (done) SuccessEmerald else MaterialTheme.colorScheme.surfaceVariant)
                                                        .clickable { onToggleLog(habit.id, dKey, done) }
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
                    label = { Text("Habit name (e.g., Read 20 mins)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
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
