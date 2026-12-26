package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.notifications.CustomRingtoneHelper
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VioletAccent
import com.example.util.TimeUtils
import java.util.Calendar

enum class CreateType { REMINDER, TASK, NOTE, EVENT, ALARM }

/** Helper utilities to store/extract image attachment URI cleanly inside NoteEntity.content without changing DB schema. */
object NoteContentCodec {
    private val IMG_REGEX = Regex("""\[\[img:(.*?)\]\]""")

    fun extractImageUris(content: String): List<String> =
        IMG_REGEX.findAll(content).map { it.groupValues[1] }.filter { it.isNotBlank() }.toList()

    fun stripImageTags(content: String): String =
        content.replace(IMG_REGEX, "").trim()

    fun buildContent(body: String, imageUris: List<String>): String {
        val cleanBody = stripImageTags(body)
        if (imageUris.isEmpty()) return cleanBody
        val tags = imageUris.distinct().joinToString("\n") { "[[img:$it]]" }
        return if (cleanBody.isBlank()) tags else "$cleanBody\n$tags"
    }
}

private data class NoteTemplate(
    val label: String,
    val title: String,
    val category: String,
    val body: String
)

private val NOTE_TEMPLATES = listOf(
    NoteTemplate("Meeting", "Team Meeting Notes", "Work", "# Agenda\n• \n\n# Key Decisions\n• \n\n# Action Items\n☐ "),
    NoteTemplate("Daily Plan", "Daily Focus Plan", "Personal", "# Top 3 Priorities\n☐ \n☐ \n☐ \n\n# Quick Notes\n• "),
    NoteTemplate("Checklist", "Quick Checklist", "General", "☐ Item 1\n☐ Item 2\n☐ Item 3"),
    NoteTemplate("Study", "Study Summary", "Study", "# Topic\n\n# Key Concepts\n• \n\n# Questions to Review\n• "),
    NoteTemplate("Ideas", "Brainstorm Notes", "Ideas", "# Core Idea\n\n# Highlights\n• \n• ")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddMenuSheet(
    onDismiss: () -> Unit,
    onPick: (CreateType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Quick Create", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Choose what to add to RR REMINDER", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                QuickAddTile("Reminder", "Smart alerts", Icons.Rounded.NotificationsActive, ElectricBlue, Modifier.weight(1f)) { onPick(CreateType.REMINDER) }
                QuickAddTile("Task", "Track to-dos", Icons.Rounded.CheckCircle, SuccessEmerald, Modifier.weight(1f)) { onPick(CreateType.TASK) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                QuickAddTile("Note", "Rich notebook", Icons.Rounded.EditNote, VioletAccent, Modifier.weight(1f)) { onPick(CreateType.NOTE) }
                QuickAddTile("Event", "Calendar slot", Icons.Rounded.CalendarMonth, SkyBlue, Modifier.weight(1f)) { onPick(CreateType.EVENT) }
            }
            QuickAddRow("Alarm", "Set repeating wake-up or daily alarms with custom tones", Icons.Rounded.Alarm, RoyalBlue) { onPick(CreateType.ALARM) }
        }
    }
}

