package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserPreferences
import com.example.ui.components.AccentBadge
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TaskFlowBrandMark
import com.example.ui.theme.DangerRose
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.taskFlowHeroGradient
import com.example.util.AppLockHelper
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun AppLockGateOverlay(
    storedPinHash: String,
    onUnlocked: () -> Unit,
    onMoveToBackground: () -> Unit
) {
    BackHandler {
        onMoveToBackground()
    }

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutUntilMs by remember { mutableLongStateOf(0L) }
    var remainingLockoutSec by remember { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(lockoutUntilMs) {
        if (lockoutUntilMs > 0L) {
            while (true) {
                val left = ((lockoutUntilMs - System.currentTimeMillis()) / 1000L).toInt()
                if (left <= 0) {
                    remainingLockoutSec = 0
                    lockoutUntilMs = 0L
                    errorMessage = null
                    break
                }
                remainingLockoutSec = left
                delay(500L)
            }
        }
    }

    var shakeTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            for (delta in listOf(22f, -22f, 16f, -16f, 8f, -8f, 0f)) {
                shakeOffset.animateTo(delta, animationSpec = tween(42))
            }
        }
    }

    fun submitPin(pin: String) {
        if (remainingLockoutSec > 0) return
        if (AppLockHelper.verifyPin(pin, storedPinHash)) {
            failedAttempts = 0
            errorMessage = null
            enteredPin = ""
            onUnlocked()
        } else {
            failedAttempts += 1
            enteredPin = ""
            shakeTrigger += 1
            if (failedAttempts >= AppLockHelper.MAX_FAILED_ATTEMPTS) {
                failedAttempts = 0
                lockoutUntilMs = System.currentTimeMillis() + (AppLockHelper.LOCKOUT_DURATION_SECONDS * 1000L)
                remainingLockoutSec = AppLockHelper.LOCKOUT_DURATION_SECONDS
                errorMessage = "Too many attempts. Try again in ${AppLockHelper.LOCKOUT_DURATION_SECONDS}s."
            } else {
                val attemptsLeft = AppLockHelper.MAX_FAILED_ATTEMPTS - failedAttempts
                errorMessage = "Incorrect PIN. $attemptsLeft attempt${if (attemptsLeft == 1) "" else "s"} left."
            }
        }
    }

    fun appendDigit(digit: String) {
        if (remainingLockoutSec > 0 || enteredPin.length >= AppLockHelper.PIN_LENGTH) return
        errorMessage = null
        val next = enteredPin + digit
        enteredPin = next
        if (next.length == AppLockHelper.PIN_LENGTH) {
            submitPin(next)
        }
    }

    val heroGradient = taskFlowHeroGradient()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        heroGradient.first(),
                        heroGradient.last(),
                        Color(0xFF0F172A)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("app_lock_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                TaskFlowBrandMark(sizeDp = 76)
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier.offset(x = 6.dp, y = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "App Locked",
                        tint = heroGradient.first(),
                        modifier = Modifier
                            .padding(5.dp)
                            .size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = "Task Flow Locked",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (remainingLockoutSec > 0) {
                    "Wait ${remainingLockoutSec}s before trying again"
                } else {
                    "Enter your 4-digit PIN to unlock"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))

            // Animated 4-dot PIN indicator
            Row(
                modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(AppLockHelper.PIN_LENGTH) { index ->
                    val filled = index < enteredPin.length
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled) 1.18f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "pinDotScale_$index"
                    )
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .scale(dotScale)
                            .clip(CircleShape)
                            .background(
                                when {
                                    errorMessage != null && !filled -> Color(0xFFFCA5A5).copy(alpha = 0.45f)
                                    filled -> Color.White
                                    else -> Color.White.copy(alpha = 0.28f)
                                }
                            )
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier.height(22.dp),
                contentAlignment = Alignment.Center
            ) {
                if (errorMessage != null) {
                    Text(
                        text = if (remainingLockoutSec > 0) {
                            "Too many attempts. Try again in ${remainingLockoutSec}s."
                        } else {
                            errorMessage.orEmpty()
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFECACA),
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("CLEAR", "0", "BACK")
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "CLEAR" -> LockKeypadActionButton(
                                    label = "Clear",
                                    enabled = remainingLockoutSec == 0 && enteredPin.isNotEmpty(),
                                    tag = "app_lock_clear",
                                    onClick = {
                                        enteredPin = ""
                                        errorMessage = null
                                    }
                                )
                                "BACK" -> LockKeypadIconButton(
                                    enabled = remainingLockoutSec == 0 && enteredPin.isNotEmpty(),
                                    tag = "app_lock_backspace",
                                    onClick = {
                                        if (enteredPin.isNotEmpty()) {
                                            enteredPin = enteredPin.dropLast(1)
                                            errorMessage = null
                                        }
                                    }
                                )
                                else -> LockKeypadDigitButton(
                                    digit = key,
                                    enabled = remainingLockoutSec == 0,
                                    tag = "app_lock_key_$key",
                                    onClick = { appendDigit(key) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockKeypadDigitButton(
    digit: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = if (enabled) 0.16f else 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (enabled) 0.28f else 0.12f)),
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                fontFamily = MonoFontFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = if (enabled) 1f else 0.45f)
            )
        }
    }
}

