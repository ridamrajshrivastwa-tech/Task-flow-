package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalTaskFlowThemeStyle = staticCompositionLocalOf { "SKY" }

private val SkyBlueColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = IceBlue,
    onPrimaryContainer = DeepNavy,
    secondary = SkyBlue,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFD6F4FF),
    onSecondaryContainer = SlateInk,
    tertiary = BlossomPink,
    onTertiary = PureWhite,
    tertiaryContainer = PinkContainer,
    onTertiaryContainer = BerryInk,
    background = CloudBackground,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = SlateMuted,
    outline = Color(0xFFAAD2F5),
    outlineVariant = DividerLight,
    error = DangerRose,
    onError = PureWhite,
    errorContainer = DangerSoft,
    onErrorContainer = BerryInk
)

private val BlossomPinkColorScheme = lightColorScheme(
    primary = BlossomPink,
    onPrimary = PureWhite,
    primaryContainer = PinkContainer,
    onPrimaryContainer = BerryInk,
    secondary = SoftPink,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFFFE4F0),
    onSecondaryContainer = BerryInk,
    tertiary = SkyBlue,
    onTertiary = PureWhite,
    tertiaryContainer = IceBlue,
    onTertiaryContainer = DeepNavy,
    background = PinkWash,
    onBackground = BerryInk,
    surface = PureWhite,
    onSurface = BerryInk,
    surfaceVariant = Color(0xFFFFEBF3),
    onSurfaceVariant = Color(0xFFA2527C),
    outline = Color(0xFFF5B7D2),
    outlineVariant = Color(0xFFFBD4E5),
    error = Color(0xFFE11D64),
    onError = PureWhite,
    errorContainer = Color(0xFFFFE4EE),
    onErrorContainer = BerryInk
)

private val MintGreenColorScheme = lightColorScheme(
    primary = MintGreen,
    onPrimary = PureWhite,
    primaryContainer = MintContainer,
    onPrimaryContainer = TealInk,
    secondary = TealAccent,
    onSecondary = PureWhite,
    secondaryContainer = TealSoft,
    onSecondaryContainer = TealInk,
    tertiary = ElectricBlue,
    onTertiary = PureWhite,
    tertiaryContainer = IceBlue,
    onTertiaryContainer = DeepNavy,
    background = MintWash,
    onBackground = TealInk,
    surface = PureWhite,
    onSurface = TealInk,
    surfaceVariant = Color(0xFFE2F9EE),
    onSurfaceVariant = Color(0xFF3E7E6E),
    outline = Color(0xFF9DE6C7),
    outlineVariant = Color(0xFFC8F3E0),
    error = DangerRose,
    onError = PureWhite,
    errorContainer = DangerSoft,
    onErrorContainer = BerryInk
)

private val RainbowPastelColorScheme = lightColorScheme(
    primary = LavenderAccent,
    onPrimary = PureWhite,
    primaryContainer = LavenderContainer,
    onPrimaryContainer = Color(0xFF3F459A),
    secondary = SoftPink,
    onSecondary = PureWhite,
    secondaryContainer = PinkContainer,
    onSecondaryContainer = BerryInk,
    tertiary = LightMint,
    onTertiary = PureWhite,
    tertiaryContainer = MintContainer,
    onTertiaryContainer = TealInk,
    background = PastelWash,
    onBackground = Color(0xFF36487D),
    surface = PureWhite,
    onSurface = Color(0xFF36487D),
    surfaceVariant = Color(0xFFF0ECFF),
    onSurfaceVariant = Color(0xFF6B73A8),
    outline = Color(0xFFC7C2F8),
    outlineVariant = Color(0xFFE3DFFC),
    error = DangerRose,
    onError = PureWhite,
    errorContainer = DangerSoft,
    onErrorContainer = BerryInk
)

fun normalizeTaskFlowDesign(themeMode: String): String = when (themeMode.uppercase()) {
    "BLOSSOM", "PINK" -> "BLOSSOM"
    "MINT", "GREEN" -> "MINT"
    "PASTEL", "RAINBOW" -> "PASTEL"
    else -> "SKY" // Maps legacy SYSTEM, LIGHT, DARK to bright Sky Blue & White
}

fun heroGradientForDesign(themeMode: String): List<Color> = when (normalizeTaskFlowDesign(themeMode)) {
    "BLOSSOM" -> listOf(Color(0xFFEC4899), Color(0xFFF472B6), Color(0xFF7DD3FC))
    "MINT" -> listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFF38BDF8))
    "PASTEL" -> listOf(Color(0xFF7C8AF2), Color(0xFFF472B6), Color(0xFF38BDF8), Color(0xFF34D399))
    else -> listOf(Color(0xFF2B7CE9), Color(0xFF38BDF8), Color(0xFF67E8F9))
}

@Composable
fun taskFlowHeroGradient(): List<Color> = heroGradientForDesign(LocalTaskFlowThemeStyle.current)

fun isTaskFlowDark(@Suppress("UNUSED_PARAMETER") themeMode: String): Boolean = false

private fun colorSchemeFor(design: String): ColorScheme = when (design) {
    "BLOSSOM" -> BlossomPinkColorScheme
    "MINT" -> MintGreenColorScheme
    "PASTEL" -> RainbowPastelColorScheme
    else -> SkyBlueColorScheme
}

@Composable
fun TaskFlowTheme(
    themeMode: String = "SKY",
    content: @Composable () -> Unit
) {
    val design = normalizeTaskFlowDesign(themeMode)
    val colorScheme = colorSchemeFor(design)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
            }
        }
    }

    val shapes = Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )

    CompositionLocalProvider(LocalTaskFlowThemeStyle provides design) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TaskFlowTypography,
            shapes = shapes,
            content = content
        )
    }
}
