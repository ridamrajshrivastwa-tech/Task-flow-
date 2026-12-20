package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.isFirebaseAvailable
import com.example.auth.onGoogleSignInClicked
import com.example.auth.startPhoneNumberVerification
import com.example.auth.verifyPhoneOtpCode
import com.example.ui.components.TaskFlowBrandMark
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.PorcelainBackground
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessEmerald
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

private enum class AuthTab { GMAIL, PHONE }

private data class CountryDialOption(val flag: String, val name: String, val dialCode: String)

private val COUNTRY_DIAL_OPTIONS = listOf(
    CountryDialOption("🇮🇳", "India", "+91"),
    CountryDialOption("🇺🇸", "United States", "+1"),
    CountryDialOption("🇬🇧", "United Kingdom", "+44"),
    CountryDialOption("🇦🇪", "UAE", "+971"),
    CountryDialOption("🇸🇬", "Singapore", "+65"),
    CountryDialOption("🇦🇺", "Australia", "+61"),
    CountryDialOption("🇨🇦", "Canada", "+1"),
    CountryDialOption("🇩🇪", "Germany", "+49")
)

@Composable
fun WelcomeAuthScreen(
    onSignedIn: () -> Unit,
    onContinueOffline: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firebaseReady = remember(context) { isFirebaseAvailable(context) }
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f

    var selectedTab by remember { mutableStateOf(AuthTab.GMAIL) }
    var isSigningIn by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(firebaseReady) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showAccountModeNote by remember { mutableStateOf(false) }

    // Phone OTP state
    var selectedCountry by remember { mutableStateOf(COUNTRY_DIAL_OPTIONS.first()) }
    var showCountryDialog by remember { mutableStateOf(false) }
    var phoneDigits by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var otpCode by remember { mutableStateOf("") }
    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var resendCooldownSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(resendCooldownSec) {
        if (resendCooldownSec > 0) {
            delay(1000L)
            resendCooldownSec--
        }
    }

    LaunchedEffect(firebaseReady) {
        if (!firebaseReady || credentialManager == null) {
            isCheckingSession = false
            return@LaunchedEffect
        }
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isCheckingSession = false
                onSignedIn()
            },
            onUnauthenticated = {
                isCheckingSession = false
            }
        )
    }

    fun sendOtp(forceResend: Boolean) {
        val cleaned = phoneDigits.filter { it.isDigit() }
        if (cleaned.length < 7 || cleaned.length > 15) {
            errorMessage = "Please enter a valid mobile number (7–15 digits)."
            return
        }
        val fullNumber = "${selectedCountry.dialCode}$cleaned"
        errorMessage = null
        infoMessage = null
        isSendingOtp = true
        startPhoneNumberVerification(
            context = context,
            phoneE164 = fullNumber,
            scope = scope,
            forceResendingToken = if (forceResend) resendToken else null,
            onCodeSent = { verId, token ->
                isSendingOtp = false
                verificationId = verId
                resendToken = token
                resendCooldownSec = 60
                infoMessage = "6-digit OTP sent to $fullNumber"
            },
            onAutoVerified = {
                isSendingOtp = false
                onSignedIn()
            },
            onError = { msg ->
                isSendingOtp = false
                errorMessage = msg
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF06112B), DeepNavy, RoyalBlue.copy(alpha = 0.65f), MidnightCanvas)
                    } else {
                        listOf(DeepNavy, RoyalBlue, ElectricBlue, Color(0xFFE5EFFD), PorcelainBackground)
                    }
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_dashboard_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.2f,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.TopCenter)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = SkyBlue.copy(alpha = 0.16f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.9f, size.height * 0.08f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.1f, size.height * 0.24f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Branding
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(90.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        TaskFlowBrandMark(sizeDp = 70)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "TaskFlow",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Plan. Organise. Achieve.",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuthFeatureBadge(Icons.Rounded.CloudDone, "Cloud Sync")
                    AuthFeatureBadge(Icons.Rounded.RestoreFromTrash, "30-Day Trash")
                    AuthFeatureBadge(Icons.Rounded.Lock, "Encrypted")
                }
            }

            Spacer(Modifier.height(26.dp))

            // Elevated Auth Card
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 4.dp,
                shadowElevation = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Welcome to TaskFlow",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Sign in or create your account using Gmail or your mobile number.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(18.dp))

                    // Auth Method Switcher (Google/Gmail vs Phone OTP)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AuthTabPill(
                                label = "Google / Gmail",
                                icon = Icons.Rounded.Mail,
                                selected = selectedTab == AuthTab.GMAIL,
                                tag = "auth_tab_gmail",
                                onClick = {
                                    selectedTab = AuthTab.GMAIL
                                    errorMessage = null
                                    infoMessage = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AuthTabPill(
                                label = "Phone OTP",
                                icon = Icons.Rounded.PhoneAndroid,
                                selected = selectedTab == AuthTab.PHONE,
                                tag = "auth_tab_phone",
                                onClick = {
                                    selectedTab = AuthTab.PHONE
                                    errorMessage = null
                                    infoMessage = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (errorMessage != null) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    if (infoMessage != null && errorMessage == null) {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            color = SuccessEmerald.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = infoMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "authTabContent"
                    ) { tab ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (tab) {
                                AuthTab.GMAIL -> {
                                    if (!firebaseReady) {
                                        MissingFirebaseBanner()
                                        Spacer(Modifier.height(14.dp))
                                        OfflineModeButton(onContinueOffline)
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Mail,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = "One-tap Gmail login picks your Google account directly — no password to remember.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(14.dp))
                                        Button(
                                            onClick = {
                                                if (isSigningIn) return@Button
                                                val cm = credentialManager ?: run {
                                                    errorMessage = "Google / Gmail Sign-In is unavailable on this device."
                                                    return@Button
                                                }
                                                errorMessage = null
                                                infoMessage = null
                                                isSigningIn = true
                                                onGoogleSignInClicked(
                                                    context = context,
                                                    credentialManager = cm,
                                                    scope = scope,
                                                    onAuthSuccess = {
                                                        isSigningIn = false
                                                        onSignedIn()
                                                    },
                                                    onAuthError = { msg ->
                                                        isSigningIn = false
                                                        errorMessage = msg
                                                    },
                                                    onAuthCancelled = {
                                                        isSigningIn = false
                                                    }
                                                )
                                            },
                                            enabled = !isSigningIn && !isCheckingSession,
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .testTag("google_sign_in_button")
                                        ) {
                                            if (isSigningIn || isCheckingSession) {
                                                CircularProgressIndicator(
                                                    color = Color.White,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(if (isCheckingSession) "Checking session..." else "Signing in...")
                                            } else {
                                                Icon(
                                                    Icons.Rounded.AccountCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = "Continue with Google / Gmail",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        OutlinedButton(
                                            onClick = {
                                                selectedTab = AuthTab.PHONE
                                                errorMessage = null
                                                infoMessage = null
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("phone_sign_in_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.PhoneAndroid,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "Use Phone Number Instead",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                AuthTab.PHONE -> {
                                    AnimatedContent(
                                        targetState = verificationId != null,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "phoneStep"
                                    ) { codeSent ->
                                        if (!codeSent) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(16.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                        modifier = Modifier
                                                            .height(56.dp)
                                                            .clickable { showCountryDialog = true }
                                                            .testTag("country_code_picker")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(selectedCountry.flag, fontSize = 18.sp)
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                selectedCountry.dialCode,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            Icon(
                                                                Icons.Rounded.KeyboardArrowDown,
                                                                contentDescription = "Select country code",
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }

                                                    OutlinedTextField(
                                                        value = phoneDigits,
                                                        onValueChange = { input ->
                                                            phoneDigits = input.filter { it.isDigit() }.take(15)
                                                            errorMessage = null
                                                        },
                                                        label = { Text("Mobile number") },
                                                        placeholder = { Text("9876543210") },
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                        shape = RoundedCornerShape(16.dp),
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("phone_number_input")
                                                    )
                                                }

                                                if (!firebaseReady) {
                                                    MissingFirebaseBanner()
                                                    OfflineModeButton(onContinueOffline)
                                                } else {
                                                    Button(
                                                        onClick = { sendOtp(forceResend = false) },
                                                        enabled = !isSendingOtp && phoneDigits.length >= 7,
                                                        shape = RoundedCornerShape(16.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(54.dp)
                                                            .testTag("send_otp_button")
                                                    ) {
                                                        if (isSendingOtp) {
                                                            CircularProgressIndicator(
                                                                color = Color.White,
                                                                strokeWidth = 2.dp,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                            Spacer(Modifier.width(10.dp))
                                                            Text("Sending OTP...")
                                                        } else {
                                                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(20.dp))
                                                            Spacer(Modifier.width(10.dp))
                                                            Text(
                                                                "Send OTP Code",
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = "We will send a 6-digit SMS verification code to sign in or create your TaskFlow account.",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }
                                            }
                                        } else {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "Code sent to ${selectedCountry.dialCode} $phoneDigits",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    TextButton(
                                                        onClick = {
                                                            verificationId = null
                                                            otpCode = ""
                                                            errorMessage = null
                                                            infoMessage = null
                                                        }
                                                    ) {
                                                        Icon(
                                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Change")
                                                    }
                                                }

                                                OutlinedTextField(
                                                    value = otpCode,
                                                    onValueChange = { input ->
                                                        otpCode = input.filter { it.isDigit() }.take(6)
                                                        errorMessage = null
                                                    },
                                                    label = { Text("6-digit OTP code") },
                                                    placeholder = { Text("• • • • • •") },
                                                    singleLine = true,
                                                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center,
                                                        letterSpacing = 8.sp
                                                    ),
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("otp_code_input")
                                                )

                                                Button(
                                                    onClick = {
                                                        val verId = verificationId ?: return@Button
                                                        if (otpCode.length != 6) {
                                                            errorMessage = "Please enter the full 6-digit OTP code."
                                                            return@Button
                                                        }
                                                        errorMessage = null
                                                        isVerifyingOtp = true
                                                        verifyPhoneOtpCode(
                                                            context = context,
                                                            scope = scope,
                                                            verificationId = verId,
                                                            smsCode = otpCode,
                                                            onAuthSuccess = {
                                                                isVerifyingOtp = false
                                                                onSignedIn()
                                                            },
                                                            onAuthError = { msg ->
                                                                isVerifyingOtp = false
                                                                errorMessage = msg
                                                            }
                                                        )
                                                    },
                                                    enabled = !isVerifyingOtp && otpCode.length == 6,
                                                    shape = RoundedCornerShape(16.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(54.dp)
                                                        .testTag("verify_otp_button")
                                                ) {
                                                    if (isVerifyingOtp) {
                                                        CircularProgressIndicator(
                                                            color = Color.White,
                                                            strokeWidth = 2.dp,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(Modifier.width(10.dp))
                                                        Text("Verifying...")
                                                    } else {
                                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            "Verify & Sign In",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }

                                                TextButton(
                                                    onClick = { sendOtp(forceResend = true) },
                                                    enabled = resendCooldownSec == 0 && !isSendingOtp,
                                                    modifier = Modifier.testTag("resend_otp_button")
                                                ) {
                                                    Text(
                                                        if (resendCooldownSec > 0) "Resend OTP in ${resendCooldownSec}s" else "Resend OTP Code"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAccountModeNote = true },
                            modifier = Modifier.testTag("create_account_info_button")
                        ) {
                            Text("Create Account", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(
                            onClick = { showAccountModeNote = true },
                            modifier = Modifier.testTag("login_info_button")
                        ) {
                            Text("Login Help", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Security,
                            contentDescription = null,
                            tint = SkyBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Each account is isolated in private encrypted cloud storage.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (showCountryDialog) {
        AlertDialog(
            onDismissRequest = { showCountryDialog = false },
            title = { Text("Select Country Code", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    COUNTRY_DIAL_OPTIONS.forEach { option ->
                        val active = option == selectedCountry
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCountry = option
                                    showCountryDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${option.flag}  ${option.name}", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    option.dialCode,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCountryDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAccountModeNote) {
        AlertDialog(
            onDismissRequest = { showAccountModeNote = false },
            icon = { Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Sign-In & Account Help", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "• Google / Gmail: Tap Continue with Google / Gmail to create a new account automatically or sign back into your existing Gmail account with instant cloud sync.\n\n• Phone Number (OTP): Switch to the Phone OTP tab, enter your mobile number, and verify the 6-digit SMS code (requires enabling Phone sign-in in Firebase Console).\n\n• Password-based email login requires enabling Email/Password in Firebase Console.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = { showAccountModeNote = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AuthTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        label = "authTabBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "authTabFg"
    )
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = bg,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MissingFirebaseBanner() {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Cloud sign-in (Gmail & Phone OTP) is not configured in this APK build yet (missing google-services.json). Open TaskFlow in Offline Mode to use all local tools, alarms, ringtones, and live weather.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun OfflineModeButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("continue_offline_button")
    ) {
        Icon(
            Icons.Rounded.PhoneAndroid,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Continue in Offline Mode",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AuthFeatureBadge(icon: ImageVector, label: String) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = CircleShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}
