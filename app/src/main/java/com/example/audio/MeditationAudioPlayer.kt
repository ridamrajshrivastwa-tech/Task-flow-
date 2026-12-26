package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.notifications.CustomRingtoneHelper
import java.io.File
import java.util.Random
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "MeditationAudioPlayer"
private const val SAMPLE_RATE = 22050

enum class MeditationSound(
    val key: String,
    val title: String,
    val subtitle: String
) {
    RAIN("rain", "Rain Sounds", "Gentle rainfall on leaves"),
    OCEAN("ocean", "Ocean Waves", "Calm rolling tide"),
    FOREST("forest", "Forest Ambience", "Deep peaceful woodland"),
    BIRDS("birds", "Birds Singing", "Morning garden chirps"),
    WATERFALL("waterfall", "Waterfall", "Steady soothing cascade"),
    WIND("wind", "Wind Sounds", "Soft mountain breeze"),
    INSTRUMENTAL("instrumental", "Calm Instrumental", "Warm harmonic pad"),
    GUIDED("guided", "Guided Tone", "432 Hz focus resonance"),
    CUSTOM("custom", "My Audio File", "Chosen from phone")
}

/**
 * Multi-track offline audio engine that mixes up to 8 calming synthesized sounds
 * simultaneously plus an optional custom looping audio file from device storage.
 * All audio is generated locally in real time (100% royalty-free, zero broken URLs).
 */
class MeditationAudioPlayer {
    @Volatile
    private var playing = false

    @Volatile
    private var masterVolume = 0.85f

    private val trackVolumes = ConcurrentHashMap<String, Float>()

    @Volatile
    private var trackThread: Thread? = null

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    private var currentCustomKey: String? = null

    fun setVolume(value: Float) {
        masterVolume = value.coerceIn(0f, 1f)
        updateMediaPlayerVolume()
    }

    fun setTrackVolume(key: String, value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        trackVolumes[key] = clamped
        if (key == MeditationSound.CUSTOM.key) {
            updateMediaPlayerVolume()
        }
    }

    fun getTrackVolume(key: String): Float = trackVolumes[key] ?: 0f

    private fun updateMediaPlayerVolume() {
        val customVol = (trackVolumes[MeditationSound.CUSTOM.key] ?: 0f) * masterVolume
        try {
            mediaPlayer?.setVolume(customVol, customVol)
        } catch (_: Exception) {
        }
    }

    fun startBuiltIn(sound: MeditationSound, initialVolume: Float) {
        val map = mutableMapOf<String, Float>()
        map[sound.key] = 1.0f
        startMixer(
            context = null,
            volumes = map,
            customSoundKey = null,
            master = initialVolume
        )
    }

    fun startCustom(
        context: Context,
        soundKey: String,
        initialVolume: Float,
        onError: () -> Unit = {}
    ) {
        startMixer(
            context = context,
            volumes = mapOf(MeditationSound.CUSTOM.key to 1.0f),
            customSoundKey = soundKey,
            master = initialVolume,
            onCustomError = onError
        )
    }

    fun startMixer(
        context: Context?,
        volumes: Map<String, Float>,
        customSoundKey: String?,
        master: Float = masterVolume,
        onCustomError: () -> Unit = {}
    ) {
        stop()
        masterVolume = master.coerceIn(0f, 1f)
        trackVolumes.clear()
        volumes.forEach { (k, v) -> trackVolumes[k] = v.coerceIn(0f, 1f) }
        currentCustomKey = customSoundKey
        playing = true

        // 1. Start PCM multi-track synthesizer thread
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(SAMPLE_RATE / 4)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack init failed: ${e.message}")
            null
        }

        if (track != null) {
            audioTrack = track
            try {
                track.play()
                startSynthLoop(track)
            } catch (e: Exception) {
                Log.w(TAG, "AudioTrack play failed: ${e.message}")
                try { track.release() } catch (_: Exception) {}
                audioTrack = null
            }
        }

