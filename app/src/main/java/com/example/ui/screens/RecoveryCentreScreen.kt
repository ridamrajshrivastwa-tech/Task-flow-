package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StyledCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessEmerald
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
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var isWorking by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<RecentlyDeletedEntity?>(null) }
    var pendingRestoreBackup by remember { mutableStateOf<BackupSnapshot?>(null) }

    val nowMs = System.currentTimeMillis()
    val validDeleted = remember(recentlyDeleted) {
        SyncRules.filterWithinRetentionWindow(recentlyDeleted, nowMs)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("recovery_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("TaskFlow Recovery Centre", style = MaterialTheme.typography.titleLarge)
                Text(
                    "30-day trash retention & cloud backups",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Live sync status card
        SyncStatusSummaryCard(
            syncState = syncState,
            autoBackupEnabled = autoBackupEnabled,
            isWorking = isWorking,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(12.dp))

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier.testTag("recovery_tab_deleted"),
                text = { Text("Deleted (${validDeleted.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                modifier = Modifier.testTag("recovery_tab_cloud"),
                text = { Text("Cloud", maxLines = 1) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                modifier = Modifier.testTag("recovery_tab_backups"),
                text = { Text("Backups (${backups.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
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
                syncState = syncState,
                activeCountsLabel = activeCountsLabel,
                isWorking = isWorking,
                onPullNow = {
                    scope.launch {
                        isWorking = true
                        val res = onPullCloudNow()
                        isWorking = false
                        res.onSuccess { count ->
                            Toast.makeText(context, "Synced $count record(s) from cloud", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.localizedMessage ?: "Cloud sync failed", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            )
            2 -> BackupHistoryTab(
                backups = backups,
                lastBackupAtMs = syncState.lastBackupAtMs,
                autoBackupEnabled = autoBackupEnabled,
                isWorking = isWorking,
                onCreateBackup = {
                    scope.launch {
                        isWorking = true
                        val res = onCreateBackup()
                        isWorking = false
                        res.onSuccess { snap ->
                            Toast.makeText(context, "Backup saved (${snap.itemCount} items)", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.localizedMessage ?: "Backup failed", Toast.LENGTH_LONG).show()
                        }
                    }
                },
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
private fun SyncStatusSummaryCard(
    syncState: SyncBannerState,
    autoBackupEnabled: Boolean,
    isWorking: Boolean,
    modifier: Modifier = Modifier
) {
    val (tint, icon) = when (syncState.status) {
        SyncStatus.SYNCED -> SuccessEmerald to Icons.Rounded.CloudDone
        SyncStatus.SYNCING -> ElectricBlue to Icons.Rounded.CloudSync
        SyncStatus.OFFLINE_PENDING -> Color(0xFFF59E0B) to Icons.Rounded.CloudOff
        SyncStatus.ERROR -> MaterialTheme.colorScheme.error to Icons.Rounded.CloudOff
    }
    StyledCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (isWorking) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp), color = tint)
                } else {
                    Icon(icon, contentDescription = null, tint = tint)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(syncState.message, style = MaterialTheme.typography.titleSmall)
                val lastSyncStr = if (syncState.lastSyncAtMs > 0L) {
                    "Last sync: ${TimeUtils.formatShortDateTime(syncState.lastSyncAtMs)}"
                } else "Waiting for first sync"
                Text(
                    text = "$lastSyncStr • Auto-backup ${if (autoBackupEnabled) "On" else "Off"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        Text("Restore All")
                    }
                }
            }
        }
        if (items.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.RestoreFromTrash,
                    title = "Recently Deleted is empty",
                    subtitle = "Deleted notes, reminders, tasks, events, and habits will stay here safely for 30 days before permanent removal.",
                    buttonLabel = null,
                    onButtonClick = {}
                )
            }
        } else {
            items(items, key = { it.recordId }) { item ->
                val daysLeft = SyncRules.daysRemainingInTrash(item.deletedAtMs, nowMs)
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(iconForKind(item.kind), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.kind.replace("_", " ").replaceFirstChar { it.uppercase() }} • $daysLeft day(s) left",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (daysLeft <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                }
            }
        }
    }
}

@Composable
private fun CloudRecoveryTab(
    syncState: SyncBannerState,
    activeCountsLabel: String,
    isWorking: Boolean,
    onPullNow: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Cross-Device Cloud Recovery", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Your notes, reminders, tasks, calendar events, habits, alarms, focus sessions, and preferences are automatically stored privately under your signed-in Google account.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Available on This Device", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(4.dp))
                            Text(activeCountsLabel, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "After reinstalling TaskFlow or switching to a new phone, sign into the same Google account and tap below to pull the latest cloud state immediately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onPullNow,
                        enabled = !isWorking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cloud_recover_now_button")
                    ) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sync & Recover from Cloud Now")
                    }
                }
            }
        }
        item {
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Offline Protection", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (syncState.pendingCount > 0) {
                            "${syncState.pendingCount} local change(s) are safely queued on this device and will upload automatically when internet returns."
                        } else {
                            "Changes made offline are queued in local storage and automatically retried when your device reconnects to the internet."
                        },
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
    lastBackupAtMs: Long,
    autoBackupEnabled: Boolean,
    isWorking: Boolean,
    onCreateBackup: () -> Unit,
    onRequestRestore: (BackupSnapshot) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Latest Backup", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (lastBackupAtMs > 0L) TimeUtils.formatShortDateTime(lastBackupAtMs) else "No cloud backups yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = (if (autoBackupEnabled) SuccessEmerald else Color(0xFFF59E0B)).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (autoBackupEnabled) "Auto On" else "Manual Only",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (autoBackupEnabled) SuccessEmerald else Color(0xFFD97706),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onCreateBackup,
                        enabled = !isWorking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("create_manual_backup_button")
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Create Manual Backup Now")
                    }
                }
            }
        }
        if (backups.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "No backup snapshots yet",
                    subtitle = "Create a manual backup above or keep Auto-Backup enabled in Account Settings to save versioned cloud snapshots.",
                    buttonLabel = null,
                    onButtonClick = {}
                )
            }
        } else {
            items(backups, key = { it.id }) { snap ->
                val dateText = snap.createdAt?.toDate()?.time?.let { TimeUtils.formatShortDateTime(it) } ?: "Saving timestamp..."
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricBlue.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, tint = ElectricBlue)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${snap.label} (${snap.backupType})", style = MaterialTheme.typography.titleSmall)
                            Text(dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${snap.itemCount} items • ${snap.noteCount} notes • ${snap.taskCount} tasks • ${snap.reminderCount} reminders",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = { onRequestRestore(snap) },
                            enabled = !isWorking,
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