@Composable
private fun LockKeypadActionButton(
    label: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = if (enabled) 0.92f else 0.35f)
        )
    }
}

@Composable
private fun LockKeypadIconButton(
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Delete digit",
            tint = Color.White.copy(alpha = if (enabled) 0.92f else 0.35f),
            modifier = Modifier.size(24.dp)
        )
    }
}

private enum class PinDialogStep {
    ENTER_CURRENT,
    ENTER_NEW,
    CONFIRM_NEW
}

private enum class PinDialogMode {
    SET_NEW,
    VERIFY_TO_DISABLE,
    CHANGE_PIN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockSettingsScreen(
    prefs: UserPreferences,
    onSetAppLockEnabled: (Boolean) -> Unit,
    onSetAppLockPinHash: (String) -> Unit,
    onSetAppLockTimeoutSeconds: (Int) -> Unit,
    onSetAppLockHideRecents: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onBack: () -> Unit
) {
    val hasPin = prefs.appLockPinHash.isNotBlank()
    val isLockedOn = prefs.appLockEnabled && hasPin
    var dialogMode by remember { mutableStateOf<PinDialogMode?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SubScreenTopBar(
            title = "App Lock & Privacy",
            subtitle = if (isLockedOn) "Protected with 4-digit PIN" else "Protect your plans with a PIN",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                GradientHeroCard(
                    colors = if (isLockedOn) {
                        listOf(Color(0xFF059669), Color(0xFF0D9488))
                    } else {
                        taskFlowHeroGradient()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLockedOn) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isLockedOn) "App Lock is ON" else "App Lock is OFF",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isLockedOn) {
                                    "Auto-lock: ${AppLockHelper.timeoutLabel(prefs.appLockTimeoutSeconds)}"
                                } else {
                                    "Turn on a 4-digit PIN to keep your tasks, reminders, and notes private."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isLockedOn) {
                                        dialogMode = PinDialogMode.VERIFY_TO_DISABLE
                                    } else if (hasPin) {
                                        onSetAppLockEnabled(true)
                                    } else {
                                        dialogMode = PinDialogMode.SET_NEW
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("app_lock_master_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background((if (isLockedOn) SuccessEmerald else ElectricBlue).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = if (isLockedOn) SuccessEmerald else ElectricBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable App Lock",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isLockedOn) "Require PIN when opening Task Flow" else "Set a 4-digit PIN to lock Task Flow",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isLockedOn,
                                onCheckedChange = { wantOn ->
                                    if (wantOn) {
                                        if (hasPin) {
                                            onSetAppLockEnabled(true)
                                        } else {
                                            dialogMode = PinDialogMode.SET_NEW
                                        }
                                    } else {
                                        dialogMode = PinDialogMode.VERIFY_TO_DISABLE
                                    }
                                },
                                modifier = Modifier.testTag("app_lock_master_switch")
                            )
                        }

                        if (hasPin) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dialogMode = PinDialogMode.CHANGE_PIN }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("app_lock_change_pin_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(VioletAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pin,
                                        contentDescription = null,
                                        tint = VioletAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Change 4-Digit PIN",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Verify current PIN and choose a new one",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AccentBadge("Update", VioletAccent)
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(ElectricBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hide in Recent Apps",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Block screenshots & app switcher preview when locked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.appLockHideRecents,
                                onCheckedChange = onSetAppLockHideRecents,
                                modifier = Modifier.testTag("app_lock_hide_recents_switch")
                            )
                        }
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Auto-Lock Timer",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Lock Task Flow automatically after leaving the app",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLockHelper.TIMEOUT_OPTIONS.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { option ->
                                        val selected = prefs.appLockTimeoutSeconds == option.seconds
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSetAppLockTimeoutSeconds(option.seconds) },
                                            label = {
                                                Text(
                                                    option.label,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("app_lock_timeout_${option.seconds}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isLockedOn) {
                item {
                    Button(
                        onClick = onLockNow,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("app_lock_now_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Lock App Now", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                item {
                    OutlinedButton(
                        onClick = { dialogMode = PinDialogMode.SET_NEW },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("app_lock_setup_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (hasPin) "Turn On App Lock" else "Set 4-Digit PIN & Enable", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Your PIN is salted and hashed securely on this device and is never stored in plain text. Scheduled alarms will continue to ring normally even while Task Flow is locked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    dialogMode?.let { mode ->
        AppLockPinDialog(
            mode = mode,
            storedPinHash = prefs.appLockPinHash,
            onDismiss = { dialogMode = null },
            onPinSet = { newPin ->
                onSetAppLockPinHash(AppLockHelper.hashPin(newPin))
                if (mode == PinDialogMode.SET_NEW) {
                    onSetAppLockEnabled(true)
                }
                dialogMode = null
            },
            onDisableConfirmed = {
                onSetAppLockEnabled(false)
                dialogMode = null
            }
        )
    }
}

@Composable
private fun AppLockPinDialog(
    mode: PinDialogMode,
    storedPinHash: String,
    onDismiss: () -> Unit,
    onPinSet: (String) -> Unit,
    onDisableConfirmed: () -> Unit
) {
    var step by remember(mode) {
        mutableStateOf(
            when (mode) {
                PinDialogMode.SET_NEW -> PinDialogStep.ENTER_NEW
                PinDialogMode.VERIFY_TO_DISABLE,
                PinDialogMode.CHANGE_PIN -> PinDialogStep.ENTER_CURRENT
            }
        )
    }
    var pinInput by remember { mutableStateOf("") }
    var firstNewPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val title = when (step) {
        PinDialogStep.ENTER_CURRENT -> if (mode == PinDialogMode.VERIFY_TO_DISABLE) "Turn Off App Lock" else "Verify Current PIN"
        PinDialogStep.ENTER_NEW -> if (mode == PinDialogMode.CHANGE_PIN) "Enter New PIN" else "Set 4-Digit PIN"
        PinDialogStep.CONFIRM_NEW -> "Confirm 4-Digit PIN"
    }
    val subtitle = when (step) {
        PinDialogStep.ENTER_CURRENT -> "Enter your current 4-digit PIN to continue."
        PinDialogStep.ENTER_NEW -> "Choose a 4-digit PIN to protect Task Flow."
        PinDialogStep.CONFIRM_NEW -> "Re-enter your new 4-digit PIN to confirm."
    }

    fun handleConfirm() {
        if (!AppLockHelper.isValidPin(pinInput)) {
            errorText = "Please enter exactly 4 digits."
            return
        }
        when (step) {
            PinDialogStep.ENTER_CURRENT -> {
                if (AppLockHelper.verifyPin(pinInput, storedPinHash)) {
                    pinInput = ""
                    errorText = null
                    if (mode == PinDialogMode.VERIFY_TO_DISABLE) {
                        onDisableConfirmed()
                    } else {
                        step = PinDialogStep.ENTER_NEW
                    }
                } else {
                    errorText = "Incorrect PIN. Please try again."
                    pinInput = ""
                }
            }
            PinDialogStep.ENTER_NEW -> {
                firstNewPin = pinInput
                pinInput = ""
                errorText = null
                step = PinDialogStep.CONFIRM_NEW
            }
            PinDialogStep.CONFIRM_NEW -> {
                if (pinInput == firstNewPin) {
                    onPinSet(pinInput)
                } else {
                    errorText = "PINs do not match. Please try again."
                    pinInput = ""
                    firstNewPin = ""
                    step = PinDialogStep.ENTER_NEW
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        pinInput = raw.filter { it in '0'..'9' }.take(AppLockHelper.PIN_LENGTH)
                        errorText = null
                    },
                    label = { Text("4-digit PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorText != null,
                    supportingText = errorText?.let { msg -> { Text(msg, color = DangerRose) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_lock_dialog_pin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = ::handleConfirm,
                enabled = pinInput.length == AppLockHelper.PIN_LENGTH,
                modifier = Modifier.testTag("app_lock_dialog_confirm")
            ) {
                Text(
                    when (step) {
                        PinDialogStep.ENTER_CURRENT -> if (mode == PinDialogMode.VERIFY_TO_DISABLE) "Turn Off" else "Verify"
                        PinDialogStep.ENTER_NEW -> "Next"
                        PinDialogStep.CONFIRM_NEW -> "Save PIN"
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
