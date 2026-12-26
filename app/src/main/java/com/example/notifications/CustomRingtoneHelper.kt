package com.example.notifications

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import java.io.File
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "CustomRingtoneHelper"
internal const val ALERT_SAMPLE_RATE = 22050

object CustomRingtoneHelper {
    const val URI_PREFIX = "uri:"
    const val FILE_PREFIX = "file:"

    @Volatile
    private var activeMediaPlayer: MediaPlayer? = null

    @Volatile
    private var activeRingtone: Ringtone? = null

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    @Volatile
    private var synthThread: Thread? = null

    @Volatile
    private var synthActive = false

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

    /**
     * Generates a clean, distinct PCM melody for built-in RR REMINDER tones so every
     * alarm, reminder, and timer sounds crisp even if the device has no system ringtone.
     */
    internal fun synthesizeAlertPcm(
        soundKey: String,
        durationSeconds: Double = 2.0,
        sampleRate: Int = ALERT_SAMPLE_RATE
    ): ShortArray {
        val count = (durationSeconds * sampleRate).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val key = soundKey.lowercase()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            val sample = when (key) {
                "gentle_dawn" -> {
                    // Warm ascending sunrise arpeggio (C5 -> E5 -> G5 -> B5)
                    val notes = doubleArrayOf(523.25, 659.25, 783.99, 987.77)
                    val slot = (t / 0.5).toInt().coerceIn(0, notes.lastIndex)
                    val localT = t % 0.5
                    val env = (localT / 0.04).coerceAtMost(1.0) * exp(-localT * 3.8)
                    val freq = notes[slot]
                    (sin(2.0 * PI * freq * t) * 0.65 + sin(2.0 * PI * freq * 2.0 * t) * 0.18) * env
                }
                "chime" -> {
                    // Soft crystal chime pair
                    val localT = t % 1.0
                    val freq = if (t < 1.0) 880.0 else 1174.66
                    val env = (localT / 0.02).coerceAtMost(1.0) * exp(-localT * 4.5)
                    (sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * freq * 2.0 * t) * 0.15) * env
                }
                "bell", "alarm" -> {
                    // Clear rhythmic alarm bell bursts
                    val cycle = t % 0.5
                    val active = cycle < 0.28
                    if (!active) 0.0 else {
                        val mod = 0.7 + 0.3 * sin(2.0 * PI * 18.0 * t)
                        val env = (cycle / 0.015).coerceAtMost(1.0) * ((0.28 - cycle) / 0.04).coerceAtMost(1.0)
                        (sin(2.0 * PI * 987.77 * t) * 0.55 + sin(2.0 * PI * 1318.51 * t) * 0.30) * mod * env
                    }
                }
                "ring" -> {
                    // Classic dual-tone telephone ring pattern
                    val cycle = t % 1.0
                    val active = cycle < 0.35 || (cycle in 0.45..0.80)
                    if (!active) 0.0 else {
                        (sin(2.0 * PI * 440.0 * t) * 0.45 + sin(2.0 * PI * 480.0 * t) * 0.45) * 0.85
                    }
                }
                else -> {
                    // Crisp default two-note notification ping (E5 -> A5)
                    val localT = t % 1.0
                    val freq = if (localT < 0.22) 659.25 else 880.0
                    val noteT = if (localT < 0.22) localT else localT - 0.22
                    val env = (noteT / 0.015).coerceAtMost(1.0) * exp(-noteT * 5.2)
                    (sin(2.0 * PI * freq * t) * 0.75 + sin(2.0 * PI * freq * 1.5 * t) * 0.12) * env
                }
            }
            out[i] = (sample * 24000.0).toInt().coerceIn(-32000, 32000).toShort()
        }
        return out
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
                        playSynthesizedTone(soundKey = "bell", attrs = attrs, loop = loop, rampVolume = rampVolume)
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = mp
                if (rampVolume) startVolumeRamp(mp)
                return
            } catch (e: Exception) {
                Log.w(TAG, "Custom audio failed, falling back to built-in synthesized tone: ${e.message}")
            }
        }

        // For built-in keys, play synthesized melody directly so audio works reliably on every device
        if (playSynthesizedTone(soundKey = soundKey, attrs = attrs, loop = loop, rampVolume = rampVolume)) {
            return
        }

        val builtInUri = uriForSoundKey(appCtx, soundKey).takeIf { !isCustomUri(soundKey) }
        playFallbackRingtone(appCtx, isAlarm, attrs, customBuiltInUri = builtInUri, loop = loop, rampVolume = rampVolume)
    }

    private fun playSynthesizedTone(
        soundKey: String,
        attrs: AudioAttributes,
        loop: Boolean,
        rampVolume: Boolean
    ): Boolean {
        val pcm = synthesizeAlertPcm(soundKey, durationSeconds = if (loop) 2.0 else 1.8)
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(ALERT_SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val byteSize = pcm.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            ALERT_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(minBuf, byteSize))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack init failed for synthesized tone: ${e.message}")
            return false
        }

        return try {
            activeAudioTrack = track
            synthActive = true
            rampActive = rampVolume
            val initGain = if (rampVolume) 0.16f else 1.0f
            track.setVolume(initGain)
            track.play()

            synthThread = thread(name = "rr-alert-synth", isDaemon = true) {
                var cycle = 0
                try {
                    do {
                        if (rampVolume && synthActive) {
                            val vol = (0.16f + 0.84f * (cycle.toFloat() / 10f)).coerceIn(0.16f, 1.0f)
                            try { track.setVolume(vol) } catch (_: Exception) {}
                        }
                        var offset = 0
                        while (offset < pcm.size && synthActive) {
                            val chunk = minOf(2048, pcm.size - offset)
                            val written = track.write(pcm, offset, chunk)
                            if (written < 0) return@thread
                            offset += chunk
                        }
                        cycle++
                    } while (loop && synthActive)
                } finally {
                    if (!loop) {
                        try {
                            track.stop()
                            track.release()
                        } catch (_: Exception) {}
                        if (activeAudioTrack === track) activeAudioTrack = null
                        synthActive = false
                    }
                }
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "Synthesized tone play failed: ${e.message}")
            try { track.release() } catch (_: Exception) {}
            if (activeAudioTrack === track) activeAudioTrack = null
            synthActive = false
            false
        }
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
        synthActive = false
        val t = synthThread
        synthThread = null
        try {
            t?.join(120)
        } catch (_: Exception) {
        }
        try {
            activeAudioTrack?.let {
                it.pause()
                it.flush()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            activeAudioTrack = null
        }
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
