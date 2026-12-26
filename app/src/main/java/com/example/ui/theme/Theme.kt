package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class RrThemeConfig(
    val themeMode: String = "BLUE_PURPLE",   // BLUE_PURPLE, LIGHT, DARK, BLACK_BLUE, WHITE_BLUE
    val accentKey: String = "PURPLE",        // BLUE, PURPLE, CYAN, ROSE, EMERALD, AMBER, INDIGO
    val cardStyle: String = "ELEVATED",      // ELEVATED, GLASS, FLAT
    val backgroundStyle: String = "AURORA",  // AURORA, MIDNIGHT, SERENITY, GALLERY, GRADIENT, SOLID, SOFT
    val iconStyle: String = "GRADIENT",      // GRADIENT, SOFT
    val fontScale: Float = 1.0f,
    val isDark: Boolean = false,
    val hasImageBackground: Boolean = false,
    val backgroundDimAlpha: Float = 0.25f
)

val LocalTaskFlowThemeStyle = staticCompositionLocalOf { "BLUE_PURPLE" }
val LocalRrThemeConfig = staticCompositionLocalOf { RrThemeConfig() }

fun accentColorForKey(key: String): Color = when (key.uppercase()) {
    "BLUE" -> Color(0xFF2563EB)
    "CYAN" -> Color(0xFF06B6D4)
    "ROSE" -> Color(0xFFEC4899)
    "EMERALD" -> Color(0xFF10B981)
    "AMBER" -> Color(0xFFF59E0B)
    "INDIGO" -> Color(0xFF4F46E5)
    else -> Color(0xFF7C3AED) // PURPLE
}

fun secondaryAccentForKey(key: String): Color = when (key.uppercase()) {
    "BLUE" -> Color(0xFF7C3AED)
    "CYAN" -> Color(0xFF3B82F6)
    "ROSE" -> Color(0xFF8B5CF6)
    "EMERALD" -> Color(0xFF0EA5E9)
    "AMBER" -> Color(0xFFEC4899)
    "INDIGO" -> Color(0xFF06B6D4)
    else -> Color(0xFF2563EB) // BLUE
}

fun normalizeTaskFlowDesign(themeMode: String): String = when (themeMode.uppercase()) {
    "LIGHT" -> "LIGHT"
    "DARK" -> "DARK"
    "BLACK_BLUE", "BLACK" -> "BLACK_BLUE"
    "WHITE_BLUE", "SKY" -> "WHITE_BLUE"
    "SYSTEM" -> "BLUE_PURPLE"
    else -> "BLUE_PURPLE"
}

fun heroGradientForDesign(themeMode: String, accentKey: String = "PURPLE"): List<Color> {
    val accent = accentColorForKey(accentKey)
    val partner = secondaryAccentForKey(accentKey)
    return when (normalizeTaskFlowDesign(themeMode)) {
        "BLACK_BLUE" -> listOf(Color(0xFF0A193D), Color(0xFF1D4ED8), Color(0xFF2563EB))
        "WHITE_BLUE" -> listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF38BDF8))
        "DARK" -> listOf(Color(0xFF1E1B4B), partner, accent)
        "LIGHT" -> listOf(partner, Color(0xFF4F46E5), accent)
        else -> listOf(Color(0xFF1D4ED8), Color(0xFF4F46E5), accent)
    }
}

@Composable
fun taskFlowHeroGradient(): List<Color> {
    val cfg = LocalRrThemeConfig.current
    return heroGradientForDesign(cfg.themeMode, cfg.accentKey)
}

fun isTaskFlowDark(themeMode: String): Boolean {
    val norm = normalizeTaskFlowDesign(themeMode)
    return norm == "DARK" || norm == "BLACK_BLUE"
}

