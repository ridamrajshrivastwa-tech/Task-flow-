package com.example.ui.components

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.provider.OpenableColumns
import android.widget.Toast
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.NoteRichText
import coil.compose.AsyncImage
import com.example.data.local.AlarmEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.FileAttachmentItem
import com.example.data.local.NoteEntity
import com.example.data.local.NoteMeta
import com.example.data.local.ReminderEntity
import com.example.data.local.SubtaskItem
import com.example.data.local.TaskEntity
import com.example.data.local.TaskMeta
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
    var selectedSoundKey by remember {
        mutableStateOf(
            existing?.soundKey.orEmpty().ifBlank {
                if (defaultSound.isNotBlank() && defaultSound != "default") defaultSound
                else CustomRingtoneHelper.DEFAULT_REMINDER_SOUND
            }
        )
    }
    var previewingSoundKey by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { CustomRingtoneHelper.stopSound() }
    }

    val reminderAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            selectedSoundKey = uri.toString()
        }
    }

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
            Text("Reminder Ringtone", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CustomRingtoneHelper.REMINDER_SOUNDS.forEach { opt ->
                    val selected = selectedSoundKey == opt.key
                    val playing = previewingSoundKey == opt.key
                    Surface(
                        onClick = { selectedSoundKey = opt.key },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(opt.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(opt.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = {
                                    if (playing) {
                                        CustomRingtoneHelper.stopSound()
                                        previewingSoundKey = null
                                    } else {
                                        previewingSoundKey = opt.key
                                        CustomRingtoneHelper.playPreview(context, opt.key, isAlarm = false) {
                                            previewingSoundKey = null
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playing) "Stop preview" else "Preview ${opt.title}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { reminderAudioPicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (CustomRingtoneHelper.isCustomUri(selectedSoundKey)) "Custom Audio Selected (Tap to Change)" else "Choose Custom Audio File")
                }
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { CustomRingtoneHelper.stopSound(); onDismiss() }) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            CustomRingtoneHelper.stopSound()
                            val trigger = TimeUtils.combineDateAndTime(selectedDateKey, selectedHour, selectedMinute)
                            onSave(
                                (existing ?: ReminderEntity(title = "", triggerAtMillis = trigger)).copy(
                                    title = title.trim(),
                                    description = description.trim(),
                                    triggerAtMillis = trigger,
                                    recurrence = recurrence,
                                    priority = priority,
                                    category = category,
                                    soundKey = selectedSoundKey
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
    existingMeta: TaskMeta = TaskMeta(),
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onSaveWithMeta: ((TaskEntity, TaskMeta) -> Unit)? = null
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var priority by remember { mutableStateOf(existing?.priority ?: "MEDIUM") }
    var category by remember { mutableStateOf(existing?.category ?: "Work") }
    var startDateMillis by remember { mutableStateOf(existingMeta.startDateMillis) }
    var dueDateMillis by remember { mutableStateOf(existing?.dueAtMillis) }
    var recurrence by remember { mutableStateOf(existingMeta.recurrence) }
    var isFavorite by remember { mutableStateOf(existingMeta.isFavorite) }
    var isPinned by remember { mutableStateOf(existingMeta.isPinned) }
    var subtasks by remember { mutableStateOf(existingMeta.subtasks) }
    var newSubtaskText by remember { mutableStateOf("") }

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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (existing == null) "New Task" else "Edit Task", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Row {
                    IconButton(onClick = { isFavorite = !isFavorite }) {
                        Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Favorite task", tint = if (isFavorite) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(Icons.Rounded.PushPin, contentDescription = "Pin task", tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val c = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply { startDateMillis?.let { timeInMillis = it } }
                        DatePickerDialog(context, { _, y, m, d ->
                            startDateMillis = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply { set(y, m, d, 9, 0, 0) }.timeInMillis
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(startDateMillis?.let { "Start ${TimeUtils.formatShortDate(it)}" } ?: "Start date", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val c = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply { dueDateMillis?.let { timeInMillis = it } }
                        DatePickerDialog(context, { _, y, m, d ->
                            dueDateMillis = Calendar.getInstance(TimeUtils.INDIA_TIME_ZONE).apply { set(y, m, d, 23, 59, 0) }.timeInMillis
                        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(dueDateMillis?.let { "Due ${TimeUtils.formatShortDate(it)}" } ?: "Deadline", maxLines = 1)
                }
            }
            Text("Priority", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LOW", "MEDIUM", "HIGH", "URGENT").forEach { level ->
                    FilterChip(
                        selected = priority == level,
                        onClick = { priority = level },
                        label = { Text(level.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            Text("Repeat", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("NONE" to "Once", "DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly").forEach { (k, lbl) ->
                    FilterChip(selected = recurrence == k, onClick = { recurrence = k }, label = { Text(lbl) })
                }
            }
            Text("Category Section", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Personal", "School", "Work", "Business", "Shopping", "Health", "Finance", "Study").forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            // Subtasks / Checklist Builder
            Text("Subtasks & Checklist (${subtasks.count { it.done }}/${subtasks.size})", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = newSubtaskText,
                    onValueChange = { newSubtaskText = it },
                    placeholder = { Text("Add checklist step...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    IconButton(onClick = {
                        if (newSubtaskText.isNotBlank()) {
                            subtasks = subtasks + SubtaskItem("st_${System.currentTimeMillis()}_${subtasks.size}", newSubtaskText.trim(), false)
                            newSubtaskText = ""
                        }
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add subtask", tint = Color.White)
                    }
                }
            }
            subtasks.forEach { st ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        subtasks = subtasks.map { if (it.id == st.id) it.copy(done = !it.done) else it }
                    }) {
                        Icon(if (st.done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, contentDescription = "Toggle subtask", tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(st.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    IconButton(onClick = { subtasks = subtasks.filterNot { it.id == st.id } }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove subtask", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val entity = (existing ?: TaskEntity(title = "")).copy(
                                title = title.trim(),
                                description = description.trim(),
                                dueAtMillis = dueDateMillis,
                                priority = priority,
                                category = category
                            )
                            val meta = existingMeta.copy(
                                subtasks = subtasks,
                                startDateMillis = startDateMillis,
                                recurrence = recurrence,
                                isFavorite = isFavorite,
                                isPinned = isPinned
                            )
                            if (onSaveWithMeta != null) onSaveWithMeta(entity, meta) else onSave(entity)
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
    existingMeta: NoteMeta = NoteMeta(),
    onDismiss: () -> Unit,
    onSave: (NoteEntity) -> Unit,
    onSaveWithMeta: ((NoteEntity, NoteMeta) -> Unit)? = null
) {
    val context = LocalContext.current
    val initialTitle = existing?.title ?: ""
    val initialBody = remember(existing) { NoteContentCodec.stripImageTags(existing?.content ?: "") }
    val initialImages = remember(existing) { NoteContentCodec.extractImageUris(existing?.content ?: "") }
    val initialCategory = existing?.category ?: "General"
    val initialPinned = existing?.isPinned ?: false

    var title by remember { mutableStateOf(initialTitle) }
    var contentField by remember { mutableStateOf(TextFieldValue(initialBody, TextRange(initialBody.length))) }
    val content = contentField.text
    var isPreviewMode by remember { mutableStateOf(false) }
    var attachedImages by remember { mutableStateOf(initialImages) }
    var fileAttachments by remember { mutableStateOf(existingMeta.fileAttachments) }
    var folder by remember { mutableStateOf(existingMeta.folder) }
    var tagsText by remember { mutableStateOf(existingMeta.tagsCsv) }
    var isFavorite by remember { mutableStateOf(existingMeta.isFavorite) }
    var category by remember { mutableStateOf(initialCategory) }
    var isPinned by remember { mutableStateOf(initialPinned) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val voiceDictationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val nextText = if (content.isBlank()) spoken else "$content $spoken"
                contentField = TextFieldValue(nextText, TextRange(nextText.length))
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            var displayName = "Document"
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) displayName = c.getString(0) ?: "Document"
                }
            }
            fileAttachments = (fileAttachments + FileAttachmentItem(uri.toString(), displayName)).distinctBy { it.uri }
        }
    }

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
        attachedImages != initialImages || category != initialCategory || isPinned != initialPinned ||
        fileAttachments != existingMeta.fileAttachments || isFavorite != existingMeta.isFavorite ||
        tagsText != existingMeta.tagsCsv

    fun requestClose() {
        if (hasUnsavedChanges && (title.isNotBlank() || content.isNotBlank() || attachedImages.isNotEmpty())) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    fun commitSave() {
        if (title.isNotBlank() || content.isNotBlank() || attachedImages.isNotEmpty()) {
            val entity = (existing ?: NoteEntity(title = "", content = "")).copy(
                title = title.trim().ifBlank { "Untitled Note" },
                content = NoteContentCodec.buildContent(content, attachedImages),
                category = category,
                isPinned = isPinned
            )
            val meta = existingMeta.copy(
                isFavorite = isFavorite,
                folder = folder.trim().ifBlank { "General" },
                tagsCsv = tagsText.trim(),
                fileAttachments = fileAttachments
            )
            if (onSaveWithMeta != null) onSaveWithMeta(entity, meta) else onSave(entity)
        }
    }

    val headingColor = MaterialTheme.colorScheme.primary
    val markerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val baseTextColor = MaterialTheme.colorScheme.onSurface
    val editorVisualTransformation = remember(headingColor, markerColor) {
        NoteRichText.editorVisualTransformation(headingColor = headingColor, markerColor = markerColor)
    }

    val currentLinePrefixCheck = remember(contentField) {
        val t = contentField.text
        val s = minOf(contentField.selection.start, contentField.selection.end).coerceIn(0, t.length)
        val lineStart = t.lastIndexOf('\n', (s - 1).coerceAtLeast(0)).let { if (s == 0 || it == -1) 0 else it + 1 }
        val lineEnd = t.indexOf('\n', s).let { if (it == -1) t.length else it }
        t.substring(lineStart, lineEnd).trimStart()
    }
    val isHeadingActive = currentLinePrefixCheck.startsWith("# ") || currentLinePrefixCheck.startsWith("## ") || currentLinePrefixCheck.startsWith("### ")
    val isBulletActive = currentLinePrefixCheck.startsWith("• ")
    val isChecklistActive = currentLinePrefixCheck.startsWith("☐ ") || currentLinePrefixCheck.startsWith("☑ ") || currentLinePrefixCheck.startsWith("- [ ] ") || currentLinePrefixCheck.startsWith("- [x] ")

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
                                contentField = TextFieldValue(tmpl.body, TextRange(tmpl.body.length))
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

            // Rich Text Formatting Toolbar + Photo Picker + Preview Toggle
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
                    IconButton(
                        onClick = {
                            isPreviewMode = false
                            contentField = NoteRichText.applyInlineFormat(contentField, "**", "bold text")
                        },
                        modifier = Modifier.testTag("note_format_bold")
                    ) {
                        Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            isPreviewMode = false
                            contentField = NoteRichText.applyInlineFormat(contentField, "_", "italic text")
                        },
                        modifier = Modifier.testTag("note_format_italic")
                    ) {
                        Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            isPreviewMode = false
                            contentField = NoteRichText.toggleLinePrefix(contentField, "# ")
                        },
                        modifier = Modifier.testTag("note_format_heading")
                    ) {
                        Icon(
                            Icons.Rounded.Title,
                            contentDescription = "Toggle heading",
                            tint = if (isHeadingActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            isPreviewMode = false
                            contentField = NoteRichText.toggleLinePrefix(contentField, "• ")
                        },
                        modifier = Modifier.testTag("note_format_bullet")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = "Toggle bullet list",
                            tint = if (isBulletActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            isPreviewMode = false
                            contentField = NoteRichText.toggleLinePrefix(contentField, "☐ ")
                        },
                        modifier = Modifier.testTag("note_format_checklist")
                    ) {
                        Icon(
                            Icons.Rounded.CheckBox,
                            contentDescription = "Toggle checklist",
                            tint = if (isChecklistActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("note_attach_image_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = "Attach image", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { filePicker.launch(arrayOf("*/*")) }
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = "Attach file", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Dictate your note...")
                                }
                                voiceDictationLauncher.launch(intent)
                            }.onFailure {
                                Toast.makeText(context, "Voice dictation is not available on this device.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice to text", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { isFavorite = !isFavorite }) {
                        Icon(
                            if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite note",
                            tint = if (isFavorite) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (hasUnsavedChanges) "Draft • ${content.split(Regex("\\s+")).count { it.isNotBlank() }} words"
                    else "Select text or tap B / I / H to format live",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !isPreviewMode,
                        onClick = { isPreviewMode = false },
                        label = { Text("Edit") },
                        modifier = Modifier.testTag("note_mode_edit")
                    )
                    FilterChip(
                        selected = isPreviewMode,
                        onClick = { isPreviewMode = true },
                        label = { Text("Preview") },
                        modifier = Modifier.testTag("note_mode_preview")
                    )
                }
            }

            if (isPreviewMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("note_preview_surface")
                ) {
                    val rendered = remember(content, headingColor, baseTextColor) {
                        NoteRichText.renderMarkdown(
                            text = content.ifBlank { "_Nothing to preview yet. Switch to Edit to start writing._" },
                            headingColor = headingColor,
                            baseColor = baseTextColor
                        )
                    }
                    Text(
                        text = rendered,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                OutlinedTextField(
                    value = contentField,
                    onValueChange = { contentField = it },
                    label = { Text("Write your note...") },
                    minLines = 5,
                    maxLines = 12,
                    visualTransformation = editorVisualTransformation,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("note_content_input")
                )
            }

            OutlinedTextField(
                value = tagsText,
                onValueChange = { tagsText = it },
                label = { Text("Tags (comma-separated, e.g. exam, ideas)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (fileAttachments.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fileAttachments.forEach { file ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                            modifier = Modifier.minimumInteractiveComponentSize().clickable {
                                runCatching {
                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(file.uri), context.contentResolver.getType(Uri.parse(file.uri)) ?: "*/*")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(viewIntent)
                                }.onFailure {
                                    Toast.makeText(context, "No app found to open ${file.displayName}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                            ) {
                                Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Text(file.displayName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                IconButton(
                                    onClick = { fileAttachments = fileAttachments.filterNot { it.uri == file.uri } }
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove ${file.displayName}", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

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
                    FilterChip(selected = category == cat, onClick = { category = cat; folder = cat }, label = { Text(cat) })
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
    var vibrate by remember { mutableStateOf(existing?.vibrateEnabled ?: true) }
    var smartWake by remember { mutableStateOf(initialSmartWake) }
    var snoozeMinutes by remember { mutableIntStateOf(existing?.snoozeMinutes ?: 5) }
    var selectedSoundKey by remember {
        mutableStateOf(existing?.soundKey.orEmpty().ifBlank { CustomRingtoneHelper.DEFAULT_ALARM_SOUND })
    }
    var previewingSoundKey by remember { mutableStateOf<String?>(null) }
    var selectedDays by remember {
        mutableStateOf(
            existing?.repeatDaysCsv.orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        )
    }

    DisposableEffect(Unit) {
        onDispose { CustomRingtoneHelper.stopSound() }
    }

    val alarmAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            selectedSoundKey = uri.toString()
        }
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
            Text("Snooze Duration", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20).forEach { mins ->
                    FilterChip(selected = snoozeMinutes == mins, onClick = { snoozeMinutes = mins }, label = { Text("$mins min") })
                }
            }
            Text("Alarm Ringtone", style = MaterialTheme.typography.titleSmall)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CustomRingtoneHelper.ALARM_SOUNDS.forEach { opt ->
                    val selected = selectedSoundKey == opt.key
                    val playing = previewingSoundKey == opt.key
                    Surface(
                        onClick = { selectedSoundKey = opt.key },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(opt.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(opt.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = {
                                    if (playing) {
                                        CustomRingtoneHelper.stopSound()
                                        previewingSoundKey = null
                                    } else {
                                        previewingSoundKey = opt.key
                                        CustomRingtoneHelper.playPreview(context, opt.key, isAlarm = true) {
                                            previewingSoundKey = null
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playing) "Stop preview" else "Preview ${opt.title}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { alarmAudioPicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (CustomRingtoneHelper.isCustomUri(selectedSoundKey)) "Custom Audio Selected (Tap to Change)" else "Choose Any Audio File from Phone")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Wake-up", style = MaterialTheme.typography.bodyLarge)
                    Text("Gradually raise ringtone volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = smartWake, onCheckedChange = { smartWake = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Vibration", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { CustomRingtoneHelper.stopSound(); onDismiss() }) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        CustomRingtoneHelper.stopSound()
                        val updated = (existing ?: AlarmEntity(hour = hour, minute = minute)).copy(
                            label = label.trim().ifBlank { "Alarm" },
                            hour = hour,
                            minute = minute,
                            repeatDaysCsv = selectedDays.sorted().joinToString(","),
                            soundKey = selectedSoundKey,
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