        // 2. Optionally start looping custom audio file from device storage
        val customVol = trackVolumes[MeditationSound.CUSTOM.key] ?: 0f
        if (context != null && !customSoundKey.isNullOrBlank() && customVol > 0.01f) {
            startCustomPlayer(context.applicationContext, customSoundKey, attrs, onCustomError)
        }
    }

    private fun startCustomPlayer(
        appCtx: Context,
        soundKey: String,
        attrs: AudioAttributes,
        onError: () -> Unit
    ) {
        try {
            val localFile: File? = CustomRingtoneHelper.extractLocalFile(soundKey)
            val uri: Uri? = CustomRingtoneHelper.extractUri(soundKey)
            val mp = MediaPlayer().apply {
                setAudioAttributes(attrs)
                if (localFile != null) {
                    setDataSource(localFile.absolutePath)
                } else if (uri != null && uri != Uri.EMPTY) {
                    setDataSource(appCtx, uri)
                } else {
                    release()
                    throw IllegalStateException("No audio source")
                }
                isLooping = true
                val eff = (trackVolumes[MeditationSound.CUSTOM.key] ?: 0f) * masterVolume
                setVolume(eff, eff)
                setOnErrorListener { _, _, _ ->
                    onError()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.w(TAG, "Custom meditation audio failed: ${e.message}")
            onError()
        }
    }

    private fun startSynthLoop(track: AudioTrack) {
        trackThread = thread(name = "rr-meditation-mixer", isDaemon = true) {
            val chunk = ShortArray(2048)
            val rng = Random(42L)
            var sampleIndex = 0L
            var rainLp1 = 0.0
            var rainLp2 = 0.0
            var brownOcean = 0.0
            var wfLp = 0.0
            var windLp1 = 0.0
            var windLp2 = 0.0
            var birdStart = -10.0
            var birdFreq = 2600.0
            var birdChirpLen = 0.14

            while (playing) {
                val vRain = trackVolumes[MeditationSound.RAIN.key] ?: 0f
                val vOcean = trackVolumes[MeditationSound.OCEAN.key] ?: 0f
                val vForest = trackVolumes[MeditationSound.FOREST.key] ?: 0f
                val vBirds = trackVolumes[MeditationSound.BIRDS.key] ?: 0f
                val vWaterfall = trackVolumes[MeditationSound.WATERFALL.key] ?: 0f
                val vWind = trackVolumes[MeditationSound.WIND.key] ?: 0f
                val vInst = trackVolumes[MeditationSound.INSTRUMENTAL.key] ?: 0f
                val vGuided = trackVolumes[MeditationSound.GUIDED.key] ?: 0f
                val master = masterVolume

                var activeWeight = vRain + vOcean + vForest + vBirds + vWaterfall + vWind + vInst + vGuided
                if (activeWeight < 1f) activeWeight = 1f
                val gainNorm = (1.0 / kotlin.math.sqrt(activeWeight.toDouble())).coerceAtMost(1.0)

                for (i in chunk.indices) {
                    val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
                    var mix = 0.0

                    if (vRain > 0.005f) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        rainLp1 = 0.87 * rainLp1 + 0.13 * w
                        rainLp2 = 0.94 * rainLp2 + 0.06 * rainLp1
                        val drop = if (rng.nextInt(1700) == 0) rng.nextDouble() * 0.25 else 0.0
                        mix += (rainLp1 * 0.42 + rainLp2 * 0.35 + drop) * 0.62 * vRain
                    }

                    if (vOcean > 0.005f) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        brownOcean = (brownOcean + 0.024 * w).coerceIn(-1.0, 1.0) * 0.992
                        val waveEnv = 0.26 + 0.74 * (0.5 + 0.5 * sin(2.0 * PI * 0.105 * t))
                        val foam = (w * 0.06) * (waveEnv * waveEnv)
                        mix += (brownOcean * 1.45 * waveEnv + foam) * 0.78 * vOcean
                    }

                    if (vForest > 0.005f) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        windLp1 = 0.95 * windLp1 + 0.05 * w
                        val rustle = 0.3 + 0.7 * (0.5 + 0.5 * sin(2.0 * PI * 0.07 * t))
                        val canopy = sin(2.0 * PI * 196.0 * t) * 0.015 * rustle
                        mix += (windLp1 * 0.68 * rustle + canopy) * 0.65 * vForest
                    }

                    if (vBirds > 0.005f) {
                        if (t - birdStart > birdChirpLen + 0.35 && rng.nextInt(9500) == 0) {
                            birdStart = t
                            birdFreq = 2100.0 + rng.nextDouble() * 1400.0
                            birdChirpLen = 0.10 + rng.nextDouble() * 0.12
                        }
                        val dt = t - birdStart
                        if (dt in 0.0..birdChirpLen) {
                            val env = sin(PI * (dt / birdChirpLen))
                            val chirpF = birdFreq + sin(2.0 * PI * 28.0 * dt) * 320.0 + dt * 1800.0
                            mix += sin(2.0 * PI * chirpF * t) * env * 0.20 * vBirds
                        }
                    }

                    if (vWaterfall > 0.005f) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        wfLp = 0.76 * wfLp + 0.24 * w
                        mix += (wfLp * 0.55 + w * 0.08) * 0.58 * vWaterfall
                    }

                    if (vWind > 0.005f) {
                        val w = rng.nextDouble() * 2.0 - 1.0
                        windLp2 = 0.98 * windLp2 + 0.02 * w
                        val gust = 0.25 + 0.75 * (0.5 + 0.5 * sin(2.0 * PI * 0.13 * t))
                        mix += (windLp2 * 1.95 * gust) * 0.72 * vWind
                    }

                    if (vInst > 0.005f) {
                        // Gentle Cmaj7 ambient harmonic pad
                        val swell = 0.55 + 0.45 * sin(2.0 * PI * 0.08 * t)
                        val pad = sin(2.0 * PI * 130.81 * t) * 0.24 +
                            sin(2.0 * PI * 164.81 * t) * 0.18 +
                            sin(2.0 * PI * 196.00 * t) * 0.16 +
                            sin(2.0 * PI * 246.94 * t) * 0.11 +
                            sin(2.0 * PI * 329.63 * t) * 0.07
                        mix += pad * swell * 0.72 * vInst
                    }

                    if (vGuided > 0.005f) {
                        val cycle = t % 7.0
                        val bellEnv = exp(-cycle * 0.6) * (cycle / 0.08).coerceAtMost(1.0)
                        val drone = sin(2.0 * PI * 108.0 * t) * 0.30 +
                            sin(2.0 * PI * 216.0 * t) * 0.14
                        val bell = sin(2.0 * PI * 432.0 * t) * 0.24 * bellEnv
                        mix += (drone * 0.55 + bell) * 0.68 * vGuided
                    }

                    val scaled = (mix * gainNorm * master * 32767.0).toInt().coerceIn(-32000, 32000)
                    chunk[i] = scaled.toShort()
                    sampleIndex++
                }
                if (!playing) break
                try {
                    val written = track.write(chunk, 0, chunk.size)
                    if (written < 0) break
                } catch (_: Exception) {
                    break
                }
            }
        }
    }

    fun ensureCustomStarted(context: Context, soundKey: String, onError: () -> Unit = {}) {
        if (!playing || mediaPlayer != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        startCustomPlayer(context.applicationContext, soundKey, attrs, onError)
    }

    companion object {
        /** Renders a short PCM buffer for a given meditation track to verify waveform synthesis. */
        internal fun renderSampleChunk(sound: MeditationSound, sampleCount: Int = 4096): ShortArray {
            val chunk = ShortArray(sampleCount)
            val rng = Random(42L)
            var rainLp1 = 0.0
            var rainLp2 = 0.0
            var brownOcean = 0.0
            var wfLp = 0.0
            var windLp1 = 0.0
            var windLp2 = 0.0
            var birdStart = 0.01
            var birdFreq = 2600.0
            val birdChirpLen = 0.14
            for (i in chunk.indices) {
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val w = rng.nextDouble() * 2.0 - 1.0
                val mix = when (sound) {
                    MeditationSound.RAIN -> {
                        rainLp1 = 0.87 * rainLp1 + 0.13 * w
                        rainLp2 = 0.94 * rainLp2 + 0.06 * rainLp1
                        (rainLp1 * 0.42 + rainLp2 * 0.35) * 0.62
                    }
                    MeditationSound.OCEAN -> {
                        brownOcean = (brownOcean + 0.024 * w).coerceIn(-1.0, 1.0) * 0.992
                        val waveEnv = 0.26 + 0.74 * (0.5 + 0.5 * sin(2.0 * PI * 0.105 * t))
                        (brownOcean * 1.45 * waveEnv + w * 0.06 * waveEnv * waveEnv) * 0.78
                    }
                    MeditationSound.FOREST -> {
                        windLp1 = 0.95 * windLp1 + 0.05 * w
                        val rustle = 0.3 + 0.7 * (0.5 + 0.5 * sin(2.0 * PI * 0.07 * t))
                        (windLp1 * 0.68 * rustle + sin(2.0 * PI * 196.0 * t) * 0.015 * rustle) * 0.65
                    }
                    MeditationSound.BIRDS -> {
                        val dt = t - birdStart
                        if (dt in 0.0..birdChirpLen) {
                            val env = sin(PI * (dt / birdChirpLen))
                            sin(2.0 * PI * (birdFreq + sin(2.0 * PI * 28.0 * dt) * 320.0 + dt * 1800.0) * t) * env * 0.20
                        } else 0.0
                    }
                    MeditationSound.WATERFALL -> {
                        wfLp = 0.76 * wfLp + 0.24 * w
                        (wfLp * 0.55 + w * 0.08) * 0.58
                    }
                    MeditationSound.WIND -> {
                        windLp2 = 0.98 * windLp2 + 0.02 * w
                        val gust = 0.25 + 0.75 * (0.5 + 0.5 * sin(2.0 * PI * 0.13 * t))
                        windLp2 * 1.95 * gust * 0.72
                    }
                    MeditationSound.INSTRUMENTAL -> {
                        val swell = 0.55 + 0.45 * sin(2.0 * PI * 0.08 * t)
                        (sin(2.0 * PI * 130.81 * t) * 0.24 +
                            sin(2.0 * PI * 164.81 * t) * 0.18 +
                            sin(2.0 * PI * 196.00 * t) * 0.16) * swell * 0.72
                    }
                    MeditationSound.GUIDED -> {
                        val cycle = t % 7.0
                        val bellEnv = exp(-cycle * 0.6) * (cycle / 0.08).coerceAtMost(1.0)
                        ((sin(2.0 * PI * 108.0 * t) * 0.30 + sin(2.0 * PI * 216.0 * t) * 0.14) * 0.55 +
                            sin(2.0 * PI * 432.0 * t) * 0.24 * bellEnv) * 0.68
                    }
                    MeditationSound.CUSTOM -> 0.0
                }
                chunk[i] = (mix * 0.85 * 32767.0).toInt().coerceIn(-32000, 32000).toShort()
            }
            return chunk
        }
    }

    fun stop() {
        playing = false
        val t = trackThread
        trackThread = null
        try {
            t?.join(180)
        } catch (_: Exception) {
        }
        try {
            audioTrack?.let {
                it.pause()
                it.flush()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            audioTrack = null
        }
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }
}
