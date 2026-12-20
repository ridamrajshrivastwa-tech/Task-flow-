package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.UserPreferences
import com.example.ui.components.StyledCard
import com.example.ui.components.TaskFlowBrandMark
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun ProfileAndSettingsScreen(
    prefs: UserPreferences,
    totalCompleted: Int,
    totalPending: Int,
    onNavigate: (String) -> Unit,
    onSetUserName: (String) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onSetVibration: (Boolean) -> Unit,
    onSetSoundKey: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetPrivacyHide: (Boolean) -> Unit,
    onExportJson: suspend () -> String,
    onRestoreJson: suspend (String) -> Int
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = Firebase.auth.currentUser
    val photoUrl = currentUser?.photoUrl?.toString()
    val effectiveName = prefs.userName.ifBlank { currentUser?.displayName.orEmpty() }.ifBlank { "TaskFlow User" }

    var showNameDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showLangDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    Toast.makeText(context, "TaskFlow backup exported!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Backup failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    val count = onRestoreJson(text)
                    Toast.makeText(context, "Restored $count items!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Restore failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(RoyalBlue, ElectricBlue, SkyBlue)))
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Profile picture",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = effectiveName.first().uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = effectiveName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "$totalCompleted completed • $totalPending pending",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    IconButton(onClick = { showNameDialog = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit profile name", tint = Color.White)
                    }
                }
            }
        }

        // Account & Cloud Recovery Links
        item {
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow("Account Settings", currentUser?.email ?: "Profile, sign out & privacy", Icons.Rounded.ManageAccounts) { onNavigate(TaskFlowRoutes.ACCOUNT_SETTINGS) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow("TaskFlow Recovery Centre", "30-day trash, cloud recovery & backups", Icons.Rounded.RestoreFromTrash) { onNavigate(TaskFlowRoutes.RECOVERY_CENTRE) }
                }
            }
        }

        // Quick Workspace Links
        item {
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow("Productivity Reports", "Charts & completion stats", Icons.Rounded.BarChart) { onNavigate(TaskFlowRoutes.REPORTS) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow("Smart Tools Hub", "Customise favourite tools", Icons.Rounded.GridView) { onNavigate(TaskFlowRoutes.TOOLS_HUB) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow("Reminders & History", "Manage upcoming & past alerts", Icons.Rounded.NotificationsActive) { onNavigate(TaskFlowRoutes.REMINDERS) }
                }
            }
        }

        // Theme Selector
        item {
            Text("Appearance", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (mode, label) ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Notifications & Sound & Privacy
        item {
            Text("Preferences", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsSwitchRow("Notifications", "Enable reminder & timer alerts", Icons.Rounded.Notifications, prefs.notificationsEnabled, onSetNotifications)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow("Vibration", "Vibrate on alarms & alerts", Icons.Rounded.VolumeUp, prefs.vibrationEnabled, onSetVibration)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        "Default Sound",
                        com.example.notifications.CustomRingtoneHelper.labelFor(context, prefs.defaultSoundKey),
                        Icons.Rounded.VolumeUp
                    ) { showSoundDialog = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow("Language", prefs.language, Icons.Rounded.Language) { showLangDialog = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow("Privacy Mode", "Hide reminder text on lock screen", Icons.Rounded.PrivacyTip, prefs.privacyHidePreviews, onSetPrivacyHide)
                }
            }
        }

        // Backup & Restore + About
        item {
            Text("Data & About", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow("Backup Data (JSON)", "Export all TaskFlow records", Icons.Rounded.CloudUpload) {
                        exportLauncher.launch("taskflow_backup.json")
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow("Restore Data", "Import from a backup file", Icons.Rounded.CloudDownload) {
                        restoreLauncher.launch(arrayOf("application/json", "*/*"))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow("About TaskFlow", "Version 1.0 • Plan. Organise. Achieve.", Icons.Rounded.Info) { showAboutDialog = true }
                }
            }
        }
    }

    if (showNameDialog) {
        var nameInput by remember { mutableStateOf(prefs.userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Your Name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = { onSetUserName(nameInput); showNameDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNameDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSoundDialog) {
        val audioPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                com.example.notifications.CustomRingtoneHelper.persistUriPermission(context, uri)
                onSetSoundKey(com.example.notifications.CustomRingtoneHelper.encodeCustomUri(uri))
                showSoundDialog = false
            }
        }
        AlertDialog(
            onDismissRequest = { showSoundDialog = false },
            title = { Text("Default Notification Sound") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("default" to "Default Notification", "chime" to "Soft Chime", "bell" to "Alarm Bell", "ring" to "Classic Ring").forEach { (k, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onSetSoundKey(k); showSoundDialog = false }.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            if (prefs.defaultSoundKey == k) Text("Selected", color = ElectricBlue, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = { audioPicker.launch(arrayOf("audio/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Choose Ringtone from Mobile Files")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSoundDialog = false }) { Text("Close") } }
        )
    }

    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            title = { Text("App Language") },
            text = {
                Column {
                    listOf("English", "Hindi").forEach { lang ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onSetLanguage(lang); showLangDialog = false }.padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lang, style = MaterialTheme.typography.bodyLarge)
                            if (prefs.language == lang) Text("Selected", color = ElectricBlue, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLangDialog = false }) { Text("Close") } }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = { TaskFlowBrandMark(sizeDp = 48) },
            title = { Text("TaskFlow") },
            text = {
                Text(
                    "Plan. Organise. Achieve.\n\nVersion 1.0.0\nAll-in-one productivity suite with local Room storage, smart reminders, alarms, calendar, world clock, focus timer, habits, Indian city weather, and an AI voice assistant.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = { Button(onClick = { showAboutDialog = false }) { Text("Done") } }
        )
    }
}

@Composable
private fun SettingsNavRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(title: String, subtitle: String, icon: ImageVector, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
