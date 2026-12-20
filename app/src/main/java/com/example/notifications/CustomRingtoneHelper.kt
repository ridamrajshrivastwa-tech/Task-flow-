package com.example.notifications

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import java.io.File

private const val TAG = "CustomRingtoneHelper"

object CustomRingtoneHelper {
    const val URI_PREFIX = "uri:"

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    @Volatile
    private var activeRingtone: Ringtone? = null

    fun encodeCustomUri(uri: Uri): String = "$URI_PREFIX$uri"

    fun isCustomUri(soundKey: String): Boolean = soundKey.startsWith(URI_PREFIX)

    fun extractUri(soundKey: String): Uri? {
        if (!isCustomUri(soundKey)) return null
        return try {
            Uri.parse(soundKey.removePrefix(URI_PREFIX))
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Persists read access to a user-selected audio file picked via Android's
     * zero-permission Storage Access Framework (OpenDocument).
     */
    fun persistUriPermission(context: Context, uri: Uri) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (e: Exception) {
            Log.w(TAG, "Persistable URI permission unavailable: ${e.message}")
        }
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }?.substringBeforeLast(".")
                ?: uri.lastPathSegment?.substringAfterLast("/")?.substringBeforeLast(".")
                ?: "Custom Audio"
        } catch (_: Exception) {
            "Custom Audio"
        }
    }

    fun labelFor(context: Context, soundKey: String): String {
        return when {
            isCustomUri(soundKey) -> {
                val uri = extractUri(soundKey)
                if (uri != null) resolveDisplayName(context, uri) else "Custom Audio"
            }
            soundKey.equals("default", true) -> "Default"
            soundKey.equals("chime", true) -> "Soft Chime"
            soundKey.equals("bell", true) -> "Alarm Bell"
            soundKey.equals("ring", true) -> "Classic Ring"
            soundKey.equals("alarm", true) -> "Classic Alarm"
            else -> soundKey.replaceFirstChar { it.uppercase() }
        }
    }

    fun uriForSoundKey(context: Context, soundKey: String): Uri {
        val custom = extractUri(soundKey)
        if (custom != null) {
            return custom
        }
        val type = when (soundKey.lowercase()) {
            "alarm", "bell" -> RingtoneManager.TYPE_ALARM
            "ring" -> RingtoneManager.TYPE_RINGTONE
            else -> RingtoneManager.TYPE_NOTIFICATION
        }
        return RingtoneManager.getDefaultUri(type)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Uri.EMPTY
    }

    fun playAlertSound(context: Context, soundKey: String, isAlarm: Boolean, loop: Boolean = false) {
        stopSound()
        val appCtx = context.applicationContext
        val uri = uriForSoundKey(appCtx, soundKey)
        val usage = if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_EVENT
        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Try MediaPlayer first for custom device files so looping & AudioAttributes work reliably
        if (isCustomUri(soundKey) && uri != Uri.EMPTY) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(appCtx, uri)
                    isLooping = loop
                    setOnCompletionListener { player ->
                        if (!loop) {
                            try { player.release() } catch (_: Exception) {}
                            if (activeMediaPlayer === player) activeMediaPlayer = null
                        }
                    }
                    setOnErrorListener { player, _, _ ->
                        try { player.release() } catch (_: Exception) {}
                        if (activeMediaPlayer === player) activeMediaPlayer = null
                        playFallbackRingtone(appCtx, isAlarm, attrs, loop = loop)
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = mp
                return
            } catch (e: Exception) {
                Log.w(TAG, "Custom audio failed, falling back to system tone: ${e.message}")
            }
        }

        playFallbackRingtone(appCtx, isAlarm, attrs, customBuiltInUri = uri.takeIf { !isCustomUri(soundKey) }, loop = loop)
    }

    private fun playFallbackRingtone(
        context: Context,
        isAlarm: Boolean,
        attrs: AudioAttributes,
        customBuiltInUri: Uri? = null,
        loop: Boolean = false
    ) {
        try {
            val fallbackUri = customBuiltInUri?.takeIf { it != Uri.EMPTY }
                ?: RingtoneManager.getDefaultUri(
                    if (isAlarm) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION
                )
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return

            val rt = RingtoneManager.getRingtone(context, fallbackUri) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                rt.audioAttributes = attrs
                rt.isLooping = loop
            }
            rt.play()
            activeRingtone = rt
        } catch (e: Exception) {
            Log.w(TAG, "Fallback ringtone failed: ${e.message}")
        }
    }

    fun playPreview(context: Context, soundKey: String, isAlarm: Boolean) {
        playAlertSound(context, soundKey, isAlarm = isAlarm, loop = false)
    }

    fun stopSound() {
        try {
            activeMediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            activeMediaPlayer = null
        }
        try {
            activeRingtone?.let {
                if (it.isPlaying) it.stop()
            }
        } catch (_: Exception) {
        } finally {
            activeRingtone = null
        }
    }

    // Small helper for readability with local file paths if ever needed
    fun existsLocal(path: String): Boolean = File(path).exists()
}
