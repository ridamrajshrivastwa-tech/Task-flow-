package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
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
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TaskAlt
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BrahmastraAnalytics
import com.example.data.local.HabitEntity
import com.example.data.local.HabitLogEntity
import com.example.data.local.HabitMeta
import com.example.data.local.NoteEntity
import com.example.data.local.NoteMeta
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
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.taskFlowHeroGradient
import com.example.util.NotePdfExporter
import com.example.util.NoteRichText
import com.example.util.TimeUtils
import java.util.Calendar

private fun noteCategoryPalette(category: String, isDark: Boolean): Pair<Color, Color> {
    val accent = when (category.lowercase()) {
        "work" -> ElectricBlue
        "study" -> IndigoAccent
        "ideas" -> WarningAmber
        "personal" -> TealAccent
        else -> VioletAccent
    }
    val softBg = accent.copy(alpha = if (isDark) 0.14f else 0.08f)
    return accent to softBg
}

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    noteMetaMap: Map<Int, NoteMeta> = emptyMap(),
    privateNotePin: String = "",
    lockedNoteIds: Set<Int> = emptySet(),
    onSetPrivatePin: (String) -> Unit = {},
    onToggleNoteLock: (Int) -> Unit = {},
    onSave: (NoteEntity) -> Unit,
    onSaveWithMeta: ((NoteEntity, NoteMeta) -> Unit)? = null,
    onUpdateNoteMeta: ((Int, NoteMeta) -> Unit)? = null,
    onConvertNoteToTask: ((NoteEntity, String?) -> Unit)? = null,
    onAttachReminder: ((String, String, String) -> Unit)? = null,
    onTogglePin: (NoteEntity) -> Unit,
    onDelete: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var summaryNote by remember { mutableStateOf<NoteEntity?>(null) }
    var pdfExportNote by remember { mutableStateOf<NoteEntity?>(null) }
    var pinDialogNote by remember { mutableStateOf<NoteEntity?>(null) }
    var pinDialogMode by remember { mutableStateOf("UNLOCK") }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val note = pdfExportNote
        pdfExportNote = null
        if (uri != null && note != null) {
            val clean = NoteContentCodec.stripImageTags(note.content)
            scope.launch {
                val result = NotePdfExporter.exportNoteToUri(
                    context = context,
                    uri = uri,
                    title = note.title,
                    category = note.category,
                    body = clean,
                    updatedAtMillis = note.updatedAtMillis
                )
                if (result.isSuccess) {
                    Toast.makeText(context, "Exported \"${note.title}\" as PDF", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "PDF export failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    val pinnedCount = remember(notes) { notes.count { it.isPinned } }

    val filtered = remember(notes, noteMetaMap, query, categoryFilter) {
        notes.filter { n ->
            val meta = noteMetaMap[n.id] ?: NoteMeta()
            val qOk = query.isBlank() ||
                n.title.contains(query, true) ||
                n.content.contains(query, true) ||
                meta.tagsCsv.contains(query, true)
            val cOk = when (categoryFilter) {
                "All" -> true
                "Favorites" -> meta.isFavorite
                else -> n.category == categoryFilter
            }
            qOk && cOk
        }.sortedWith(
            compareByDescending<NoteEntity> { it.isPinned }
                .thenByDescending { noteMetaMap[it.id]?.isFavorite == true }
                .thenByDescending { it.updatedAtMillis }
        )
    }

    val quickTemplates = remember {
        listOf(
            NoteEntity(title = "Meeting Notes", content = "# Agenda\n• \n\n# Action Items\n☐ Send follow-up summary", category = "Work"),
            NoteEntity(title = "Daily Plan", content = "# Top 3 Goals\n☐ \n☐ \n☐ ", category = "Personal"),
            NoteEntity(title = "Study Sheet", content = "# Topic\n\n# Key Points\n• ", category = "Study"),
            NoteEntity(title = "Fresh Idea", content = "# Concept\n\n# Why it matters\n• ", category = "Ideas")
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "Smart Notebooks",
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
                    placeholder = { Text("Search notebooks, #tags, checklists...") },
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
                    listOf("All", "Favorites", "General", "Work", "Study", "Ideas", "Personal").forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = cat },
                            label = { Text(cat) },
                            leadingIcon = if (cat == "Favorites") {
                                { Icon(Icons.Rounded.Star, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(15.dp)) }
                            } else null
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.EditNote,
                        title = "No matching notes",
                        subtitle = "Create notes with voice dictation, interactive checklists, files, PDF export, and AI summaries.",
                        buttonLabel = "New Note",
                        onButtonClick = { editing = null; showEditor = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { note ->
                    val meta = noteMetaMap[note.id] ?: NoteMeta()
                    val (accent, softBg) = noteCategoryPalette(note.category, isDark)
                    val isLocked = note.id in lockedNoteIds
                    val images = remember(note.content) { NoteContentCodec.extractImageUris(note.content) }
                    val cleanBody = remember(note.content) { NoteContentCodec.stripImageTags(note.content) }
                    val tags = remember(meta.tagsCsv) {
                        meta.tagsCsv.split(",").map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }
                    }
                    val checklistEntries = remember(note.content) {
                        note.content.lines().mapIndexedNotNull { idx, line ->
                            val t = line.trimStart()
                            when {
                                t.startsWith("☐ ") -> Triple(idx, false, t.removePrefix("☐ ").trim())
                                t.startsWith("☑ ") -> Triple(idx, true, t.removePrefix("☑ ").trim())
                                t.startsWith("- [ ] ") -> Triple(idx, false, t.removePrefix("- [ ] ").trim())
                                t.startsWith("- [x] ") -> Triple(idx, true, t.removePrefix("- [x] ").trim())
                                else -> null
                            }
                        }
                    }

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
                            Column(modifier = Modifier.weight(1f).padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            if (meta.isFavorite) {
                                                Icon(Icons.Rounded.Star, contentDescription = "Favorite", tint = WarningAmber, modifier = Modifier.size(16.dp))
                                            }
                                            Text(
                                                note.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.horizontalScroll(rememberScrollState())
                                        ) {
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
                                            if (!isLocked && meta.fileAttachments.isNotEmpty()) {
                                                AccentBadge("${meta.fileAttachments.size} file${if (meta.fileAttachments.size > 1) "s" else ""}", TealAccent, icon = Icons.Rounded.AttachFile)
                                            }
                                            tags.take(3).forEach { tag ->
                                                AccentBadge("#$tag", VioletAccent, icon = Icons.Rounded.Tag)
                                            }
                                        }
                                    }
                                    if (onUpdateNoteMeta != null) {
                                        IconButton(onClick = { onUpdateNoteMeta(note.id, meta.copy(isFavorite = !meta.isFavorite)) }) {
                                            Icon(
                                                if (meta.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                contentDescription = "Favorite note",
                                                tint = if (meta.isFavorite) WarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onTogglePin(note) }) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                                            tint = if (note.isPinned) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDelete(note.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                                    }
                                }

                                if (isLocked) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Private note protected by PIN. Tap to unlock.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    if (cleanBody.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        val bodyColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        val styledBody = remember(cleanBody, accent, bodyColor) {
                                            NoteRichText.renderMarkdown(
                                                text = cleanBody,
                                                headingColor = accent,
                                                baseColor = bodyColor
                                            )
                                        }
                                        Text(
                                            text = styledBody,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = bodyColor,
                                            maxLines = if (checklistEntries.isEmpty()) 4 else 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (checklistEntries.isNotEmpty()) {
                                        Spacer(Modifier.height(6.dp))
                                        checklistEntries.take(4).forEach { (lineIdx, checked, label) ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        val updated = BrahmastraAnalytics.toggleChecklistLine(note.content, lineIdx)
                                                        onSave(note.copy(content = updated, updatedAtMillis = System.currentTimeMillis()))
                                                    }
                                                    .padding(vertical = 3.dp, horizontal = 2.dp)
                                            ) {
                                                Icon(
                                                    if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                    contentDescription = "Toggle checklist item",
                                                    tint = if (checked) SuccessEmerald else accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                                                    color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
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

                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Updated ${TimeUtils.formatShortDateTime(note.updatedAtMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!isLocked) {
                                            IconButton(onClick = { summaryNote = note }) {
                                                Icon(Icons.Rounded.Summarize, contentDescription = "AI summary & actions", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            }
                                            if (onConvertNoteToTask != null) {
                                                IconButton(onClick = {
                                                    onConvertNoteToTask(note, null)
                                                    Toast.makeText(context, "Created task from \"${note.title}\"", Toast.LENGTH_SHORT).show()
                                                }) {
                                                    Icon(Icons.Rounded.TaskAlt, contentDescription = "Convert note to task", tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            if (onAttachReminder != null) {
                                                IconButton(onClick = {
                                                    onAttachReminder(note.title, cleanBody.take(120), note.category)
                                                    Toast.makeText(context, "Reminder attached", Toast.LENGTH_SHORT).show()
                                                }) {
                                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "Attach reminder", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            IconButton(onClick = {
                                                pdfExportNote = note
                                                val safeName = note.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "note" }
                                                pdfLauncher.launch("$safeName.pdf")
                                            }) {
                                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Export note to PDF", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(onClick = {
                                            pinInput = ""
                                            pinError = ""
                                            pinDialogMode = if (privateNotePin.isBlank()) "SETUP" else "TOGGLE_LOCK"
                                            pinDialogNote = note
                                        }) {
                                            Icon(
                                                imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = if (isLocked) "Unlock note" else "Lock note",
                                                tint = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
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

    summaryNote?.let { target ->
        val clean = NoteRichText.stripMarkdown(NoteContentCodec.stripImageTags(target.content))
        val summaryText = remember(target) { BrahmastraAnalytics.smartSummarizeNote(target.title, clean) }
        val actionItems = remember(target) { BrahmastraAnalytics.extractActionItems(clean) }
        AlertDialog(
            onDismissRequest = { summaryNote = null },
            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Smart Summary & Actions", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(summaryText, style = MaterialTheme.typography.bodyMedium)
                    if (actionItems.isNotEmpty() && onConvertNoteToTask != null) {
                        Text("Action Items (tap to add as Task):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        actionItems.forEach { action ->
                            Surface(
                                onClick = {
                                    onConvertNoteToTask(target, action)
                                    Toast.makeText(context, "Added task: $action", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessEmerald.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                                    Text(action, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            },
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
        val currentMeta = editing?.takeIf { it.id != 0 }?.let { noteMetaMap[it.id] } ?: NoteMeta()
        NoteEditorSheet(
            existing = editing,
            existingMeta = currentMeta,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                onSave(if (editing?.id == 0) saved.copy(id = 0) else saved)
                showEditor = false
            },
            onSaveWithMeta = if (onSaveWithMeta != null) {
                { saved, meta ->
                    onSaveWithMeta(if (editing?.id == 0) saved.copy(id = 0) else saved, meta)
                    showEditor = false
                }
            } else null
        )
    }
}

private data class HabitAchievement(
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val color: Color
)

private val SMART_HABIT_SUGGESTIONS = listOf(
    Triple("Drink 8 Glasses Water", "Health", "Stay hydrated throughout the day"),
    Triple("Read 20 Minutes", "Study", "Daily reading for growth"),
    Triple("Walk 30 Minutes", "Fitness", "Fresh air & light cardio"),
    Triple("Meditate 10 Minutes", "Wellness", "Calm breathing & mindfulness")
)

@Composable
fun HabitTrackerScreen(
    habits: List<HabitEntity>,
    logs: List<HabitLogEntity>,
    habitMetaMap: Map<Int, HabitMeta> = emptyMap(),
    onSaveHabit: (HabitEntity) -> Unit,
    onSaveHabitWithMeta: ((HabitEntity, HabitMeta) -> Unit)? = null,
    onAttachReminder: ((String, String) -> Unit)? = null,
    onCreateTaskFromHabit: ((HabitEntity) -> Unit)? = null,
    onDeleteHabit: (Int) -> Unit,
    onToggleLog: (Int, String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntity?>(null) }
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

    val bestCurrentStreak = remember(habits, logs) {
        habits.maxOfOrNull { h ->
            TimeUtils.computeStreak(logs.filter { it.habitId == h.id && it.completed }.map { it.dateKey }.toSet())
        } ?: 0
    }
    val bestLongestStreak = remember(habits, logs) {
        habits.maxOfOrNull { h ->
            BrahmastraAnalytics.computeLongestStreak(logs.filter { it.habitId == h.id && it.completed }.map { it.dateKey }.toSet())
        } ?: 0
    }

    val weeklyCounts = remember(logs, last7Days) {
        last7Days.map { dKey -> logs.count { it.dateKey == dKey && it.completed } }
    }

    val positiveInsight = remember(habits.size, doneTodayCount, bestCurrentStreak) {
        when {
            habits.isEmpty() -> "Start small — even one 5-minute daily habit builds real momentum."
            doneTodayCount == habits.size -> "Amazing! Every habit is complete today. You are building an unstoppable routine."
            doneTodayCount > 0 -> "Great progress! $doneTodayCount done today — keep going at your own pace."
            bestCurrentStreak >= 3 -> "You've reached a $bestCurrentStreak-day streak! Check in whenever you're ready today."
            else -> "Every check-in counts. No guilt for missed days — today is a fresh start!"
        }
    }

    val achievements = remember(bestLongestStreak, monthlyDone) {
        listOf(
            HabitAchievement("First Step", "1+ habit logged", monthlyDone >= 1, SuccessEmerald),
            HabitAchievement("3-Day Spark", "3-day streak", bestLongestStreak >= 3, WarningAmber),
            HabitAchievement("Week Warrior", "7-day streak", bestLongestStreak >= 7, ElectricBlue),
            HabitAchievement("30-Day Pro", "20+ check-ins", monthlyDone >= 20, VioletAccent)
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
                    IconButton(onClick = { editingHabit = null; showAddDialog = true }) {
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
                            Text("$monthlyDone check-ins in last 30 days", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(13.dp))
                                        Spacer(Modifier.width(3.dp))
                                        Text("Now: ${bestCurrentStreak}d", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                                Surface(color = Color.White.copy(alpha = 0.2f), shape = CircleShape) {
                                    Text(
                                        "Best: ${bestLongestStreak}d",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Positive Encouragement Banner
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SuccessEmerald.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                        Text(positiveInsight, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // Weekly Completion Bar Chart
            if (habits.isNotEmpty()) {
                item {
                    val maxBar = (weeklyCounts.maxOrNull() ?: 1).coerceAtLeast(habits.size.coerceAtLeast(1))
                    val barColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    StyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Weekly Progress Chart", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                AccentBadge("${weeklyCounts.sum()} check-ins", ElectricBlue)
                            }
                            Spacer(Modifier.height(12.dp))
                            Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                                val count = last7Days.size
                                val slotW = size.width / count
                                val barW = (slotW * 0.48f).coerceAtMost(28.dp.toPx())
                                last7Days.forEachIndexed { i, _ ->
                                    val x = i * slotW + (slotW - barW) / 2f
                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset(x, 0f),
                                        size = Size(barW, size.height),
                                        cornerRadius = CornerRadius(6.dp.toPx())
                                    )
                                    val ratio = (weeklyCounts[i].toFloat() / maxBar.toFloat()).coerceIn(0f, 1f)
                                    val filledH = size.height * ratio
                                    if (filledH > 0f) {
                                        drawRoundRect(
                                            color = if (i == count - 1) SuccessEmerald else barColor,
                                            topLeft = Offset(x, size.height - filledH),
                                            size = Size(barW, filledH),
                                            cornerRadius = CornerRadius(6.dp.toPx())
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                last7Days.forEachIndexed { idx, dKey ->
                                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            TimeUtils.formatDayLetter(dKey),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (dKey == todayKey) FontWeight.Bold else FontWeight.Normal,
                                            color = if (dKey == todayKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "${weeklyCounts[idx]}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Smart Habit Suggestions Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Habit Ideas", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SMART_HABIT_SUGGESTIONS.forEach { (title, cat, desc) ->
                            val alreadyAdded = habits.any { it.name.equals(title, ignoreCase = true) }
                            Surface(
                                onClick = {
                                    if (!alreadyAdded) {
                                        val h = HabitEntity(name = title)
                                        val m = HabitMeta(description = desc, category = cat, challengeDays = 7)
                                        if (onSaveHabitWithMeta != null) onSaveHabitWithMeta(h, m) else onSaveHabit(h)
                                        Toast.makeText(context, "Added \"$title\"", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (alreadyAdded) SuccessEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (alreadyAdded) SuccessEmerald.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        if (alreadyAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = if (alreadyAdded) SuccessEmerald else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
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
                                    Text(badge.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        subtitle = "Tap a quick habit idea above or create your own custom 7-day or 30-day challenge.",
                        buttonLabel = "Add Habit",
                        onButtonClick = { editingHabit = null; showAddDialog = true }
                    )
                }
            } else {
                items(habits, key = { it.id }) { habit ->
                    val meta = habitMetaMap[habit.id] ?: HabitMeta()
                    val completedKeys = logs.filter { it.habitId == habit.id && it.completed }.map { it.dateKey }.toSet()
                    val doneToday = todayKey in completedKeys
                    val streak = TimeUtils.computeStreak(completedKeys)
                    val longest = BrahmastraAnalytics.computeLongestStreak(completedKeys)
                    val weekDone = last7Days.count { it in completedKeys }
                    val monthDone = last30Days.count { it in completedKeys }
                    val pct30 = ((monthDone.toFloat() / 30f) * 100f).toInt().coerceIn(0, 100)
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
                                    if (meta.description.isNotBlank()) {
                                        Text(
                                            meta.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        AccentBadge("$streak day", WarningAmber, icon = Icons.Rounded.LocalFireDepartment)
                                        AccentBadge("Best $longest", VioletAccent)
                                        AccentBadge("$pct30%", ElectricBlue)
                                        if (meta.challengeDays > 0) {
                                            AccentBadge("${meta.challengeDays}d Challenge", SuccessEmerald)
                                        }
                                    }
                                }
                                IconButton(onClick = { editingHabit = habit; showAddDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit habit", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { expandedHabitId = if (isExpanded) null else habit.id }) {
                                    Icon(
                                        if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle 30-day calendar"
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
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
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("$weekDone/7 this week • ${meta.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row {
                                    if (onAttachReminder != null) {
                                        IconButton(onClick = {
                                            onAttachReminder(habit.name, meta.description.ifBlank { "Daily habit check-in" })
                                            Toast.makeText(context, "Daily reminder added for \"${habit.name}\"", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(Icons.Rounded.NotificationsActive, contentDescription = "Create reminder for habit", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (onCreateTaskFromHabit != null) {
                                        IconButton(onClick = {
                                            onCreateTaskFromHabit(habit)
                                            Toast.makeText(context, "Recurring task created", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(Icons.Rounded.TaskAlt, contentDescription = "Create task from habit", tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = { onDeleteHabit(habit.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete habit", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(top = 10.dp)) {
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
        val prevMeta = editingHabit?.let { habitMetaMap[it.id] } ?: HabitMeta()
        var name by remember(editingHabit) { mutableStateOf(editingHabit?.name ?: "") }
        var description by remember(editingHabit) { mutableStateOf(prevMeta.description) }
        var category by remember(editingHabit) { mutableStateOf(prevMeta.category) }
        var challengeDays by remember(editingHabit) { mutableIntStateOf(prevMeta.challengeDays) }
        var goalTarget by remember(editingHabit) { mutableIntStateOf(prevMeta.goalTarget.coerceAtLeast(1)) }
        var selectedDays by remember(editingHabit) {
            mutableStateOf(
                prevMeta.scheduleDaysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
                    .ifEmpty { setOf(1, 2, 3, 4, 5, 6, 7) }
            )
        }
        val dayLabels = listOf(
            Calendar.MONDAY to "M", Calendar.TUESDAY to "T", Calendar.WEDNESDAY to "W",
            Calendar.THURSDAY to "T", Calendar.FRIDAY to "F", Calendar.SATURDAY to "S", Calendar.SUNDAY to "S"
        )

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingHabit = null },
            title = { Text(if (editingHabit == null) "New Habit" else "Edit Habit", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Habit name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description / why it matters") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Health", "Fitness", "Study", "Wellness", "Work", "Personal").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    Text("Schedule Days", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        dayLabels.forEach { (dayInt, letter) ->
                            val active = dayInt in selectedDays
                            Surface(
                                onClick = {
                                    selectedDays = if (active && selectedDays.size > 1) selectedDays - dayInt else selectedDays + dayInt
                                },
                                shape = CircleShape,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(letter, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Text("Challenge Goal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Open", 7 to "7-Day", 30 to "30-Day").forEach { (days, lbl) ->
                            FilterChip(selected = challengeDays == days, onClick = { challengeDays = days }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val entity = (editingHabit ?: HabitEntity(name = name.trim())).copy(name = name.trim())
                            val meta = HabitMeta(
                                description = description.trim(),
                                category = category,
                                scheduleDaysCsv = selectedDays.sorted().joinToString(","),
                                goalTarget = goalTarget,
                                challengeDays = challengeDays
                            )
                            if (onSaveHabitWithMeta != null) onSaveHabitWithMeta(entity, meta) else onSaveHabit(entity)
                            showAddDialog = false
                            editingHabit = null
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text(if (editingHabit == null) "Create" else "Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false; editingHabit = null }) { Text("Cancel") } }
        )
    }
}
