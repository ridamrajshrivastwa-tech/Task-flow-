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
     * Generates a clean, distinct PCM waveform for built-in RR REMINDER sounds.
     * When [isAlarm] is true, even legacy "default" keys play a full multi-second
     * alarm ringtone melody instead of a short notification ping.
     */
    internal fun synthesizeAlertPcm(
        soundKey: String,
        durationSeconds: Double = if (soundKey.lowercase() in setOf("alarm", "bell", "ring", "gentle_dawn")) 3.6 else 1.8,
        sampleRate: Int = ALERT_SAMPLE_RATE,
        isAlarm: Boolean = false
    ): ShortArray {
        val count = (durationSeconds * sampleRate).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val rawKey = soundKey.lowercase()
        val key = if (isAlarm && (rawKey == "default" || rawKey.isBlank())) "alarm" else rawKey
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate.toDouble()
            val sample = when (key) {
                "gentle_dawn" -> {
                    // Lush 8-note sunrise melody ringtone with warm bass foundation
                    val melody = doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 783.99, 659.25, 587.33, 783.99)
                    val noteDur = 0.45
                    val slot = (t / noteDur).toInt().coerceIn(0, melody.lastIndex)
                    val localT = t % noteDur
                    val env = (localT / 0.025).coerceAtMost(1.0) * exp(-localT * 3.0)
                    val freq = melody[slot]
                    val bassFreq = if (slot < 4) 261.63 else 196.00
                    val bassEnv = (localT / 0.04).coerceAtMost(1.0) * exp(-localT * 1.8)
                    val lead = sin(2.0 * PI * freq * t) * 0.56 +
                        sin(2.0 * PI * freq * 2.0 * t) * 0.22 +
                        sin(2.0 * PI * freq * 3.0 * t) * 0.06
                    val bass = sin(2.0 * PI * bassFreq * t) * 0.24 * bassEnv
                    (lead * env + bass).coerceIn(-1.0, 1.0)
                }
                "chime" -> {
                    // Musical 4-note cascading morning chime chord (E5 - G#5 - B5 - E6)
                    val notes = doubleArrayOf(659.25, 830.61, 987.77, 1318.51)
                    var sum = 0.0
                    for (n in notes.indices) {
                        val start = n * 0.22
                        val dt = t - start
                        if (dt >= 0.0) {
                            val env = (dt / 0.015).coerceAtMost(1.0) * exp(-dt * 2.2)
                            sum += (sin(2.0 * PI * notes[n] * dt) * 0.34 +
                                sin(2.0 * PI * notes[n] * 2.0 * dt) * 0.08) * env
                        }
                    }
                    sum.coerceIn(-1.0, 1.0)
                }
                "bell" -> {
                    // Realistic twin-bell mechanical alarm clock ringing in rapid hammer bursts
                    val ringCycle = t % 1.8
                    val ringing = ringCycle < 1.15
                    if (!ringing) 0.0 else {
                        val hammer = 0.45 + 0.55 * kotlin.math.abs(sin(2.0 * PI * 19.0 * t))
                        val fadeIn = (ringCycle / 0.03).coerceAtMost(1.0)
                        val fadeOut = ((1.15 - ringCycle) / 0.08).coerceAtMost(1.0)
                        val metallic = sin(2.0 * PI * 1180.0 * t) * 0.38 +
                            sin(2.0 * PI * 1685.0 * t) * 0.30 +
                            sin(2.0 * PI * 2440.0 * t) * 0.16 +
                            sin(2.0 * PI * 3180.0 * t) * 0.08
                        metallic * hammer * fadeIn * fadeOut
                    }
                }
                "ring" -> {
                    // Classic dual-tone telephone ringtone with 20 Hz trilling cadence
                    val cycle = t % 3.0
                    val active = cycle < 0.85 || (cycle in 1.15..2.00)
                    if (!active) 0.0 else {
                        val trill = 0.65 + 0.35 * sin(2.0 * PI * 20.0 * t)
                        val carrier = sin(2.0 * PI * 440.0 * t) * 0.48 +
                            sin(2.0 * PI * 480.0 * t) * 0.44 +
                            sin(2.0 * PI * 920.0 * t) * 0.08
                        carrier * trill * 0.92
                    }
                }
                "alarm" -> {
                    // Classic rhythmic wake-up alarm ringtone (4 crisp melodic pulses + chime lift)
                    val phrase = t % 1.2
                    val pulse = phrase % 0.22
                    val inBurst = phrase < 0.88 && pulse < 0.14
                    if (!inBurst) 0.0 else {
                        val pulseIdx = (phrase / 0.22).toInt()
                        val baseFreq = when (pulseIdx) {
                            0, 1 -> 880.0
                            2 -> 1046.50
                            else -> 1174.66
                        }
                        val env = (pulse / 0.01).coerceAtMost(1.0) * ((0.14 - pulse) / 0.025).coerceAtMost(1.0)
                        val tone = sin(2.0 * PI * baseFreq * t) * 0.56 +
                            sin(2.0 * PI * baseFreq * 2.0 * t) * 0.24 +
                            sin(2.0 * PI * (baseFreq * 0.5) * t) * 0.16
                        tone * env
                    }
                }
                else -> {
                    // Crisp two-note notification ping (E5 -> A5)
                    val localT = t % 1.0
                    val freq = if (localT < 0.20) 659.25 else 880.0
                    val noteT = if (localT < 0.20) localT else localT - 0.20
                    val env = (noteT / 0.015).coerceAtMost(1.0) * exp(-noteT * 5.2)
                    (sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * freq * 1.5 * t) * 0.12) * env
                }
            }
            out[i] = (sample * 27500.0).toInt().coerceIn(-32000, 32000).toShort()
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
                    val startVol = if (rampVolume) 0.15f else 1.0f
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
                        playSynthesizedTone(soundKey = "alarm", isAlarm = true, attrs = attrs, loop = loop, rampVolume = rampVolume)
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = mp
                if (rampVolume) startVolumeRamp(mp)
                return
            } catch (e: Exception) {
                Log.w(TAG, "Custom audio failed, falling back to built-in ringtone: ${e.message}")
            }
        }

        // Play rich synthesized ringtone directly on the Alarm/Notification stream so it sounds unmistakably like a ringtone
        if (playSynthesizedTone(soundKey = soundKey, isAlarm = isAlarm, attrs = attrs, loop = loop, rampVolume = rampVolume)) {
            return
        }

        val builtInUri = uriForSoundKey(appCtx, soundKey).takeIf { !isCustomUri(soundKey) }
        playFallbackRingtone(appCtx, isAlarm, attrs, customBuiltInUri = builtInUri, loop = loop, rampVolume = rampVolume)
    }

    private fun playSynthesizedTone(
        soundKey: String,
        isAlarm: Boolean,
        attrs: AudioAttributes,
        loop: Boolean,
        rampVolume: Boolean
    ): Boolean {
        val duration = when {
            isAlarm || soundKey.lowercase() in setOf("alarm", "bell", "ring", "gentle_dawn") -> 3.6
            else -> 1.6
        }
        val pcm = synthesizeAlertPcm(soundKey, durationSeconds = duration, isAlarm = isAlarm)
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
        ).coerceAtLeast(8192)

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