@Composable
private fun QuickAddTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = tint.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun QuickAddRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(RoyalBlue, ElectricBlue))),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorSheet(
    existing: ReminderEntity? = null,
    defaultSound: String = "default",
    onDismiss: () -> Unit,
    onSave: (ReminderEntity) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var priority by remember { mutableStateOf(existing?.priority ?: "MEDIUM") }
    var recurrence by remember { mutableStateOf(existing?.recurrence ?: "NONE") }
    var category by remember { mutableStateOf(existing?.category ?: "Personal") }
    var soundKey by remember { mutableStateOf(existing?.soundKey ?: defaultSound) }
    val initCal = remember {
        Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply {
            if (existing != null) timeInMillis = existing.triggerAtMillis
            else add(Calendar.HOUR_OF_DAY, 1)
        }
    }
    var selectedDateKey by remember { mutableStateOf(TimeUtils.formatDateKey(initCal.timeInMillis)) }
    var selectedHour by remember { mutableIntStateOf(initCal.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(initCal.get(Calendar.MINUTE)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "New Reminder" else "Edit Reminder",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Reminder title") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val c = TimeUtils.parseDateKey(selectedDateKey)
                        DatePickerDialog(context, { _, y, m, d ->
                            val updated = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply { set(y, m, d) }
                            selectedDateKey = TimeUtils.formatDateKey(updated.timeInMillis)
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(selectedDateKey)
                }
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(context, { _, h, min ->
                            selectedHour = h
                            selectedMinute = min
                        }, selectedHour, selectedMinute, false).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(TimeUtils.formatTime12h(selectedHour, selectedMinute))
                }
            }
            Text("Priority", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LOW", "MEDIUM", "HIGH").forEach { level ->
                    FilterChip(
                        selected = priority == level,
                        onClick = { priority = level },
                        label = { Text(level.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            Text("Repeat", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("NONE" to "Once", "DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "YEARLY" to "Yearly").forEach { (k, label) ->
                    FilterChip(selected = recurrence == k, onClick = { recurrence = k }, label = { Text(label) })
                }
            }
            Text("Category", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Personal", "Work", "Study", "Health", "Shopping", "Bills").forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            SoundPickerSection(
                title = "Notification Sound / Custom Ringtone",
                selectedSoundKey = soundKey,
                builtIns = listOf("default" to "Default", "chime" to "Chime", "bell" to "Alarm Bell", "ring" to "Classic Ring"),
                isAlarm = false,
                onSelectSound = { soundKey = it }
            )
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val trigger = TimeUtils.combineDateAndTime(selectedDateKey, selectedHour, selectedMinute)
                            onSave(
                                (existing ?: ReminderEntity(title = "", triggerAtMillis = trigger)).copy(
                                    title = title.trim(),
                                    description = description.trim(),
                                    triggerAtMillis = trigger,
                                    recurrence = recurrence,
                                    priority = priority,
                                    category = category,
                                    soundKey = soundKey
                                )
                            )
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("save_reminder_button")
                ) {
                    Text("Save Reminder")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    existing: TaskEntity? = null,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var priority by remember { mutableStateOf(existing?.priority ?: "MEDIUM") }
    var category by remember { mutableStateOf(existing?.category ?: "Work") }
    var dueDateMillis by remember { mutableStateOf(existing?.dueAtMillis) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (existing == null) "New Task" else "Edit Task", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("task_title_input")
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Details (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val c = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply { dueDateMillis?.let { timeInMillis = it } }
                        DatePickerDialog(context, { _, y, m, d ->
                            dueDateMillis = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply {
                                set(y, m, d, 23, 59, 0)
                            }.timeInMillis
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(dueDateMillis?.let { "Due ${TimeUtils.formatShortDate(it)}" } ?: "Set deadline")
                }
                if (dueDateMillis != null) {
                    TextButton(onClick = { dueDateMillis = null }) { Text("Clear") }
                }
            }
            Text("Priority", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LOW", "MEDIUM", "HIGH").forEach { level ->
                    FilterChip(
                        selected = priority == level,
                        onClick = { priority = level },
                        label = { Text(level.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            Text("Category Section", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Work", "Study", "Personal", "Shopping", "Health", "Finance").forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSave(
                                (existing ?: TaskEntity(title = "")).copy(
                                    title = title.trim(),
                                    description = description.trim(),
                                    dueAtMillis = dueDateMillis,
                                    priority = priority,
                                    category = category
                                )
                            )
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("save_task_button")
                ) { Text("Save Task") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
    existing: NoteEntity? = null,
    onDismiss: () -> Unit,
    onSave: (NoteEntity) -> Unit
) {
    val context = LocalContext.current
    val initialTitle = existing?.title ?: ""
    val initialBody = remember(existing) { NoteContentCodec.stripImageTags(existing?.content ?: "") }
    val initialImages = remember(existing) { NoteContentCodec.extractImageUris(existing?.content ?: "") }
    val initialCategory = existing?.category ?: "General"
    val initialPinned = existing?.isPinned ?: false

    var title by remember { mutableStateOf(initialTitle) }
    var content by remember { mutableStateOf(initialBody) }
    var attachedImages by remember { mutableStateOf(initialImages) }
    var category by remember { mutableStateOf(initialCategory) }
    var isPinned by remember { mutableStateOf(initialPinned) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            attachedImages = (attachedImages + uri.toString()).distinct()
        }
    }

    val hasUnsavedChanges = title != initialTitle || content != initialBody ||
        attachedImages != initialImages || category != initialCategory || isPinned != initialPinned

    fun requestClose() {
        if (hasUnsavedChanges && (title.isNotBlank() || content.isNotBlank() || attachedImages.isNotEmpty())) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    fun commitSave() {
        if (title.isNotBlank() || content.isNotBlank() || attachedImages.isNotEmpty()) {
            onSave(
                (existing ?: NoteEntity(title = "", content = "")).copy(
                    title = title.trim().ifBlank { "Untitled Note" },
                    content = NoteContentCodec.buildContent(content, attachedImages),
                    category = category,
                    isPinned = isPinned
                )
            )
        }
    }

    fun appendFormat(snippet: String) {
        content = if (content.isBlank()) snippet else "$content\n$snippet"
    }

    ModalBottomSheet(
        onDismissRequest = ::requestClose,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (existing == null) "New Notebook Page" else "Edit Note",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // Quick Templates Row (for new notes)
            if (existing == null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    NOTE_TEMPLATES.forEach { tmpl ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                title = tmpl.title
                                content = tmpl.body
                                category = tmpl.category
                            },
                            label = { Text(tmpl.label) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Note title") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("note_title_input")
            )

            // Rich Text Formatting Toolbar + Photo Picker
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = { content = if (content.isBlank()) "**Bold text**" else "$content **bold**" }) {
                        Icon(Icons.Rounded.FormatBold, contentDescription = "Insert bold text", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { content = if (content.isBlank()) "_Italic text_" else "$content _italic_" }) {
                        Icon(Icons.Rounded.FormatItalic, contentDescription = "Insert italic text", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { appendFormat("# Heading") }) {
                        Icon(Icons.Rounded.Title, contentDescription = "Insert heading", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { appendFormat("• Bullet point") }) {
                        Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = "Insert bullet item", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { appendFormat("☐ Task item") }) {
                        Icon(Icons.Rounded.CheckBox, contentDescription = "Insert checklist item", modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("note_attach_image_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Attach image", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Write your note...") },
                minLines = 5,
                maxLines = 12,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("note_content_input")
            )

            // Attached Image Previews
            if (attachedImages.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    attachedImages.forEach { uriStr ->
                        Box(modifier = Modifier.size(92.dp)) {
                            AsyncImage(
                                model = uriStr,
                                contentDescription = "Attached note photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .minimumInteractiveComponentSize()
                                    .size(26.dp)
                                    .clickable { attachedImages = attachedImages - uriStr }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("General", "Work", "Study", "Ideas", "Personal").forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Pin important note", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = isPinned, onCheckedChange = { isPinned = it })
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = ::requestClose) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = ::commitSave,
                    enabled = title.isNotBlank() || content.isNotBlank() || attachedImages.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("save_note_button")
                ) { Text("Save Note") }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Save unsaved changes?") },
            text = { Text("You have unsaved edits in this note. Would you like to save them before closing?") },
            confirmButton = {
                Button(onClick = { showDiscardDialog = false; commitSave() }) {
                    Text("Save Note")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showDiscardDialog = false; onDismiss() }) { Text("Discard") }
                    TextButton(onClick = { showDiscardDialog = false }) { Text("Keep Editing") }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorSheet(
    existing: CalendarEventEntity? = null,
    defaultDateKey: String = TimeUtils.todayDateKey(),
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var dateKey by remember { mutableStateOf(existing?.dateKey ?: defaultDateKey) }
    var startHour by remember { mutableIntStateOf(existing?.startHour ?: 10) }
    var startMinute by remember { mutableIntStateOf(existing?.startMinute ?: 0) }
    var isImportant by remember { mutableStateOf(existing?.isImportant ?: false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (existing == null) "New Event" else "Edit Event", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Event title") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notes / location (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val c = TimeUtils.parseDateKey(dateKey)
                        DatePickerDialog(context, { _, y, m, d ->
                            dateKey = TimeUtils.formatDateKey(Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply { set(y, m, d) }.timeInMillis)
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(dateKey) }
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(context, { _, h, min ->
                            startHour = h
                            startMinute = min
                        }, startHour, startMinute, false).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(TimeUtils.formatTime12h(startHour, startMinute)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Mark as important date", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = isImportant, onCheckedChange = { isImportant = it })
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSave(
                                (existing ?: CalendarEventEntity(title = "", dateKey = dateKey)).copy(
                                    title = title.trim(),
                                    description = description.trim(),
                                    dateKey = dateKey,
                                    startHour = startHour,
                                    startMinute = startMinute,
                                    endHour = (startHour + 1).coerceAtMost(23),
                                    endMinute = startMinute,
                                    isImportant = isImportant
                                )
                            )
                        }
                    },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save Event") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorSheet(
    existing: AlarmEntity? = null,
    initialSmartWake: Boolean = false,
    use24HourClock: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onSaveWithSmartWake: ((AlarmEntity, Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    var label by remember { mutableStateOf(existing?.label ?: "Morning Alarm") }
    var hour by remember { mutableIntStateOf(existing?.hour ?: 6) }
    var minute by remember { mutableIntStateOf(existing?.minute ?: 0) }
    var soundKey by remember { mutableStateOf(existing?.soundKey ?: "alarm") }
    var vibrate by remember { mutableStateOf(existing?.vibrateEnabled ?: true) }
    var smartWake by remember { mutableStateOf(initialSmartWake) }
    var snoozeMinutes by remember { mutableIntStateOf(existing?.snoozeMinutes ?: 5) }
    var selectedDays by remember {
        mutableStateOf(
            existing?.repeatDaysCsv.orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(if (existing == null) "New Alarm" else "Edit Alarm", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Surface(
                onClick = {
                    TimePickerDialog(context, { _, h, min ->
                        hour = h
                        minute = min
                    }, hour, minute, use24HourClock).show()
                },
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        TimeUtils.formatTime(hour, minute, use24HourClock),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Tap to change time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Alarm name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Repeat Days", style = MaterialTheme.typography.titleSmall)
            val days = listOf(
                Calendar.MONDAY to "M",
                Calendar.TUESDAY to "T",
                Calendar.WEDNESDAY to "W",
                Calendar.THURSDAY to "T",
                Calendar.FRIDAY to "F",
                Calendar.SATURDAY to "S",
                Calendar.SUNDAY to "S"
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                days.forEach { (dayInt, letter) ->
                    val active = dayInt in selectedDays
                    Surface(
                        onClick = {
                            selectedDays = if (active) selectedDays - dayInt else selectedDays + dayInt
                        },
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.minimumInteractiveComponentSize().size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                letter,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            SoundPickerSection(
                title = "Alarm Sound / Custom Audio File",
                selectedSoundKey = soundKey,
                builtIns = listOf(
                    "alarm" to "Classic Alarm",
                    "gentle_dawn" to "Gentle Dawn",
                    "bell" to "Twin Bell",
                    "ring" to "Classic Ring",
                    "chime" to "Morning Chime"
                ),
                isAlarm = true,
                onSelectSound = { soundKey = it }
            )
            Text("Snooze Duration", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20).forEach { mins ->
                    FilterChip(selected = snoozeMinutes == mins, onClick = { snoozeMinutes = mins }, label = { Text("$mins min") })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Wake-up", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text("Gradually increase alarm volume over 25s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = smartWake, onCheckedChange = { smartWake = it }, modifier = Modifier.testTag("alarm_smart_wake_switch"))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Vibration", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val updated = (existing ?: AlarmEntity(hour = hour, minute = minute)).copy(
                            label = label.trim().ifBlank { "Alarm" },
                            hour = hour,
                            minute = minute,
                            repeatDaysCsv = selectedDays.sorted().joinToString(","),
                            soundKey = soundKey,
                            vibrateEnabled = vibrate,
                            snoozeMinutes = snoozeMinutes,
                            isEnabled = true
                        )
                        if (onSaveWithSmartWake != null) {
                            onSaveWithSmartWake(updated, smartWake)
                        } else {
                            onSave(updated)
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save Alarm") }
            }
        }
    }
}

@Composable
fun SoundPickerSection(
    title: String,
    selectedSoundKey: String,
    builtIns: List<Pair<String, String>>,
    isAlarm: Boolean,
    onSelectSound: (String) -> Unit
) {
    val context = LocalContext.current
    var isPreviewing by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val persistedKey = CustomRingtoneHelper.importAndPersistCustomAudio(
                context = context,
                uri = uri,
                subDir = if (isAlarm) "alarm_audio" else "reminder_audio"
            )
            onSelectSound(persistedKey)
        }
    }

    DisposableEffect(Unit) {
        onDispose { CustomRingtoneHelper.stopSound() }
    }

    val isCustomSelected = CustomRingtoneHelper.isCustomUri(selectedSoundKey)
    val selectedLabel = remember(selectedSoundKey) {
        CustomRingtoneHelper.labelFor(context, selectedSoundKey)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            builtIns.forEach { (k, label) ->
                FilterChip(
                    selected = selectedSoundKey == k,
                    onClick = {
                        CustomRingtoneHelper.stopSound()
                        isPreviewing = false
                        onSelectSound(k)
                    },
                    label = { Text(label) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    CustomRingtoneHelper.stopSound()
                    isPreviewing = false
                    audioPicker.launch(arrayOf("audio/*"))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("pick_custom_ringtone_button")
            ) {
                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isCustomSelected) selectedLabel else if (isAlarm) "Pick Any Audio File" else "Pick from Mobile",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                IconButton(
                    onClick = {
                        if (isPreviewing) {
                            CustomRingtoneHelper.stopSound()
                            isPreviewing = false
                        } else {
                            CustomRingtoneHelper.playPreview(context, selectedSoundKey, isAlarm = isAlarm)
                            isPreviewing = true
                        }
                    },
                    modifier = Modifier.testTag("preview_ringtone_button")
                ) {
                    Icon(
                        imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPreviewing) "Stop preview" else "Preview sound",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
