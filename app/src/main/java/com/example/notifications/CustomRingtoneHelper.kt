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
import android.webkit.MimeTypeMap
import java.io.File

private const val TAG = "CustomRingtoneHelper"

object CustomRingtoneHelper {
    const val URI_PREFIX = "uri:"
    const val FILE_PREFIX = "file:"

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    @Volatile
    private var activeRingtone: Ringtone? = null

    @Volatile
    private var rampActive = false

    fun encodeCustomUri(uri: Uri): String = "$URI_PREFIX$uri"

    fun encodeCustomFile(file: File): String = "$FILE_PREFIX${file.absolutePath}"

    fun isCustomUri(soundKey: String): Boolean =
        soundKey.startsWith(URI_PREFIX) || soundKey.startsWith(FILE_PREFIX)

    fun isCustomFile(soundKey: String): Boolean = soundKey.startsWith(FILE_PREFIX)

    fun extractUri(soundKey: String): Uri? {
        return try {
            when {
                soundKey.startsWith(FILE_PREFIX) -> Uri.fromFile(File(soundKey.removePrefix(FILE_PREFIX)))
                soundKey.startsWith(URI_PREFIX) -> Uri.parse(soundKey.removePrefix(URI_PREFIX))
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun extractLocalFile(soundKey: String): File? {
        if (!isCustomFile(soundKey)) return null
        val path = soundKey.removePrefix(FILE_PREFIX)
        return File(path).takeIf { it.exists() && it.length() > 0L }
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

    /**
     * Copies any picked audio file into app-private storage so alarms and meditation
     * continue playing reliably even after device reboots or URI permission resets.
     * Falls back to encoding the persisted content URI if copying fails.
     */
    fun importAndPersistCustomAudio(
        context: Context,
        uri: Uri,
        subDir: String = "alarm_audio"
    ): String {
        persistUriPermission(context, uri)
        return try {
            val dir = File(context.filesDir, subDir).apply { mkdirs() }
            val rawName = resolveDisplayName(context, uri)
                .replace(Regex("[^A-Za-z0-9._ -]"), "")
                .trim()
                .ifBlank { "Custom_Audio" }
                .take(40)
                .replace(' ', '_')
            val mime = context.contentResolver.getType(uri)
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?.takeIf { it.isNotBlank() }
                ?: "audio"
            val dest = File(dir, "${System.currentTimeMillis()}_${rawName}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            if (dest.exists() && dest.length() > 0L) {
                encodeCustomFile(dest)
            } else {
                dest.delete()
                encodeCustomUri(uri)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not copy custom audio locally, using URI: ${e.message}")
            encodeCustomUri(uri)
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
            isCustomFile(soundKey) -> {
                val name = File(soundKey.removePrefix(FILE_PREFIX)).nameWithoutExtension
                val cleaned = name.replaceFirst(Regex("^\\d+_"), "").replace('_', ' ')
                cleaned.ifBlank { "Custom Audio" }
            }
            soundKey.startsWith(URI_PREFIX) -> {
                val uri = extractUri(soundKey)
                if (uri != null) resolveDisplayName(context, uri) else "Custom Audio"
            }
            soundKey.equals("default", true) -> "Default"
            soundKey.equals("gentle_dawn", true) -> "Gentle Dawn"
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

    fun playAlertSound(
        context: Context,
        soundKey: String,
        isAlarm: Boolean,
        loop: Boolean = false,
        rampVolume: Boolean = false
    ) {
        stopSound()
        val appCtx = context.applicationContext
        val usage = if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_EVENT
        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(if (isCustomUri(soundKey)) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Try MediaPlayer first for custom local files or picked device URIs
        if (isCustomUri(soundKey)) {
            val localFile = extractLocalFile(soundKey)
            val uri = extractUri(soundKey)
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    if (localFile != null) {
                        setDataSource(localFile.absolutePath)
                    } else if (uri != null && uri != Uri.EMPTY) {
                        setDataSource(appCtx, uri)
                    } else {
                        release()
                        throw IllegalStateException("Empty custom audio source")
                    }
                    isLooping = loop
                    val startVol = if (rampVolume) 0.12f else 1.0f
                    setVolume(startVol, startVol)
                    setOnCompletionListener { player ->
                        if (!loop) {
                            try { player.release() } catch (_: Exception) {}
                            if (activeMediaPlayer === player) activeMediaPlayer = null
                        }
                    }
                    setOnErrorListener { player, _, _ ->
                        try { player.release() } catch (_: Exception) {}
                        if (activeMediaPlayer === player) activeMediaPlayer = null
                        playFallbackRingtone(appCtx, isAlarm, attrs, loop = loop, rampVolume = rampVolume)
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = mp
                if (rampVolume) startVolumeRamp(mp)
                return
            } catch (e: Exception) {
                Log.w(TAG, "Custom audio failed, falling back to system tone: ${e.message}")
            }
        }

        val builtInUri = uriForSoundKey(appCtx, soundKey).takeIf { !isCustomUri(soundKey) }
        playFallbackRingtone(appCtx, isAlarm, attrs, customBuiltInUri = builtInUri, loop = loop, rampVolume = rampVolume)
    }

    private fun startVolumeRamp(player: MediaPlayer) {
        rampActive = true
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        var step = 0
        val totalSteps = 25 // ~25 seconds from 12% to 100%
        val runnable = object : Runnable {
            override fun run() {
                if (!rampActive || activeMediaPlayer !== player) return
                step++
                val v = (0.12f + 0.88f * (step.toFloat() / totalSteps)).coerceIn(0.12f, 1.0f)
                try {
                    player.setVolume(v, v)
                } catch (_: Exception) {
                    return
                }
                if (step < totalSteps) {
                    handler.postDelayed(this, 1000L)
                }
            }
        }
        handler.postDelayed(runnable, 1000L)
    }

    private fun playFallbackRingtone(
        context: Context,
        isAlarm: Boolean,
        attrs: AudioAttributes,
        customBuiltInUri: Uri? = null,
        loop: Boolean = false,
        rampVolume: Boolean = false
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
                if (rampVolume) rt.volume = 0.16f
            }
            rt.play()
            activeRingtone = rt
            if (rampVolume && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                rampActive = true
                val handler = android.os.Handler(android.os.Looper.getMainLooper())
                var step = 0
                val totalSteps = 22
                val runnable = object : Runnable {
                    override fun run() {
                        if (!rampActive || activeRingtone !== rt) return
                        step++
                        try {
                            rt.volume = (0.16f + 0.84f * (step.toFloat() / totalSteps)).coerceIn(0.16f, 1.0f)
                        } catch (_: Exception) {
                            return
                        }
                        if (step < totalSteps) handler.postDelayed(this, 1000L)
                    }
                }
                handler.postDelayed(runnable, 1000L)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback ringtone failed: ${e.message}")
        }
    }

    fun playPreview(context: Context, soundKey: String, isAlarm: Boolean) {
        playAlertSound(context, soundKey, isAlarm = isAlarm, loop = false, rampVolume = false)
    }

    fun stopSound() {
        rampActive = false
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

    fun existsLocal(path: String): Boolean = File(path).exists()
}
