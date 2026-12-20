package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.BackupSnapshot
import com.example.data.cloud.SyncBannerState
import com.example.data.cloud.SyncRules
import com.example.data.cloud.SyncStatus
import com.example.data.local.RecentlyDeletedEntity
import com.example.ui.components.AccentBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.DangerRose
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.util.TimeUtils
import kotlinx.coroutines.launch

@Composable
fun RecoveryCentreScreen(
    syncState: SyncBannerState,
    autoBackupEnabled: Boolean,
    recentlyDeleted: List<RecentlyDeletedEntity>,
    backups: List<BackupSnapshot>,
    activeCountsLabel: String,
    onPullCloudNow: suspend () -> Result<Int>,
    onCreateBackup: suspend () -> Result<BackupSnapshot>,
    onRestoreBackup: suspend (BackupSnapshot) -> Result<Int>,
    onRestoreDeletedItem: suspend (String) -> Boolean,
    onRestoreAllDeleted: suspend () -> Int,
    onPermanentDeleteItem: suspend (String) -> Unit,
    onExportJson: (suspend () -> String)? = null,
    onRestoreJson: (suspend (String) -> Int)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var isWorking by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<RecentlyDeletedEntity?>(null) }
    var pendingRestoreBackup by remember { mutableStateOf<BackupSnapshot?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val exporter = onExportJson ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                try {
                    isWorking = true
                    val json = exporter()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    Toast.makeText(context, "TaskFlow backup exported!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                } finally {
                    isWorking = false
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val restorer = onRestoreJson ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                try {
                    isWorking = true
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    val count = restorer(text)
                    Toast.makeText(context, "Restored $count item(s) from backup!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Restore failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                } finally {
                    isWorking = false
                }
            }
        }
    }

    val nowMs = System.currentTimeMillis()
    val validDeleted = remember(recentlyDeleted) {
        SyncRules.filterWithinRetentionWindow(recentlyDeleted, nowMs)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "Recovery Centre",
            subtitle = "30-day trash retention & JSON backups",
            onBack = onBack
        )

        // Hero Workspace Protection Summary Card
        SyncStatusSummaryCard(
            deletedCount = validDeleted.size,
            backupCount = backups.size,
            isWorking = isWorking,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Spacer(Modifier.height(12.dp))

        // Pill Tab Switcher with preserved testTags
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                RecoveryTabPill("Deleted (${validDeleted.size})", selectedTab == 0, "recovery_tab_deleted", Modifier.weight(1f)) { selectedTab = 0 }
                RecoveryTabPill("Workspace", selectedTab == 1, "recovery_tab_cloud", Modifier.weight(1f)) { selectedTab = 1 }
                RecoveryTabPill("Backups (${backups.size})", selectedTab == 2, "recovery_tab_backups", Modifier.weight(1f)) { selectedTab = 2 }
            }
        }

        when (selectedTab) {
            0 -> RecentlyDeletedTab(
                items = validDeleted,
                nowMs = nowMs,
                isWorking = isWorking,
                onRestoreOne = { item ->
                    scope.launch {
                        isWorking = true
                        val ok = onRestoreDeletedItem(item.recordId)
                        isWorking = false
                        Toast.makeText(context, if (ok) "Restored \"${item.title}\"" else "Could not restore item", Toast.LENGTH_SHORT).show()
                    }
                },
                onRestoreAll = {
                    scope.launch {
                        isWorking = true
                        val count = onRestoreAllDeleted()
                        isWorking = false
                        Toast.makeText(context, "Restored $count item(s)", Toast.LENGTH_SHORT).show()
                    }
                },
                onRequestPermanentDelete = { pendingDeleteItem = it }
            )
            1 -> CloudRecoveryTab(
                activeCountsLabel = activeCountsLabel,
                isWorking = isWorking,
                onExportJson = { exportLauncher.launch("taskflow_backup.json") },
                onRestoreJson = { restoreLauncher.launch(arrayOf("application/json", "*/*")) }
            )
            2 -> BackupHistoryTab(
                backups = backups,
                isWorking = isWorking,
                onExportJson = { exportLauncher.launch("taskflow_backup.json") },
                onRestoreJson = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                onRequestRestore = { pendingRestoreBackup = it }
            )
        }
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete Permanently?") },
            text = { Text("This will permanently remove \"${item.title}\" from both this device and your cloud account. This cannot be undone.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        pendingDeleteItem = null
                        scope.launch {
                            onPermanentDeleteItem(item.recordId)
                            Toast.makeText(context, "Permanently deleted", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteItem = null }) { Text("Cancel") } }
        )
    }

    pendingRestoreBackup?.let { backup ->
        AlertDialog(
            onDismissRequest = { pendingRestoreBackup = null },
            icon = { Icon(Icons.Rounded.History, contentDescription = null, tint = RoyalBlue) },
            title = { Text("Restore Backup Version?") },
            text = {
                val whenStr = backup.createdAt?.toDate()?.time?.let { TimeUtils.formatShortDateTime(it) } ?: "Unknown time"
                Text("Restore ${backup.itemCount} item(s) from \"${backup.label}\" ($whenStr)? Matching items will be restored and synced to your account.")
            },
            confirmButton = {
                Button(onClick = {
                    val target = backup
                    pendingRestoreBackup = null
                    scope.launch {
                        isWorking = true
                        val res = onRestoreBackup(target)
                        isWorking = false
                        res.onSuccess { c ->
                            Toast.makeText(context, "Restored $c item(s) from backup", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.localizedMessage ?: "Restore failed", Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreBackup = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun RecoveryTabPill(label: String, selected: Boolean, testTag: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.minimumInteractiveComponentSize().testTag(testTag)
    ) {
        Box(modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SyncStatusSummaryCard(
    deletedCount: Int,
    backupCount: Int,
    isWorking: Boolean,
    modifier: Modifier = Modifier
) {
    GradientHeroCard(
        colors = listOf(Color(0xFF065F46), SuccessEmerald),
        cornerRadius = 24.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                if (isWorking) {
                    CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp), color = Color.White)
                } else {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Protected on This Device",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "$deletedCount in 30-day trash • $backupCount snapshot(s) • JSON backup ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
private fun RecentlyDeletedTab(
    items: List<RecentlyDeletedEntity>,
    nowMs: Long,
    isWorking: Boolean,
    onRestoreOne: (RecentlyDeletedEntity) -> Unit,
    onRestoreAll: () -> Unit,
    onRequestPermanentDelete: (RecentlyDeletedEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (items.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Deleted items are kept for 30 days",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onRestoreAll,
                        enabled = !isWorking,
                        modifier = Modifier.testTag("recovery_restore_all_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore All", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (items.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.RestoreFromTrash,
                    title = "Recently Deleted is empty",
                    subtitle = "Deleted notes, reminders, tasks, events, and habits stay here safely for 30 days before permanent removal.",
                    buttonLabel = null,
                    onButtonClick = null
                )
            }
        } else {
            items(items, key = { it.recordId }) { item ->
                val daysLeft = SyncRules.daysRemainingInTrash(item.deletedAtMs, nowMs)
                val urgencyColor = if (daysLeft <= 5) DangerRose else if (daysLeft <= 12) WarningAmber else ElectricBlue
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(urgencyColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(iconForKind(item.kind), contentDescription = null, tint = urgencyColor, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AccentBadge(item.kind.replace("_", " ").replaceFirstChar { it.uppercase() }, MaterialTheme.colorScheme.primary)
                                    AccentBadge("$daysLeft day(s) left", urgencyColor)
                                }
                            }
                            IconButton(
                                onClick = { onRestoreOne(item) },
                                enabled = !isWorking,
                                modifier = Modifier.testTag("restore_item_button")
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = "Restore item", tint = SuccessEmerald)
                            }
                            IconButton(
                                onClick = { onRequestPermanentDelete(item) },
                                enabled = !isWorking,
                                modifier = Modifier.testTag("permanent_delete_button")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete permanently", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (daysLeft / 30f).coerceIn(0f, 1f) },
                            color = urgencyColor,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudRecoveryTab(
    activeCountsLabel: String,
    isWorking: Boolean,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Private Local Storage", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "TaskFlow runs directly on your device with no login required. Export a JSON backup file anytime to keep a safe copy or move your data to a new phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Available on This Device", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(activeCountsLabel, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onExportJson,
                        enabled = !isWorking,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("cloud_recover_now_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Export JSON Backup Now", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRestoreJson,
                        enabled = !isWorking,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("workspace_restore_json_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Restore from JSON File", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("30-Day Safety Net", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Anything you delete is moved to the Deleted tab for 30 days so you can restore mistakes with one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BackupHistoryTab(
    backups: List<BackupSnapshot>,
    isWorking: Boolean,
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onRequestRestore: (BackupSnapshot) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Portable JSON Backups", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Save or restore all TaskFlow items as a file",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AccentBadge(
                            text = "Offline Safe",
                            tint = SuccessEmerald
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onExportJson,
                        enabled = !isWorking,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_manual_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Backup File (JSON)", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRestoreJson,
                        enabled = !isWorking,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import Backup File (JSON)", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (backups.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "No saved snapshots listed",
                    subtitle = "Use Save Backup File above to store a complete JSON backup anywhere on your device or Google Drive.",
                    buttonLabel = null,
                    onButtonClick = null
                )
            }
        } else {
            items(backups, key = { it.id }) { snap ->
                val dateText = snap.createdAt?.toDate()?.time?.let { TimeUtils.formatShortDateTime(it) } ?: "Saving timestamp..."
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(ElectricBlue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${snap.label} (${snap.backupType})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${snap.itemCount} items • ${snap.noteCount} notes • ${snap.taskCount} tasks",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { onRequestRestore(snap) },
                            enabled = !isWorking,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("restore_backup_version_button")
                        ) {
                            Text("Restore")
                        }
                    }
                }
            }
        }
    }
}

private fun iconForKind(kind: String): ImageVector = when (kind) {
    "note" -> Icons.Rounded.EditNote
    "reminder" -> Icons.Rounded.NotificationsActive
    "task" -> Icons.Rounded.TaskAlt
    "event" -> Icons.Rounded.CalendarMonth
    "habit" -> Icons.Rounded.TrackChanges
    "alarm" -> Icons.Rounded.Alarm
    "focus_session" -> Icons.Rounded.SelfImprovement
    "world_clock" -> Icons.Rounded.Public
    else -> Icons.Rounded.RestoreFromTrash
}