private fun buildColorScheme(design: String, accentKey: String, systemDark: Boolean): Pair<ColorScheme, Boolean> {
    val primary = accentColorForKey(accentKey)
    val secondary = secondaryAccentForKey(accentKey)

    return when (design) {
        "DARK" -> darkColorScheme(
            primary = primary.copy(alpha = 0.92f),
            onPrimary = PureWhite,
            primaryContainer = Color(0xFF242D5C),
            onPrimaryContainer = Color(0xFFE0E7FF),
            secondary = secondary,
            onSecondary = PureWhite,
            secondaryContainer = Color(0xFF1B2B52),
            onSecondaryContainer = Color(0xFFDBEAFE),
            tertiary = Color(0xFF38BDF8),
            onTertiary = MidnightCanvas,
            tertiaryContainer = Color(0xFF163554),
            onTertiaryContainer = Color(0xFFE0F2FE),
            background = MidnightCanvas,
            onBackground = DarkTextPrimary,
            surface = MidnightSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = MidnightElevated,
            onSurfaceVariant = DarkTextSecondary,
            outline = MidnightBorder,
            outlineVariant = Color(0xFF212D50),
            error = Color(0xFFF87171),
            onError = MidnightCanvas,
            errorContainer = DangerDarkSoft,
            onErrorContainer = Color(0xFFFECACA)
        ) to true

        "BLACK_BLUE" -> darkColorScheme(
            primary = Color(0xFF3B82F6),
            onPrimary = PureWhite,
            primaryContainer = Color(0xFF102A66),
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = Color(0xFF06B6D4),
            onSecondary = TrueBlack,
            secondaryContainer = Color(0xFF0C2B42),
            onSecondaryContainer = Color(0xFFCFFAFE),
            tertiary = Color(0xFF8B5CF6),
            onTertiary = PureWhite,
            tertiaryContainer = Color(0xFF251A52),
            onTertiaryContainer = Color(0xFFEDE9FE),
            background = TrueBlack,
            onBackground = Color(0xFFF1F5FF),
            surface = TrueBlackSurface,
            onSurface = Color(0xFFF1F5FF),
            surfaceVariant = TrueBlackElevated,
            onSurfaceVariant = Color(0xFF93A8D1),
            outline = Color(0xFF1E2D52),
            outlineVariant = Color(0xFF162242),
            error = Color(0xFFF87171),
            onError = TrueBlack,
            errorContainer = DangerDarkSoft,
            onErrorContainer = Color(0xFFFECACA)
        ) to true

        "WHITE_BLUE" -> lightColorScheme(
            primary = Color(0xFF1D4ED8),
            onPrimary = PureWhite,
            primaryContainer = Color(0xFFDBEAFE),
            onPrimaryContainer = Color(0xFF1E3A8A),
            secondary = Color(0xFF0EA5E9),
            onSecondary = PureWhite,
            secondaryContainer = Color(0xFFE0F2FE),
            onSecondaryContainer = Color(0xFF0C4A6E),
            tertiary = Color(0xFF4F46E5),
            onTertiary = PureWhite,
            tertiaryContainer = Color(0xFFE0E7FF),
            onTertiaryContainer = Color(0xFF312E81),
            background = PureWhite,
            onBackground = SlateInk,
            surface = Color(0xFFF8FAFF),
            onSurface = SlateInk,
            surfaceVariant = Color(0xFFEFF5FF),
            onSurfaceVariant = SlateMuted,
            outline = Color(0xFFBFDBFE),
            outlineVariant = Color(0xFFDBEAFE),
            error = DangerRose,
            onError = PureWhite,
            errorContainer = DangerSoft,
            onErrorContainer = Color(0xFF991B1B)
        ) to false

        "LIGHT" -> lightColorScheme(
            primary = primary,
            onPrimary = PureWhite,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = SlateInk,
            secondary = secondary,
            onSecondary = PureWhite,
            secondaryContainer = secondary.copy(alpha = 0.14f),
            onSecondaryContainer = SlateInk,
            tertiary = Color(0xFF06B6D4),
            onTertiary = PureWhite,
            tertiaryContainer = Color(0xFFCFFAFE),
            onTertiaryContainer = Color(0xFF155E75),
            background = Color(0xFFF7F9FC),
            onBackground = SlateInk,
            surface = PureWhite,
            onSurface = SlateInk,
            surfaceVariant = Color(0xFFEEF2F8),
            onSurfaceVariant = SlateMuted,
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = DangerRose,
            onError = PureWhite,
            errorContainer = DangerSoft,
            onErrorContainer = Color(0xFF991B1B)
        ) to false

        else -> { // BLUE_PURPLE flagship RR REMINDER theme
            if (systemDark && design == "SYSTEM") {
                buildColorScheme("DARK", accentKey, true)
            } else {
                lightColorScheme(
                    primary = if (accentKey.equals("PURPLE", true)) BrandPurple else primary,
                    onPrimary = PureWhite,
                    primaryContainer = LavenderContainer,
                    onPrimaryContainer = Color(0xFF3B0764),
                    secondary = BrandBlue,
                    onSecondary = PureWhite,
                    secondaryContainer = Color(0xFFDBEAFE),
                    onSecondaryContainer = Color(0xFF1E3A8A),
                    tertiary = BrandCyan,
                    onTertiary = PureWhite,
                    tertiaryContainer = CyanSoft,
                    onTertiaryContainer = Color(0xFF155E75),
                    background = CloudBackground,
                    onBackground = SlateInk,
                    surface = PureWhite,
                    onSurface = SlateInk,
                    surfaceVariant = SurfaceMuted,
                    onSurfaceVariant = SlateMuted,
                    outline = Color(0xFFC7D2FE),
                    outlineVariant = DividerLight,
                    error = DangerRose,
                    onError = PureWhite,
                    errorContainer = DangerSoft,
                    onErrorContainer = Color(0xFF991B1B)
                ) to false
            }
        }
    }
}

