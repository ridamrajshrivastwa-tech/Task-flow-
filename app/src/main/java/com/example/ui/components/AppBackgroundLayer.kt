package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.MidnightCanvas
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

const val CUSTOM_BG_FILENAME = "rr_custom_background.jpg"

const val BG_STYLE_AURORA = "AURORA"
const val BG_STYLE_MIDNIGHT = "MIDNIGHT"
const val BG_STYLE_SERENITY = "SERENITY"
const val BG_STYLE_GALLERY = "GALLERY"
const val BG_STYLE_GRADIENT = "GRADIENT"
const val BG_STYLE_SOFT = "SOFT"
const val BG_STYLE_SOLID = "SOLID"

data class WallpaperOption(
    val id: String,
    val label: String,
    val subtitle: String,
    @DrawableRes val previewRes: Int?,
    val isGallery: Boolean = false
)

val BUILT_IN_WALLPAPERS = listOf(
    WallpaperOption(
        id = BG_STYLE_AURORA,
        label = "Aurora Silk",
        subtitle = "Blue & lavender waves",
        previewRes = R.drawable.img_bg_aurora
    ),
    WallpaperOption(
        id = BG_STYLE_SERENITY,
        label = "Serenity Mist",
        subtitle = "Soft sky watercolor",
        previewRes = R.drawable.img_bg_serenity
    ),
    WallpaperOption(
        id = BG_STYLE_MIDNIGHT,
        label = "Midnight Glow",
        subtitle = "Deep sapphire aurora",
        previewRes = R.drawable.img_bg_midnight
    ),
    WallpaperOption(
        id = BG_STYLE_GALLERY,
        label = "Gallery Photo",
        subtitle = "Pick from your phone",
        previewRes = null,
        isGallery = true
    )
)

fun isImageBackgroundStyle(style: String): Boolean {
    return when (style.uppercase()) {
        BG_STYLE_AURORA,
        BG_STYLE_MIDNIGHT,
        BG_STYLE_SERENITY,
        BG_STYLE_GALLERY -> true
        else -> false
    }
}

@DrawableRes
fun wallpaperDrawableForStyle(style: String): Int? = when (style.uppercase()) {
    BG_STYLE_AURORA -> R.drawable.img_bg_aurora
    BG_STYLE_MIDNIGHT -> R.drawable.img_bg_midnight
    BG_STYLE_SERENITY -> R.drawable.img_bg_serenity
    else -> null
}

fun customBackgroundFile(context: Context): File = File(context.filesDir, CUSTOM_BG_FILENAME)

suspend fun saveCustomBackgroundFromUri(context: Context, uri: Uri): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val destination = customBackgroundFile(context)
            val tempFile = File(context.filesDir, "$CUSTOM_BG_FILENAME.tmp")
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext false
            input.use { stream ->
                FileOutputStream(tempFile).use { output ->
                    stream.copyTo(output)
                }
            }
            if (!tempFile.exists() || tempFile.length() == 0L) {
                tempFile.delete()
                return@withContext false
            }
            if (destination.exists()) {
                destination.delete()
            }
            tempFile.renameTo(destination)
        }.getOrDefault(false)
    }

@Composable
fun RrAppBackground(
    backgroundStyle: String,
    customBackgroundVersion: Long,
    dimAlpha: Float,
    isDark: Boolean,
    fallbackColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val normalizedStyle = backgroundStyle.uppercase()
    val customFile = remember(context, customBackgroundVersion) {
        customBackgroundFile(context).takeIf { it.exists() && it.length() > 0L }
    }
    val showImage = isImageBackgroundStyle(normalizedStyle)
    val clampedDim = dimAlpha.coerceIn(0f, 0.78f)
    val scrimColor = if (isDark) MidnightCanvas else PureWhite

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(fallbackColor)
    ) {
        if (showImage) {
            val imageModel: Any = remember(normalizedStyle, customFile, customBackgroundVersion) {
                if (normalizedStyle == BG_STYLE_GALLERY && customFile != null) {
                    ImageRequest.Builder(context)
                        .data(customFile)
                        .setParameter("v", customBackgroundVersion)
                        .crossfade(true)
                        .build()
                } else {
                    wallpaperDrawableForStyle(normalizedStyle) ?: R.drawable.img_bg_aurora
                }
            }
            val fallbackRes = wallpaperDrawableForStyle(normalizedStyle) ?: R.drawable.img_bg_aurora
            val previewPainter = if (isInspection) painterResource(fallbackRes) else null

            AsyncImage(
                model = imageModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier.matchParentSize()
            )

            if (clampedDim > 0f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(scrimColor.copy(alpha = clampedDim))
                )
            }
        }
        content()
    }
}
