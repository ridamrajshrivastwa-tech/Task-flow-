package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.UserPreferences
import com.example.ui.components.BG_STYLE_GALLERY
import com.example.ui.components.BG_STYLE_GRADIENT
import com.example.ui.components.BG_STYLE_SOFT
import com.example.ui.components.BG_STYLE_SOLID
import com.example.ui.components.BUILT_IN_WALLPAPERS
import com.example.ui.components.GradientHeroCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StyledCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.TaskFlowBrandMark
import com.example.ui.components.WallpaperOption
import com.example.ui.components.customBackgroundFile
import com.example.ui.components.isImageBackgroundStyle
import com.example.ui.components.saveCustomBackgroundFromUri
import com.example.ui.theme.accentColorForKey
import com.example.ui.theme.heroGradientForDesign
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class ThemePresetOption(
    val key: String,
    val title: String,
    val subtitle: String,
    val swatchA: Color,
    val swatchB: Color
)

private data class AccentOption(val key: String, val label: String)

private data class MyDayToggleOption(val key: String, val label: String)

@Composable
fun ThemeStudioScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetAccentKey: (String) -> Unit,
    onSetCardStyle: (String) -> Unit,
    onSetBackgroundStyle: (String) -> Unit,
    onSetIconStyle: (String) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetMyDaySectionsCsv: (String) -> Unit,
    onSetCustomBackgroundSelected: (Long) -> Unit = {},
    onSetBackgroundDimAlpha: (Float) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customBgFile = remember(context, prefs.customBackgroundVersion) {
        customBackgroundFile(context).takeIf { it.exists() && it.length() > 0L }
    }
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = saveCustomBackgroundFromUri(context, uri)
                if (saved) {
                    onSetCustomBackgroundSelected(System.currentTimeMillis())
                    Toast.makeText(context, "Background updated from gallery", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val openGalleryPicker = {
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }
    val presets = listOf(
        ThemePresetOption("BLUE_PURPLE", "Blue & Purple", "Flagship Task Flow look", Color(0xFF2563EB), Color(0xFF7C3AED)),
        ThemePresetOption("LIGHT", "Light", "Clean bright canvas", Color(0xFFFFFFFF), Color(0xFF6366F1)),
        ThemePresetOption("DARK", "Dark", "Deep indigo night", Color(0xFF0F172A), Color(0xFF7C3AED)),
        ThemePresetOption("BLACK_BLUE", "Black & Blue", "OLED midnight blue", Color(0xFF030712), Color(0xFF2563EB)),
        ThemePresetOption("WHITE_BLUE", "White & Blue", "Crisp sky daylight", Color(0xFFFFFFFF), Color(0xFF0EA5E9))
    )
    val accents = listOf(
        AccentOption("PURPLE", "Purple"),
        AccentOption("BLUE", "Blue"),
        AccentOption("INDIGO", "Indigo"),
        AccentOption("CYAN", "Cyan"),
        AccentOption("ROSE", "Rose"),
        AccentOption("EMERALD", "Emerald"),
        AccentOption("AMBER", "Amber")
    )
    val myDaySections = listOf(
        MyDayToggleOption("CLOCK", "Live Time & Date"),
        MyDayToggleOption("WEATHER", "Weather Card"),
        MyDayToggleOption("ALARMS", "Upcoming Alarms"),
        MyDayToggleOption("REMINDERS", "Today's Reminders"),
        MyDayToggleOption("TASKS", "Pending Tasks"),
        MyDayToggleOption("EVENTS", "Calendar Events"),
        MyDayToggleOption("HABITS", "Habit Progress"),
        MyDayToggleOption("SHORTCUTS", "Focus, Meditation & AI")
    )
    val enabledSections = prefs.myDaySectionsCsv
        .split(",")
        .map { it.trim().uppercase() }
        .filter { it.isNotEmpty() }
        .toSet()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SubScreenTopBar(
                title = "Theme Studio",
                subtitle = "Customize Task Flow appearance",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val previewGradient = heroGradientForDesign(prefs.themeMode, prefs.accentKey)
                GradientHeroCard(colors = previewGradient) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TaskFlowBrandMark(sizeDp = 42)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Task Flow",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Live Theme Preview",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = if (prefs.use24HourClock) "21:30" else "9:30 PM",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Morning Meditation & Focus",
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "Custom ringtones • ${prefs.cardStyle.lowercase().replaceFirstChar { it.uppercase() }} cards",
                                        color = Color.White.copy(alpha = 0.8f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Colour Themes")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    presets.forEach { preset ->
                        val selected = prefs.themeMode.equals(preset.key, true)
                        StyledCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_preset_${preset.key.lowercase()}"),
                            borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            onClick = { onSetThemeMode(preset.key) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.linearGradient(listOf(preset.swatchA, preset.swatchB)))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Accent Colour")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    accents.forEach { accent ->
                        val color = accentColorForKey(accent.key)
                        val selected = prefs.accentKey.equals(accent.key, true)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSetAccentKey(accent.key) }
                                .padding(6.dp)
                                .testTag("theme_accent_${accent.key.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.6f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected accent",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = accent.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ViewQuilt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Card Style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ELEVATED" to "Elevated", "GLASS" to "Glass", "FLAT" to "Flat").forEach { (k, label) ->
                                FilterChip(
                                    selected = prefs.cardStyle.equals(k, true),
                                    onClick = { onSetCardStyle(k) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("card_style_${k.lowercase()}")
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("App Background Design", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Choose a built-in wallpaper or pick your own photo from gallery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BUILT_IN_WALLPAPERS.forEach { option ->
                                val selected = prefs.backgroundStyle.equals(option.id, ignoreCase = true)
                                WallpaperPreviewCard(
                                    option = option,
                                    selected = selected,
                                    customBgFile = customBgFile,
                                    customBgVersion = prefs.customBackgroundVersion,
                                    onClick = {
                                        if (option.isGallery && customBgFile == null) {
                                            openGalleryPicker()
                                        } else {
                                            onSetBackgroundStyle(option.id)
                                        }
                                    }
                                )
                            }
                        }
                        Button(
                            onClick = openGalleryPicker,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("bg_pick_gallery_button")
                        ) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (customBgFile != null) "Change Photo from Gallery" else "Choose Photo from Gallery",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (isImageBackgroundStyle(prefs.backgroundStyle)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.Opacity,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Readability Overlay",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        "${(prefs.backgroundDimAlpha * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Slider(
                                    value = prefs.backgroundDimAlpha.coerceIn(0f, 0.75f),
                                    onValueChange = onSetBackgroundDimAlpha,
                                    valueRange = 0f..0.75f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bg_dim_slider")
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Plain Styles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                BG_STYLE_GRADIENT to "Gradient",
                                BG_STYLE_SOFT to "Soft",
                                BG_STYLE_SOLID to "Solid"
                            ).forEach { (k, label) ->
                                FilterChip(
                                    selected = prefs.backgroundStyle.equals(k, true),
                                    onClick = { onSetBackgroundStyle(k) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("bg_style_${k.lowercase()}")
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Icon Style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("GRADIENT" to "Gradient", "SOFT" to "Soft Pastel").forEach { (k, label) ->
                                FilterChip(
                                    selected = prefs.iconStyle.equals(k, true),
                                    onClick = { onSetIconStyle(k) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("icon_style_${k.lowercase()}")
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Font Size", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.92f to "Small", 1.0f to "Normal", 1.12f to "Large").forEach { (scale, label) ->
                                val selected = kotlin.math.abs(prefs.fontScale - scale) < 0.04f
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetFontScale(scale) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("font_scale_${label.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("24-Hour Clock Format", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Applies to Home, Alarms, World Clock & Widgets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.use24HourClock,
                            onCheckedChange = onSetUse24HourClock,
                            modifier = Modifier.testTag("theme_24h_switch")
                        )
                    }
                }
            }

            item {
                StyledCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Customize My Day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Choose which smart cards appear on your Home dashboard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        myDaySections.forEach { option ->
                            val isOn = option.key in enabledSections
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = isOn,
                                    onCheckedChange = { checked ->
                                        val updated = enabledSections.toMutableSet()
                                        if (checked) updated.add(option.key) else updated.remove(option.key)
                                        onSetMyDaySectionsCsv(
                                            myDaySections.map { it.key }.filter { it in updated }.joinToString(",")
                                        )
                                    },
                                    modifier = Modifier.testTag("myday_toggle_${option.key.lowercase()}")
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
private fun WallpaperPreviewCard(
    option: WallpaperOption,
    selected: Boolean,
    customBgFile: java.io.File?,
    customBgVersion: Long,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, borderColor),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .width(104.dp)
            .height(144.dp)
            .testTag("bg_card_${option.id.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                option.isGallery && customBgFile != null -> {
                    val model = remember(customBgFile, customBgVersion) {
                        ImageRequest.Builder(context)
                            .data(customBgFile)
                            .setParameter("v", customBgVersion)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = model,
                        contentDescription = option.label,
                        contentScale = ContentScale.Crop,
                        placeholder = if (isInspection) painterResource(R.drawable.img_bg_aurora) else null,
                        error = if (isInspection) painterResource(R.drawable.img_bg_aurora) else null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                option.isGallery -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.secondaryContainer
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 26.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = option.label,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                "Pick Photo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                else -> {
                    val resId = option.previewRes ?: R.drawable.img_bg_aurora
                    AsyncImage(
                        model = resId,
                        contentDescription = option.label,
                        contentScale = ContentScale.Crop,
                        placeholder = if (isInspection) painterResource(resId) else null,
                        error = if (isInspection) painterResource(resId) else null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Selected wallpaper",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp)
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