private fun scaledTypography(base: Typography, scale: Float): Typography {
    if (scale == 1.0f) return base
    return Typography(
        displayLarge = base.displayLarge.copy(fontSize = base.displayLarge.fontSize * scale, lineHeight = base.displayLarge.lineHeight * scale),
        displayMedium = base.displayMedium.copy(fontSize = base.displayMedium.fontSize * scale, lineHeight = base.displayMedium.lineHeight * scale),
        displaySmall = base.displaySmall.copy(fontSize = base.displaySmall.fontSize * scale, lineHeight = base.displaySmall.lineHeight * scale),
        headlineLarge = base.headlineLarge.copy(fontSize = base.headlineLarge.fontSize * scale, lineHeight = base.headlineLarge.lineHeight * scale),
        headlineMedium = base.headlineMedium.copy(fontSize = base.headlineMedium.fontSize * scale, lineHeight = base.headlineMedium.lineHeight * scale),
        headlineSmall = base.headlineSmall.copy(fontSize = base.headlineSmall.fontSize * scale, lineHeight = base.headlineSmall.lineHeight * scale),
        titleLarge = base.titleLarge.copy(fontSize = base.titleLarge.fontSize * scale, lineHeight = base.titleLarge.lineHeight * scale),
        titleMedium = base.titleMedium.copy(fontSize = base.titleMedium.fontSize * scale, lineHeight = base.titleMedium.lineHeight * scale),
        titleSmall = base.titleSmall.copy(fontSize = base.titleSmall.fontSize * scale, lineHeight = base.titleSmall.lineHeight * scale),
        bodyLarge = base.bodyLarge.copy(fontSize = base.bodyLarge.fontSize * scale, lineHeight = base.bodyLarge.lineHeight * scale),
        bodyMedium = base.bodyMedium.copy(fontSize = base.bodyMedium.fontSize * scale, lineHeight = base.bodyMedium.lineHeight * scale),
        bodySmall = base.bodySmall.copy(fontSize = base.bodySmall.fontSize * scale, lineHeight = base.bodySmall.lineHeight * scale),
        labelLarge = base.labelLarge.copy(fontSize = base.labelLarge.fontSize * scale, lineHeight = base.labelLarge.lineHeight * scale),
        labelMedium = base.labelMedium.copy(fontSize = base.labelMedium.fontSize * scale, lineHeight = base.labelMedium.lineHeight * scale),
        labelSmall = base.labelSmall.copy(fontSize = base.labelSmall.fontSize * scale, lineHeight = base.labelSmall.lineHeight * scale)
    )
}

@Composable
fun TaskFlowTheme(
    themeMode: String = "BLUE_PURPLE",
    accentKey: String = "PURPLE",
    cardStyle: String = "ELEVATED",
    backgroundStyle: String = "AURORA",
    iconStyle: String = "GRADIENT",
    fontScale: Float = 1.0f,
    backgroundDimAlpha: Float = 0.25f,
    content: @Composable () -> Unit
) {
    val design = normalizeTaskFlowDesign(themeMode)
    val systemDark = isSystemInDarkTheme()
    val (baseScheme, isDark) = buildColorScheme(design, accentKey, systemDark)
    val isImageBg = backgroundStyle.uppercase() in setOf("AURORA", "MIDNIGHT", "SERENITY", "GALLERY")
    val colorScheme = if (isImageBg) baseScheme.copy(background = Color.Transparent) else baseScheme
    val clampedScale = fontScale.coerceIn(0.88f, 1.2f)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val shapes = Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp)
    )

    val cfg = RrThemeConfig(
        themeMode = design,
        accentKey = accentKey,
        cardStyle = cardStyle,
        backgroundStyle = backgroundStyle,
        iconStyle = iconStyle,
        fontScale = clampedScale,
        isDark = isDark,
        hasImageBackground = isImageBg,
        backgroundDimAlpha = backgroundDimAlpha.coerceIn(0.0f, 0.78f)
    )

    CompositionLocalProvider(
        LocalTaskFlowThemeStyle provides design,
        LocalRrThemeConfig provides cfg
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography(TaskFlowTypography, clampedScale),
            shapes = shapes,
            content = content
        )
    }
}
