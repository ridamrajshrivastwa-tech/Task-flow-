package com.example.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.UserPreferences
import com.example.notifications.CustomRingtoneHelper
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.StyledCard
import com.example.ui.components.TaskFlowBrandMark
import com.example.ui.navigation.TaskFlowRoutes
import com.example.ui.theme.BlossomPink
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.MintGreen
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.normalizeTaskFlowDesign
import com.example.ui.theme.taskFlowHeroGradient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal const val LOCAL_AVATAR_FILENAME = "taskflow_profile_avatar.jpg"

internal fun localAvatarFile(context: Context): File = File(context.filesDir, LOCAL_AVATAR_FILENAME)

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
    onSetUse24HourClock: (Boolean) -> Unit = {},
    onSetHeyReminderEnabled: (Boolean) -> Unit = {},
    onSetDefaultAlarmSound: (String) -> Unit = {},
    onSetDefaultTimerSound: (String) -> Unit = {},
    onSetDefaultTimerMinutes: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var avatarVersion by remember { mutableIntStateOf(0) }
    val localAvatar = remember(context, avatarVersion) {
        localAvatarFile(context).takeIf { it.exists() && it.length() > 0L }
    }
    val effectiveName = prefs.userName.ifBlank { "Task Flow User" }
    val totalItems = (totalCompleted + totalPending).coerceAtLeast(0)
    val completionPct = if (totalItems > 0) (totalCompleted * 100) / totalItems else 0

    var showNameDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showLangDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var showAlarmSoundDialog by remember { mutableStateOf(false) }
    var showTimerDefaultsDialog by remember { mutableStateOf(false) }
    var showPermissionsDialog by remember { mutableStateOf(false) }
    var previewingKey by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { CustomRingtoneHelper.stopSound() }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        val dest = localAvatarFile(context)
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                        dest.exists() && dest.length() > 0L
                    }.getOrDefault(false)
                }
                if (saved) {
                    avatarVersion++
                    Toast.makeText(context, "Profile picture updated!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not save profile picture.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Page Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Profile & Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Personalise Task Flow",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TaskFlowBrandMark(sizeDp = 38)
            }
        }

        // Premium Profile Hero Card
        item {
            GradientHeroCard(
                colors = taskFlowHeroGradient()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .testTag("profile_avatar_button")
                                .clickable {
                                    avatarPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                border = BorderStroke(2.dp, Color.White.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                when {
                                    localAvatar != null -> AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(localAvatar)
                                            .setParameter("v", avatarVersion)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Profile picture",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    else -> Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = effectiveName.first().uppercase(),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.CameraAlt,
                                        contentDescription = "Change profile picture",
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = effectiveName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Private On-Device Workspace",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "No Login Needed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = { showNameDialog = true },
                                modifier = Modifier.testTag("profile_edit_name_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit profile name",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileStatTile("Completed", totalCompleted.toString(), Modifier.weight(1f))
                        ProfileStatTile("Pending", totalPending.toString(), Modifier.weight(1f))
                        ProfileStatTile("Score", "$completionPct%", Modifier.weight(1f))
                    }
                }
            }
        }

        // RR REMINDER Theme Studio
        item {
            SettingsCategoryLabel("Appearance & Theme Studio")
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(
                    title = "Theme Studio",
                    subtitle = "Blue & Purple, Light, Dark, Black & Blue, accents & My Day",
                    icon = Icons.Rounded.Palette,
                    accent = VioletAccent
                ) { onNavigate(TaskFlowRoutes.THEME_STUDIO) }
            }
            Spacer(Modifier.height(10.dp))
            val activeDesign = normalizeTaskFlowDesign(prefs.themeMode)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemePreviewCard(
                        title = "Blue & Purple",
                        selected = activeDesign == "BLUE_PURPLE",
                        icon = Icons.Rounded.Palette,
                        swatchBg = Color(0xFFEDE9FE),
                        swatchBar = Color(0xFF4F46E5),
                        onClick = { onSetThemeMode("BLUE_PURPLE") },
                        modifier = Modifier.weight(1f).testTag("theme_blue_purple_card")
                    )
                    ThemePreviewCard(
                        title = "Light",
                        selected = activeDesign == "LIGHT",
                        icon = Icons.Rounded.LightMode,
                        swatchBg = Color(0xFFF1F5F9),
                        swatchBar = Color(0xFF2563EB),
                        onClick = { onSetThemeMode("LIGHT") },
                        modifier = Modifier.weight(1f).testTag("theme_light_card")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemePreviewCard(
                        title = "Dark",
                        selected = activeDesign == "DARK",
                        icon = Icons.Rounded.DarkMode,
                        swatchBg = Color(0xFF1E293B),
                        swatchBar = Color(0xFF7C3AED),
                        onClick = { onSetThemeMode("DARK") },
                        modifier = Modifier.weight(1f).testTag("theme_dark_card")
                    )
                    ThemePreviewCard(
                        title = "Black & Blue",
                        selected = activeDesign == "BLACK_BLUE",
                        icon = Icons.Rounded.DarkMode,
                        swatchBg = Color(0xFF0A193D),
                        swatchBar = Color(0xFF3B82F6),
                        onClick = { onSetThemeMode("BLACK_BLUE") },
                        modifier = Modifier.weight(1f).testTag("theme_black_blue_card")
                    )
                }
            }
        }

        // Profile
        item {
            SettingsCategoryLabel("Profile")
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(
                    title = "Profile Settings",
                    subtitle = "Photo, display name & workspace reset",
                    icon = Icons.Rounded.ManageAccounts,
                    accent = ElectricBlue
                ) { onNavigate(TaskFlowRoutes.ACCOUNT_SETTINGS) }
            }
        }

        // Workspace
        item {
            SettingsCategoryLabel("Workspace")
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        title = "Meditation Sanctuary",
                        subtitle = "4 calm tracks, real sound effects & breathing",
                        icon = Icons.Rounded.Spa,
                        accent = BlossomPink
                    ) { onNavigate(TaskFlowRoutes.MEDITATION) }
                    SettingsDivider()
                    SettingsNavRow(
                        title = "All Apps & Features",
                        subtitle = "Open every Task Flow tool",
                        icon = Icons.Rounded.GridView,
                        accent = VioletAccent
                    ) { onNavigate(TaskFlowRoutes.TOOLS_HUB) }
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Reminders",
                        subtitle = "Manage upcoming & recurring alerts",
                        icon = Icons.Rounded.NotificationsActive,
                        accent = WarningAmber
                    ) { onNavigate(TaskFlowRoutes.REMINDERS) }
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = "24-Hour Clock",
                        subtitle = "Use 24-hour format across app & widgets",
                        icon = Icons.Rounded.Schedule,
                        accent = IndigoAccent,
                        checked = prefs.use24HourClock,
                        onChange = onSetUse24HourClock
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = "\"Hey Reminder\" Wake Phrase",
                        subtitle = "Recognize wake phrase in Task Flow AI voice commands",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = ElectricBlue,
                        checked = prefs.heyReminderEnabled,
                        onChange = onSetHeyReminderEnabled
                    )
                }
            }
        }

        // Notifications & Sound
        item {
            SettingsCategoryLabel("Notifications & Sound")
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsSwitchRow(
                        title = "Notifications",
                        subtitle = "Enable reminder, alarm & timer alerts",
                        icon = Icons.Rounded.Notifications,
                        accent = ElectricBlue,
                        checked = prefs.notificationsEnabled,
                        onChange = onSetNotifications
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Default Reminder Ringtone",
                        subtitle = CustomRingtoneHelper.displayTitle(prefs.defaultSoundKey, isAlarm = false),
                        icon = Icons.Rounded.MusicNote,
                        accent = VioletAccent
                    ) { showSoundDialog = true }
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Default Alarm Ringtone",
                        subtitle = CustomRingtoneHelper.displayTitle(prefs.defaultAlarmSoundKey, isAlarm = true),
                        icon = Icons.Rounded.Alarm,
                        accent = RoseAccent
                    ) { showAlarmSoundDialog = true }
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Default Timer Sound & Duration",
                        subtitle = "${prefs.defaultTimerMinutes} min • ${CustomRingtoneHelper.displayTitle(prefs.defaultTimerSoundKey, isAlarm = false)}",
                        icon = Icons.Rounded.Timer,
                        accent = SkyBlue
                    ) { showTimerDefaultsDialog = true }
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = "Vibration",
                        subtitle = "Vibrate on alarms & alerts",
                        icon = Icons.Rounded.Vibration,
                        accent = CyanAccent,
                        checked = prefs.vibrationEnabled,
                        onChange = onSetVibration
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title = "App Language",
                        subtitle = prefs.language,
                        icon = Icons.Rounded.Language,
                        accent = SuccessEmerald
                    ) { showLangDialog = true }
                }
            }
        }

        // Privacy
        item {
            SettingsCategoryLabel("Privacy")
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    val lockOn = prefs.appLockEnabled && prefs.appLockPinHash.isNotBlank()
                    SettingsNavRow(
                        title = "App Lock",
                        subtitle = if (lockOn) {
                            "ON • Auto-lock ${com.example.util.AppLockHelper.timeoutLabel(prefs.appLockTimeoutSeconds)}"
                        } else {
                            "OFF • Set a 4-digit PIN for privacy"
                        },
                        icon = Icons.Rounded.Lock,
                        accent = if (lockOn) SuccessEmerald else ElectricBlue
                    ) { onNavigate(TaskFlowRoutes.APP_LOCK) }
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = "Privacy Mode",
                        subtitle = "Hide reminder text on lock screen",
                        icon = Icons.Rounded.PrivacyTip,
                        accent = VioletAccent,
                        checked = prefs.privacyHidePreviews,
                        onChange = onSetPrivacyHide
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title = "App Permissions Overview",
                        subtitle = "Notifications, Exact Alarms, Mic & Location",
                        icon = Icons.Rounded.Security,
                        accent = TealAccent
                    ) { showPermissionsDialog = true }
                }
            }
        }

        // About
        item {
            SettingsCategoryLabel("About")
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(
                    title = "About Task Flow",
                    subtitle = "Version 2.0 • Your Smart Life Assistant",
                    icon = Icons.Rounded.Info,
                    accent = RoyalBlue
                ) { showAboutDialog = true }
            }
        }
    }

    if (showNameDialog) {
        var nameInput by remember { mutableStateOf(effectiveName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Edit Display Name", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (nameInput.isNotBlank()) onSetUserName(nameInput.trim())
                    showNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNameDialog = false }) { Text("Cancel") } }
        )
    }



    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            title = { Text("App Language", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("English", "Hindi").forEach { lang ->
                        val selected = prefs.language == lang
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetLanguage(lang); showLangDialog = false }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(lang, style = MaterialTheme.typography.bodyLarge)
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLangDialog = false }) { Text("Close") } }
        )
    }

    if (showSoundDialog) {
        AlertDialog(
            onDismissRequest = {
                CustomRingtoneHelper.stopSound()
                previewingKey = null
                showSoundDialog = false
            },
            title = { Text("Default Reminder Ringtone", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomRingtoneHelper.REMINDER_SOUNDS.forEach { opt ->
                        val selected = CustomRingtoneHelper.resolveSound(prefs.defaultSoundKey, isAlarm = false).key == opt.key
                        val playing = previewingKey == opt.key
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetSoundKey(opt.key) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                            previewingKey = null
                                        } else {
                                            previewingKey = opt.key
                                            CustomRingtoneHelper.playPreview(context, opt.key, isAlarm = false) {
                                                previewingKey = null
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
                }
            },
            confirmButton = {
                Button(onClick = {
                    CustomRingtoneHelper.stopSound()
                    previewingKey = null
                    showSoundDialog = false
                }) { Text("Done") }
            }
        )
    }

    if (showAlarmSoundDialog) {
        AlertDialog(
            onDismissRequest = {
                CustomRingtoneHelper.stopSound()
                previewingKey = null
                showAlarmSoundDialog = false
            },
            title = { Text("Default Alarm Ringtone", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomRingtoneHelper.ALARM_SOUNDS.forEach { opt ->
                        val selected = CustomRingtoneHelper.resolveSound(prefs.defaultAlarmSoundKey, isAlarm = true).key == opt.key
                        val playing = previewingKey == opt.key
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetDefaultAlarmSound(opt.key) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                            previewingKey = null
                                        } else {
                                            previewingKey = opt.key
                                            CustomRingtoneHelper.playPreview(context, opt.key, isAlarm = true) {
                                                previewingKey = null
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
                }
            },
            confirmButton = {
                Button(onClick = {
                    CustomRingtoneHelper.stopSound()
                    previewingKey = null
                    showAlarmSoundDialog = false
                }) { Text("Done") }
            }
        )
    }

    if (showTimerDefaultsDialog) {
        val timerOptions = remember { CustomRingtoneHelper.REMINDER_SOUNDS + CustomRingtoneHelper.ALARM_SOUNDS }
        AlertDialog(
            onDismissRequest = {
                CustomRingtoneHelper.stopSound()
                previewingKey = null
                showTimerDefaultsDialog = false
            },
            title = { Text("Timer Defaults", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Default Duration", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(5, 10, 15, 25, 45).forEach { mins ->
                            val selected = prefs.defaultTimerMinutes == mins
                            Surface(
                                onClick = { onSetDefaultTimerMinutes(mins) },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    "${mins}m",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Text("Default Timer Tone", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    timerOptions.forEach { opt ->
                        val selected = prefs.defaultTimerSoundKey == opt.key
                        val playing = previewingKey == opt.key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetDefaultTimerSound(opt.key) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(opt.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        if (playing) {
                                            CustomRingtoneHelper.stopSound()
                                            previewingKey = null
                                        } else {
                                            previewingKey = opt.key
                                            CustomRingtoneHelper.playPreview(context, opt.key, isAlarm = opt.isAlarm) {
                                                previewingKey = null
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = "Preview",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    CustomRingtoneHelper.stopSound()
                    previewingKey = null
                    showTimerDefaultsDialog = false
                }) { Text("Done") }
            }
        )
    }

    if (showPermissionsDialog) {
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        val exactOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
        } else true
        val micOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val locOk = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

        AlertDialog(
            onDismissRequest = { showPermissionsDialog = false },
            title = { Text("App Permissions Status", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Notifications" to notifOk,
                        "Exact Alarms" to exactOk,
                        "Microphone (Voice AI / Notes)" to micOk,
                        "Location (Live Weather)" to locOk
                    ).forEach { (label, granted) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = if (granted) "Allowed" else "Off",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (granted) SuccessEmerald else WarningAmber
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Note: Android restricts always-on background microphone wake-word listening for privacy. \"Hey Reminder\" activates inside Task Flow AI voice mode.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    runCatching { context.startActivity(intent) }
                    showPermissionsDialog = false
                }) { Text("Open App Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = { TaskFlowBrandMark(sizeDp = 52) },
            title = { Text("Task Flow", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your Smart Life Assistant\n\nVersion 2.0.0\nAll-in-one smart productivity & wellness suite with customizable My Day, Daily Productivity Score, Theme Studio, Alarms with Bedtime Schedule, History & Smart Wake, Meditation Sound Mixer & Real SFX, GPS Weather with Alerts, Reminders, Smart Tasks with Subtasks & History, Calendar, Notes with Voice Dictation, PDF Export & PIN Lock, World Clock with Analog Face & Diff Calculator, Multi-Timers, Stopwatch, Habit Tracker with Charts, Focus Room, Search, Home Screen Widgets, and Voice-enabled Task Flow AI assistant.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = { Button(onClick = { showAboutDialog = false }) { Text("Done") } }
        )
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    selected: Boolean,
    icon: ImageVector,
    swatchBg: Color,
    swatchBar: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val border by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "themeBorder"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border),
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(swatchBg)
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(swatchBar)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(swatchBar.copy(alpha = 0.35f))
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = swatchBar,
                    modifier = Modifier.size(16.dp).align(Alignment.BottomEnd)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SettingsCategoryLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 68.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun SettingsIconSquircle(icon: ImageVector, accent: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconSquircle(icon = icon, accent = accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconSquircle(icon = icon, accent = accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
