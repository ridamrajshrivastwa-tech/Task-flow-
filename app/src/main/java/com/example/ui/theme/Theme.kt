package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val TaskFlowLightColors = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = CrispWhite,
    primaryContainer = IceBlueContainer,
    onPrimaryContainer = DeepNavy,
    secondary = SkyBlue,
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = IndigoAccent,
    onTertiary = CrispWhite,
    background = PorcelainBackground,
    onBackground = SlateInk,
    surface = CrispWhite,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFEDF2FA),
    onSurfaceVariant = SlateMuted,
    outline = SoftBlueBorder,
    outlineVariant = Color(0xFFE6EEF9),
    error = DangerRose,
    onError = CrispWhite,
    errorContainer = DangerSoft,
    onErrorContainer = Color(0xFF991B1B)
)

private val TaskFlowDarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = MidnightCanvas,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = LuminousCyan,
    onSecondary = MidnightCanvas,
    secondaryContainer = Color(0xFF0C3553),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF818CF8),
    onTertiary = MidnightCanvas,
    background = MidnightCanvas,
    onBackground = DarkInk,
    surface = MidnightSurface,
    onSurface = DarkInk,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = DarkMuted,
    outline = MidnightBorder,
    outlineVariant = Color(0xFF1D2C47),
    error = Color(0xFFF87171),
    onError = MidnightCanvas,
    errorContainer = Color(0xFF511C21),
    onErrorContainer = Color(0xFFFECACA)
)

private val TaskFlowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TaskFlowTheme(
    themeMode: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode.uppercase()) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemDark
    }
    val colorScheme = if (darkTheme) TaskFlowDarkColors else TaskFlowLightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TaskFlowTypography,
        shapes = TaskFlowShapes,
        content = content
    )
}
