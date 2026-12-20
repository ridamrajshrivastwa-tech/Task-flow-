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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.performSignOut
import com.example.data.cloud.SyncBannerState
import com.example.data.local.UserPreferences
import com.example.ui.components.StyledCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.util.TimeUtils
import com.example.auth.safeCurrentUser
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AccountSettingsScreen(
    prefs: UserPreferences,
    syncState: SyncBannerState,
    onSetUserName: (String) -> Unit,
    onSetAutoBackup: (Boolean) -> Unit,
    onOpenRecoveryCentre: () -> Unit,
    onExportPersonalData: suspend () -> String,
    onClearLocalBeforeSignOut: suspend () -> Unit,
    onDeleteCloudData: suspend () -> Result<Unit>,
    onBack: () -> Unit,
    onLocalSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }
    val currentUser = remember(context) { safeCurrentUser(context) }

    var showEditName by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }

    val displayName = prefs.userName.ifBlank { currentUser?.displayName.orEmpty() }.ifBlank { "TaskFlow User" }
    val email = currentUser?.email.orEmpty().ifBlank { "Not available" }
    val phone = currentUser?.phoneNumber.orEmpty().ifBlank { "Not linked" }
    val photoUrl = currentUser?.photoUrl?.toString()
    val providerLabel = currentUser?.providerData
        ?.mapNotNull { it.providerId }
        ?.firstOrNull { it != "firebase" }
        ?.let {
            when (it) {
                "google.com" -> "Google Sign-In"
                "phone" -> "Phone Number (OTP)"
                else -> it
            }
        } ?: if (currentUser == null) "Offline Mode (Local Device)" else "Google Sign-In"

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportPersonalData()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    Toast.makeText(context, "Personal data exported!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("account_settings_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Account Settings", style = MaterialTheme.typography.titleLarge)
            }
        }

        // Profile Hero Card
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
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f)),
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
                                text = displayName.first().uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(email, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = providerLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(onClick = { showEditName = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit display name", tint = Color.White)
                    }
                }
            }
        }

        // Account Details
        item {
            Text("Account Details", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DetailLine(Icons.Rounded.Email, "Email Address", email)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DetailLine(Icons.Rounded.PhoneAndroid, "Registered Phone Number", phone)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    DetailLine(Icons.Rounded.VerifiedUser, "Login Method", "$providerLabel • Switching to Phone OTP requires enabling Phone Auth in Firebase Console")
                }
            }
        }

        // Cloud Backup & Recovery Management
        item {
            Text("Cloud Backup & Privacy", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            StyledCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatic Cloud Backup", style = MaterialTheme.typography.titleSmall)
                            val lastBk = if (syncState.lastBackupAtMs > 0L) {
                                "Latest: ${TimeUtils.formatShortDateTime(syncState.lastBackupAtMs)}"
                            } else "Saves snapshots automatically after changes"
                            Text(lastBk, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = prefs.autoBackupEnabled, onCheckedChange = onSetAutoBackup)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = onOpenRecoveryCentre,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("account_open_recovery_button")
                    ) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open TaskFlow Recovery Centre")
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TextButton(
                        onClick = { exportLauncher.launch("taskflow_personal_data.json") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("download_personal_data_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Download Personal Data (JSON)")
                    }
                }
            }
        }

        // Sign Out & Delete Account
        item {
            OutlinedButton(
                onClick = { showSignOutDialog = true },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { showDeleteAccountDialog = true },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("delete_account_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Processing...")
                } else {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete Account & Cloud Data")
                }
            }
        }
    }

    if (showEditName) {
        var input by remember { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text("Edit Display Name") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    label = { Text("Name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (input.isNotBlank()) onSetUserName(input.trim())
                    showEditName = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditName = false }) { Text("Cancel") } }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign Out of TaskFlow?") },
            text = {
                Text("Your data remains safely backed up in your private cloud account. Local data on this device will be cleared so the next user starts with a clean workspace.")
            },
            confirmButton = {
                Button(onClick = {
                    showSignOutDialog = false
                    isBusy = true
                    val cm = credentialManager
                    if (cm == null || currentUser == null) {
                        scope.launch {
                            onClearLocalBeforeSignOut()
                            isBusy = false
                            onLocalSignOut()
                        }
                    } else {
                        performSignOut(
                            credentialManager = cm,
                            scope = scope,
                            beforeAuthSignOut = { onClearLocalBeforeSignOut() },
                            onSignOutComplete = {
                                isBusy = false
                                onLocalSignOut()
                            }
                        )
                    }
                }) { Text("Sign Out") }
            },
            dismissButton = { TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Permanently Delete Account?") },
            text = {
                Text(
                    "Warning: Deleting your TaskFlow account will permanently delete your profile and associated cloud information, including notes, reminders, tasks, calendar events, habits, and backup history. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteAccountDialog = false
                        isBusy = true
                        scope.launch {
                            try {
                                onDeleteCloudData()
                                onClearLocalBeforeSignOut()
                                val user = safeCurrentUser(context)
                                if (user != null) {
                                    user.delete().await()
                                }
                                val cm = credentialManager
                                if (cm != null && user != null) {
                                    performSignOut(credentialManager = cm, scope = scope)
                                } else {
                                    onLocalSignOut()
                                }
                                Toast.makeText(context, "Account deleted.", Toast.LENGTH_SHORT).show()
                            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                                Toast.makeText(
                                    context,
                                    "Please sign out and sign back in with Google before permanently deleting your account.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } catch (e: Exception) {
                                Toast.makeText(
                                    context,
                                    "Could not delete account: ${e.localizedMessage}",
                                    Toast.LENGTH_LONG
                                ).show()
                            } finally {
                                isBusy = false
                            }
                        }
                    }
                ) { Text("Delete Permanently") }
            },
            dismissButton = { TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DetailLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp).padding(top = 2.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
