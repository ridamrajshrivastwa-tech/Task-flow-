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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TaskAlt
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BrahmastraAnalytics
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskMeta
import com.example.ui.components.AccentBadge
import com.example.ui.components.AnimatedProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.PriorityPill
import com.example.ui.components.ReminderEditorSheet
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TaskEditorSheet
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils
import java.util.Calendar

private fun priorityStripeColor(priority: String): Color = when (priority.uppercase()) {
    "URGENT" -> Color(0xFFDC2626)
    "HIGH" -> DangerRose
    "LOW" -> SuccessEmerald
    else -> WarningAmber
}

private fun categoryAccentColor(category: String): Color = when (category.lowercase()) {
    "work" -> ElectricBlue
    "study", "school" -> IndigoAccent
    "business" -> Color(0xFF0F766E)
    "personal" -> VioletAccent
    "health" -> SuccessEmerald
    "shopping" -> WarningAmber
    "bills", "finance" -> TealAccent
    else -> CyanAccent
}

private fun parseNaturalReminder(raw: String): ReminderEntity? {
    val text = raw.trim()
    if (text.length < 3) return null
    val lower = text.lowercase()
    val cal = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)

    var recurrence = "NONE"
    when {
        "every day" in lower || "daily" in lower -> recurrence = "DAILY"
        "every week" in lower || "weekly" in lower -> recurrence = "WEEKLY"
        "every month" in lower || "monthly" in lower -> recurrence = "MONTHLY"
    }

    var priority = "MEDIUM"
    when {
        "urgent" in lower || "important" in lower || "asap" in lower -> priority = "HIGH"
        "low priority" in lower -> priority = "LOW"
    }

    if ("tomorrow" in lower) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
    } else if ("next week" in lower) {
        cal.add(Calendar.DAY_OF_YEAR, 7)
    }

    val timeRegex = Regex("""(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""", RegexOption.IGNORE_CASE)
    val match = timeRegex.find(lower)
    val inMinutesRegex = Regex("""in\s+(\d{1,3})\s*(min|minute|minutes|hr|hour|hours)""", RegexOption.IGNORE_CASE)
    val inMatch = inMinutesRegex.find(lower)

    if (inMatch != null) {
        val amount = inMatch.groupValues[1].toIntOrNull() ?: 15
        val unit = inMatch.groupValues[2].lowercase()
        if (unit.startsWith("h")) cal.add(Calendar.HOUR_OF_DAY, amount)
        else cal.add(Calendar.MINUTE, amount)
    } else if (match != null && (match.groupValues[3].isNotBlank() || lower.contains("at ") || match.groupValues[2].isNotBlank())) {
        var h = match.groupValues[1].toIntOrNull() ?: 9
        val m = match.groupValues[2].toIntOrNull() ?: 0
        val ampm = match.groupValues[3].lowercase()
        if (ampm == "pm" && h < 12) h += 12
        if (ampm == "am" && h == 12) h = 0
        cal.set(Calendar.HOUR_OF_DAY, h.coerceIn(0, 23))
        cal.set(Calendar.MINUTE, m.coerceIn(0, 59))
        if (cal.timeInMillis <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1)
    } else {
        cal.add(Calendar.HOUR_OF_DAY, 1)
    }

    val cleanedTitle = text
        .replace(Regex("""^(remind me to|remind me|reminder to|set reminder to)\s+""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\b(tomorrow|today|next week|every day|daily|every week|weekly|every month|monthly|urgent|important|asap)\b""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\bat\s+\d{1,2}(?::\d{2})?\s*(?:am|pm)?\b""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\bin\s+\d{1,3}\s*(?:min|minute|minutes|hr|hour|hours)\b""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .replaceFirstChar { it.uppercase() }
        .ifBlank { text }

    return ReminderEntity(
        title = cleanedTitle,
        triggerAtMillis = cal.timeInMillis,
        recurrence = recurrence,
        priority = priority,
        category = if ("study" in lower || "exam" in lower) "Study"
        else if ("buy" in lower || "shop" in lower) "Shopping"
        else if ("water" in lower || "medicine" in lower || "gym" in lower) "Health"
        else "Personal"
    )
}

@Composable
fun RemindersScreen(
    reminders: List<ReminderEntity>,
    defaultSound: String,
    use24HourClock: Boolean = false,
    onSave: (ReminderEntity) -> Unit,
    onToggleComplete: (ReminderEntity) -> Unit,
    onSnooze: (ReminderEntity, Int) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("UPCOMING") } // UPCOMING, HISTORY
    var query by remember { mutableStateOf("") }
    var quickAddText by remember { mutableStateOf("") }
    var parsedPreview by remember { mutableStateOf<ReminderEntity?>(null) }
    var priorityFilter by remember { mutableStateOf("ALL") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var selectedDateKey by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                quickAddText = spoken
                parsedPreview = parseNaturalReminder(spoken)
            }
        }
    }

    val upcomingDays = remember {
        val list = mutableListOf<String>()
        val cal = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE)
        repeat(7) {
            list.add(TimeUtils.formatDateKey(cal.timeInMillis))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }
    val todayKey = remember { TimeUtils.todayDateKey() }

    val upcomingCount = remember(reminders) { reminders.count { !it.isCompleted } }
    val todayCount = remember(reminders, todayKey) {
        reminders.count { !it.isCompleted && TimeUtils.formatDateKey(it.snoozedUntilMillis ?: it.triggerAtMillis) == todayKey }
    }
    val highCount = remember(reminders) { reminders.count { !it.isCompleted && it.priority == "HIGH" } }

    val filtered = remember(reminders, tab, query, priorityFilter, categoryFilter, selectedDateKey) {
        val q = query.trim()
        reminders.filter { r ->
            val tabOk = if (tab == "UPCOMING") !r.isCompleted else r.isCompleted
            val prioOk = priorityFilter == "ALL" || r.priority == priorityFilter
            val catOk = categoryFilter == "ALL" || r.category.equals(categoryFilter, ignoreCase = true)
            val dateOk = selectedDateKey == "ALL" ||
                TimeUtils.formatDateKey(r.snoozedUntilMillis ?: r.triggerAtMillis) == selectedDateKey
            val qOk = q.isEmpty() ||
                r.title.contains(q, ignoreCase = true) ||
                r.description.contains(q, ignoreCase = true) ||
                r.category.contains(q, ignoreCase = true)
            tabOk && prioOk && catOk && dateOk && qOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Smart Reminders",
            subtitle = "$upcomingCount upcoming • $todayCount due today",
            onBack = onBack,
            actions = {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(onClick = { editing = null; showEditor = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add reminder", tint = Color.White)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Gradient Summary Header
            item {
                GradientHeroCard(
                    colors = com.example.ui.theme.taskFlowHeroGradient(),
                    cornerRadius = 24.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Stay Ahead of Schedule",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (todayCount > 0) "$todayCount alert${if (todayCount == 1) "" else "s"} scheduled today"
                                else "All clear for today!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniHeroStat("$upcomingCount", "Active")
                            MiniHeroStat("$highCount", "High")
                        }
                    }
                }
            }

            // Natural Language Smart Quick-Add Bar
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = quickAddText,
                                onValueChange = {
                                    quickAddText = it
                                    parsedPreview = parseNaturalReminder(it)
                                },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                placeholder = { Text("e.g. Remind me to study tomorrow at 5 PM") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                IconButton(onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your reminder...")
                                    }
                                    runCatching { voiceLauncher.launch(intent) }.onFailure {
                                        Toast.makeText(context, "Voice input is not available on this device.", Toast.LENGTH_SHORT).show()
                                    }
                                }) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "Voice reminder", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        val preview = parsedPreview
                        if (preview != null && quickAddText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preview.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${TimeUtils.formatShortDateTime(preview.triggerAtMillis)} • ${preview.category} • ${preview.priority}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val resolvedSound = defaultSound
                                                .takeIf { it.isNotBlank() && it != "default" }
                                                ?: com.example.notifications.CustomRingtoneHelper.DEFAULT_REMINDER_SOUND
                                            onSave(preview.copy(soundKey = resolvedSound))
                                            quickAddText = ""
                                            parsedPreview = null
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Confirm")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Horizontal Calendar Day Selector Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = selectedDateKey == "ALL"
                    Surface(
                        onClick = { selectedDateKey = "ALL" },
                        shape = RoundedCornerShape(16.dp),
                        color = if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("ALL", style = MaterialTheme.typography.labelSmall, color = if (allSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Days", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (allSelected) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    upcomingDays.forEach { key ->
                        val active = selectedDateKey == key
                        val countForDay = reminders.count { !it.isCompleted && TimeUtils.formatDateKey(it.snoozedUntilMillis ?: it.triggerAtMillis) == key }
                        Surface(
                            onClick = { selectedDateKey = if (active) "ALL" else key },
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    if (key == todayKey) "TOD" else TimeUtils.formatDayLetter(key),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    TimeUtils.formatDayNumber(key),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                countForDay == 0 -> Color.Transparent
                                                active -> Color.White
                                                else -> ElectricBlue
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // Search + Segmented Tab + Filters
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search reminders...") },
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
                SegmentedPillRow(
                    options = listOf("UPCOMING" to "Upcoming", "HISTORY" to "Completed"),
                    selectedKey = tab,
                    onSelect = { tab = it }
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All Priorities", "HIGH" to "High", "MEDIUM" to "Medium", "LOW" to "Low").forEach { (k, label) ->
                        FilterChip(selected = priorityFilter == k, onClick = { priorityFilter = k }, label = { Text(label) })
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "Personal" to "Personal", "Work" to "Work", "Study" to "Study", "Health" to "Health", "Shopping" to "Shopping", "Bills" to "Bills").forEach { (k, label) ->
                        FilterChip(selected = categoryFilter == k, onClick = { categoryFilter = k }, label = { Text(label) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = if (tab == "UPCOMING") "No upcoming reminders" else "No completed history yet",
                        subtitle = "Create a reminder with custom repeat and priority.",
                        buttonLabel = "Add Reminder",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { r ->
                    val stripeColor = if (r.isCompleted) SuccessEmerald else priorityStripeColor(r.priority)
                    val checkScale by animateFloatAsState(
                        targetValue = if (r.isCompleted) 1.08f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "remCheck"
                    )
                    StyledCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (r.isCompleted) 0.78f else 1f),
                        onClick = { editing = r; showEditor = true }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            Box(
                                modifier = Modifier
                                    .width(5.dp)
                                    .fillMaxHeight()
                                    .background(stripeColor)
                            )
                            Column(modifier = Modifier.weight(1f).padding(start = 8.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onToggleComplete(r) },
                                        modifier = Modifier.scale(checkScale)
                                    ) {
                                        Icon(
                                            imageVector = if (r.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = "Toggle reminder",
                                            tint = if (r.isCompleted) SuccessEmerald else stripeColor,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = r.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (r.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = TimeUtils.formatShortDateTime(r.snoozedUntilMillis ?: r.triggerAtMillis),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (r.description.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                r.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    PriorityPill(r.priority)
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        AccentBadge(r.category, categoryAccentColor(r.category))
                                        if (r.recurrence != "NONE") {
                                            AccentBadge(
                                                text = r.recurrence.lowercase().replaceFirstChar { it.uppercase() },
                                                tint = MaterialTheme.colorScheme.primary,
                                                icon = Icons.Rounded.Repeat
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!r.isCompleted) {
                                            Surface(
                                                onClick = { onSnooze(r, 10) },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Rounded.Snooze, contentDescription = "Snooze 10 minutes", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(3.dp))
                                                    Text("10m", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                        IconButton(onClick = { editing = r; showEditor = true }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit reminder", modifier = Modifier.size(19.dp))
                                        }
                                        IconButton(onClick = { onDelete(r.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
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
    taskMetaMap: Map<Int, TaskMeta> = emptyMap(),
    onSave: (TaskEntity) -> Unit,
    onSaveWithMeta: ((TaskEntity, TaskMeta) -> Unit)? = null,
    onUpdateTaskMeta: ((Int, TaskMeta) -> Unit)? = null,
    onAttachReminder: ((String, String, String, String, String) -> Unit)? = null,
    onStartFocusForTask: ((String) -> Unit)? = null,
    onToggleComplete: (TaskEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var viewTab by remember { mutableStateOf("ALL") } // ALL, DAILY, WEEKLY, MONTHLY, HISTORY
    var categoryFilter by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showAiPlan by remember { mutableStateOf(false) }
    var expandedSubtaskIds by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val nowMillis = remember { System.currentTimeMillis() }
    val todayEndMillis = remember(nowMillis) {
        Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
        }.timeInMillis
    }
    val weekEndMillis = todayEndMillis + 7L * 86_400_000L
    val monthEndMillis = todayEndMillis + 30L * 86_400_000L

    val completedCount = remember(tasks) { tasks.count { it.isCompleted } }
    val urgentOrHighPending = remember(tasks) {
        tasks.count { !it.isCompleted && (it.priority.equals("HIGH", true) || it.priority.equals("URGENT", true)) }
    }
    val progress = if (tasks.isEmpty()) 0f else completedCount.toFloat() / tasks.size.toFloat()

    val aiSuggestions = remember(tasks, nowMillis) {
        BrahmastraAnalytics.suggestTaskPriorities(tasks, nowMillis)
    }

    val filtered = remember(tasks, taskMetaMap, query, viewTab, categoryFilter, todayEndMillis) {
        tasks.filter { t ->
            val matchesQuery = query.isBlank() ||
                t.title.contains(query, true) ||
                t.category.contains(query, true) ||
                t.description.contains(query, true)
            val matchesCat = categoryFilter == "ALL" || t.category.equals(categoryFilter, true)
            val due = t.dueAtMillis
            val matchesTab = when (viewTab) {
                "DAILY" -> !t.isCompleted && (due == null || due <= todayEndMillis)
                "WEEKLY" -> !t.isCompleted && (due == null || due <= weekEndMillis)
                "MONTHLY" -> !t.isCompleted && (due == null || due <= monthEndMillis)
                "HISTORY" -> t.isCompleted
                else -> true
            }
            matchesQuery && matchesCat && matchesTab
        }.sortedWith(
            compareByDescending<TaskEntity> { taskMetaMap[it.id]?.isPinned == true }
                .thenByDescending { taskMetaMap[it.id]?.isFavorite == true }
                .thenBy { it.isCompleted }
                .thenBy {
                    when (it.priority.uppercase()) {
                        "URGENT" -> 0
                        "HIGH" -> 1
                        "MEDIUM" -> 2
                        else -> 3
                    }
                }
        )
    }

    val grouped = remember(filtered, viewTab) {
        if (viewTab == "HISTORY") {
            listOf("Completed History" to filtered.sortedByDescending { taskMetaMap[it.id]?.completedAtMillis ?: it.id.toLong() })
        } else {
            filtered.groupBy { it.category.ifBlank { "General" } }.entries
                .sortedBy { it.key }
                .map { it.key to it.value }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Smart Tasks",
            subtitle = "$completedCount of ${tasks.size} completed",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showAiPlan = true }) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI plan & priorities", tint = MaterialTheme.colorScheme.primary)
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    IconButton(onClick = { editing = null; showEditor = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add task", tint = Color.White)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Progress Board Card
            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedProgressRing(
                            progress = progress,
                            size = 86.dp,
                            strokeWidth = 9.dp,
                            activeColor = SuccessEmerald
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Done", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Board Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            LinearProgressIndicator(
                                progress = { progress },
                                color = SuccessEmerald,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AccentBadge("${tasks.size - completedCount} Open", ElectricBlue)
                                if (urgentOrHighPending > 0) {
                                    AccentBadge("$urgentOrHighPending High/Urg", DangerRose, icon = Icons.Rounded.PriorityHigh)
                                }
                            }
                        }
                    }
                }
            }

            // AI Priority Strip
            if (aiSuggestions.isNotEmpty()) {
                item {
                    Surface(
                        onClick = { showAiPlan = true },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = aiSuggestions.first(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text("Plan", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search tasks, categories, details...") },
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
                // Daily / Weekly / Monthly / History View Tabs
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "ALL" to "All Board",
                        "DAILY" to "Daily",
                        "WEEKLY" to "Weekly",
                        "MONTHLY" to "Monthly",
                        "HISTORY" to "History"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = viewTab == key,
                            onClick = { viewTab = key },
                            label = { Text(label) },
                            leadingIcon = if (key == "HISTORY") {
                                { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else if (key == "DAILY") {
                                { Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            } else null
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL", "Work", "Study", "School", "Business", "Personal", "Shopping", "Health", "Finance").forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(if (cat == "ALL") "All Sections" else cat) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = if (viewTab == "HISTORY") Icons.Rounded.History else Icons.Rounded.TaskAlt,
                        title = if (viewTab == "HISTORY") "No completed tasks yet" else "No matching tasks",
                        subtitle = if (viewTab == "HISTORY") "Completed tasks appear here with timestamps." else "Add a task with priority, subtasks, start date, deadline, and recurrence.",
                        buttonLabel = "Add Task",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                grouped.forEach { (categoryName, catTasks) ->
                    val catColor = if (viewTab == "HISTORY") SuccessEmerald else categoryAccentColor(categoryName)
                    item(key = "header_$categoryName") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = categoryName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            AccentBadge("${catTasks.count { it.isCompleted }}/${catTasks.size}", catColor)
                        }
                    }
                    items(catTasks, key = { it.id }) { t ->
                        val meta = taskMetaMap[t.id] ?: TaskMeta()
                        val hasSubtasks = meta.subtasks.isNotEmpty()
                        val isSubtasksExpanded = t.id in expandedSubtaskIds
                        val bgTint by animateColorAsState(
                            targetValue = if (t.isCompleted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
                            label = "taskBg"
                        )
                        val checkScale by animateFloatAsState(
                            targetValue = if (t.isCompleted) 1.1f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "taskCheck"
                        )
                        StyledCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = bgTint,
                            borderColor = if (meta.isPinned) catColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                            onClick = { editing = t; showEditor = true }
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { onToggleComplete(t) },
                                        modifier = Modifier.scale(checkScale)
                                    ) {
                                        Icon(
                                            imageVector = if (t.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = "Complete task",
                                            tint = if (t.isCompleted) SuccessEmerald else priorityStripeColor(t.priority),
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (meta.isPinned) {
                                                Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = catColor, modifier = Modifier.size(14.dp))
                                            }
                                            if (meta.isFavorite) {
                                                Icon(Icons.Rounded.Star, contentDescription = "Favorite", tint = WarningAmber, modifier = Modifier.size(14.dp))
                                            }
                                            Text(
                                                text = t.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (t.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                                color = if (t.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (t.description.isNotBlank()) {
                                            Text(
                                                t.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.horizontalScroll(rememberScrollState())
                                        ) {
                                            PriorityPill(t.priority)
                                            if (meta.recurrence != "NONE") {
                                                AccentBadge(meta.recurrence.lowercase().replaceFirstChar { it.uppercase() }, VioletAccent, icon = Icons.Rounded.Repeat)
                                            }
                                            t.dueAtMillis?.let { due ->
                                                AccentBadge("Due ${TimeUtils.formatShortDate(due)}", catColor, icon = Icons.Rounded.Schedule)
                                            }
                                            if (t.isCompleted && meta.completedAtMillis != null) {
                                                AccentBadge("Done ${TimeUtils.formatShortDateTime(meta.completedAtMillis)}", SuccessEmerald)
                                            }
                                        }
                                        if (hasSubtasks) {
                                            Spacer(Modifier.height(8.dp))
                                            val doneSubs = meta.subtasks.count { it.done }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.clickable {
                                                    expandedSubtaskIds = if (isSubtasksExpanded) expandedSubtaskIds - t.id else expandedSubtaskIds + t.id
                                                }
                                            ) {
                                                LinearProgressIndicator(
                                                    progress = { meta.subtaskProgress() },
                                                    color = SuccessEmerald,
                                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(6.dp))
                                                )
                                                Text(
                                                    "$doneSubs/${meta.subtasks.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Icon(
                                                    if (isSubtasksExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                    contentDescription = "Toggle subtasks",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Row {
                                            if (onUpdateTaskMeta != null) {
                                                IconButton(onClick = { onUpdateTaskMeta(t.id, meta.copy(isFavorite = !meta.isFavorite)) }) {
                                                    Icon(
                                                        if (meta.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                        contentDescription = "Toggle favorite",
                                                        tint = if (meta.isFavorite) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onDelete(t.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                                            }
                                        }
                                        Row {
                                            if (onStartFocusForTask != null && !t.isCompleted) {
                                                IconButton(onClick = { onStartFocusForTask(t.title) }) {
                                                    Icon(Icons.Rounded.SelfImprovement, contentDescription = "Focus on task", tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            if (onAttachReminder != null && !t.isCompleted) {
                                                IconButton(onClick = {
                                                    onAttachReminder(t.title, t.description, t.category, if (t.priority == "URGENT") "HIGH" else t.priority, meta.recurrence)
                                                    Toast.makeText(context, "Reminder attached for \"${t.title}\"", Toast.LENGTH_SHORT).show()
                                                }) {
                                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "Attach reminder", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                AnimatedVisibility(visible = hasSubtasks && isSubtasksExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 52.dp, end = 14.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        meta.subtasks.forEach { sub ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        val updated = meta.subtasks.map { if (it.id == sub.id) it.copy(done = !it.done) else it }
                                                        onUpdateTaskMeta?.invoke(t.id, meta.copy(subtasks = updated))
                                                    }
                                                    .padding(vertical = 4.dp, horizontal = 6.dp)
                                            ) {
                                                Icon(
                                                    if (sub.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = "Toggle subtask",
                                                    tint = if (sub.done) SuccessEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = sub.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None,
                                                    color = if (sub.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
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

    if (showAiPlan) {
        AlertDialog(
            onDismissRequest = { showAiPlan = false },
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Smart Daily Plan & Priorities", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    aiSuggestions.forEach { tip ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showAiPlan = false }) { Text("Got it") }
            }
        )
    }

    if (showEditor) {
        val currentMeta = editing?.let { taskMetaMap[it.id] } ?: TaskMeta()
        TaskEditorSheet(
            existing = editing,
            existingMeta = currentMeta,
            onDismiss = { showEditor = false },
            onSave = {
                onSave(it)
                showEditor = false
            },
            onSaveWithMeta = if (onSaveWithMeta != null) {
                { task, meta ->
                    onSaveWithMeta(task, meta)
                    showEditor = false
                }
            } else null
        )
    }
}

@Composable
private fun MiniHeroStat(value: String, label: String) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun SegmentedPillRow(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            options.forEach { (key, label) ->
                val selected = key == selectedKey
                val bg by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    label = "segBg"
                )
                Surface(
                    onClick = { onSelect(key) },
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    shadowElevation = if (selected) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
