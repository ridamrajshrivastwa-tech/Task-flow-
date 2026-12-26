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
            val engine = MeditationSynthEngine(seed = 42L)
            val volumeSnapshot = HashMap<String, Float>(10)

            while (playing) {
                volumeSnapshot.clear()
                volumeSnapshot.putAll(trackVolumes)
                engine.renderChunk(chunk, volumeSnapshot, masterVolume)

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
        /** Renders a PCM buffer using the exact same [MeditationSynthEngine] used during live playback. */
        internal fun renderSampleChunk(
            sound: MeditationSound,
            sampleCount: Int = 4096,
            master: Float = 0.85f
        ): ShortArray {
            val chunk = ShortArray(sampleCount)
            val engine = MeditationSynthEngine(seed = 42L)
            engine.renderChunk(chunk, mapOf(sound.key to 1.0f), master)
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

/**
 * Shared stateful PCM synthesizer for all 8 built-in meditation tracks.
 * Uses phase accumulation for all frequency-modulated bird calls so pitch sweeps stay
 * clean, harmonic, and alias-free indefinitely.
 */
internal class MeditationSynthEngine(seed: Long = 42L) {
    private val rng = Random(seed)
    private var sampleIndex = 0L

    // Noise filter states
    private var rainLp1 = 0.0
    private var rainLp2 = 0.0
    private var rainDropEnv = 0.0
    private var brownOcean = 0.0
    private var oceanFoamLp = 0.0
    private var forestLp1 = 0.0
    private var forestLp2 = 0.0
    private var wfLp1 = 0.0
    private var wfLp2 = 0.0
    private var windLp1 = 0.0
    private var windLp2 = 0.0
    private var windWhistlePhase = 0.0

    // Primary & distant bird song voices (phase-accumulated!)
    private var birdPhase = 0.0
    private var birdNextPhraseAt = 0.06 // immediate cheerful chirp on start
    private var birdPhraseStart = -10.0
    private var birdPattern = 0 // 0=sparrow triple chirp, 1=robin warble, 2=flute whistle
    private var birdBaseFreq = 2900.0
    private var birdPhraseDur = 0.72

    private var distantBirdPhase = 0.0
    private var distantNextAt = 0.65
    private var distantStart = -10.0
    private var distantBaseFreq = 2350.0
    private var distantDur = 0.28

    // Gentle ambient bed for Birds track so it sounds like a serene morning garden
    private var gardenLp = 0.0

    fun renderChunk(chunk: ShortArray, volumes: Map<String, Float>, master: Float) {
        val vRain = volumes[MeditationSound.RAIN.key] ?: 0f
        val vOcean = volumes[MeditationSound.OCEAN.key] ?: 0f
        val vForest = volumes[MeditationSound.FOREST.key] ?: 0f
        val vBirds = volumes[MeditationSound.BIRDS.key] ?: 0f
        val vWaterfall = volumes[MeditationSound.WATERFALL.key] ?: 0f
        val vWind = volumes[MeditationSound.WIND.key] ?: 0f
        val vInst = volumes[MeditationSound.INSTRUMENTAL.key] ?: 0f
        val vGuided = volumes[MeditationSound.GUIDED.key] ?: 0f

        var activeWeight = vRain + vOcean + vForest + vBirds + vWaterfall + vWind + vInst + vGuided
        if (activeWeight < 1f) activeWeight = 1f
        val gainNorm = (1.0 / kotlin.math.sqrt(activeWeight.toDouble())).coerceAtMost(1.0)
        val dtSample = 1.0 / SAMPLE_RATE.toDouble()

        for (i in chunk.indices) {
            val t = sampleIndex.toDouble() * dtSample
            var mix = 0.0

            if (vRain > 0.005f) {
                val w = rng.nextDouble() * 2.0 - 1.0
                rainLp1 = 0.86 * rainLp1 + 0.14 * w
                rainLp2 = 0.94 * rainLp2 + 0.06 * rainLp1
                if (rng.nextInt(1400) == 0) {
                    rainDropEnv = 0.35 + rng.nextDouble() * 0.25
                }
                rainDropEnv *= 0.985
                val droplet = rainDropEnv * w
                mix += (rainLp1 * 0.48 + rainLp2 * 0.42 + droplet * 0.45) * 0.72 * vRain
            }

            if (vOcean > 0.005f) {
                val w = rng.nextDouble() * 2.0 - 1.0
                brownOcean = (brownOcean + 0.022 * w).coerceIn(-0.95, 0.95) * 0.985
                oceanFoamLp = 0.80 * oceanFoamLp + 0.20 * w
                val swell = 0.5 + 0.5 * sin(2.0 * PI * 0.13 * t)
                val waveEnv = 0.25 + 0.75 * (swell * swell)
                val foam = oceanFoamLp * 0.18 * (waveEnv * waveEnv)
                mix += (brownOcean * 1.35 * waveEnv + foam) * 0.80 * vOcean
            }

            if (vForest > 0.005f) {
                val w = rng.nextDouble() * 2.0 - 1.0
                forestLp1 = 0.92 * forestLp1 + 0.08 * w
                forestLp2 = 0.97 * forestLp2 + 0.03 * forestLp1
                val breeze = 0.32 + 0.68 * (0.5 + 0.5 * sin(2.0 * PI * 0.09 * t))
                val rustle = (forestLp1 - forestLp2) * 0.95 * breeze
                val distantChirp = stepDistantBird(t, dtSample) * 0.28
                mix += (forestLp2 * 0.72 + rustle * 0.68 + distantChirp) * 0.78 * vForest
            }

            if (vBirds > 0.005f) {
                val w = rng.nextDouble() * 2.0 - 1.0
                gardenLp = 0.96 * gardenLp + 0.04 * w
                val primary = stepPrimaryBird(t, dtSample)
                val secondary = if (vForest <= 0.005f) stepDistantBird(t, dtSample) * 0.42 else 0.0
                // Keep subtle morning breeze bed so gaps between chirps still feel natural
                mix += (primary * 0.62 + secondary + gardenLp * 0.09) * vBirds
            }

            if (vWaterfall > 0.005f) {
                val w = rng.nextDouble() * 2.0 - 1.0
                wfLp1 = 0.78 * wfLp1 + 0.22 * w
                wfLp2 = 0.95 * wfLp2 + 0.05 * wfLp1
                mix += (wfLp2 * 0.82 + wfLp1 * 0.38 + w * 0.07) * 0.68 * vWaterfall
            }

            if (vWind > 0.005f) {
                val w = rng.nextDouble() * 2.0 - 1.0
                windLp1 = 0.91 * windLp1 + 0.09 * w
                windLp2 = 0.97 * windLp2 + 0.03 * windLp1
                val gust = 0.32 + 0.68 * (0.5 + 0.5 * sin(2.0 * PI * 0.16 * t))
                val whistleFreq = 260.0 + 170.0 * gust + 35.0 * sin(2.0 * PI * 0.37 * t)
                windWhistlePhase += 2.0 * PI * whistleFreq * dtSample
                if (windWhistlePhase > 2.0 * PI) windWhistlePhase -= 2.0 * PI
                val whistle = sin(windWhistlePhase) * 0.11 * gust * gust
                val air = (windLp1 - windLp2) * 1.15 * gust + windLp2 * 0.95
                mix += (air + whistle) * 0.76 * vWind
            }

            if (vInst > 0.005f) {
                // Warm Cmaj7 breathing pad with soft harmonic shimmer
                val swell = 0.56 + 0.44 * sin(2.0 * PI * 0.10 * t)
                val shimmer = 0.5 + 0.5 * sin(2.0 * PI * 0.21 * t)
                val pad = sin(2.0 * PI * 130.81 * t) * 0.26 +
                    sin(2.0 * PI * 164.81 * t) * 0.20 +
                    sin(2.0 * PI * 196.00 * t) * 0.18 +
                    sin(2.0 * PI * 246.94 * t) * 0.12 +
                    sin(2.0 * PI * 329.63 * t) * (0.06 + 0.04 * shimmer)
                mix += pad * swell * 0.76 * vInst
            }

            if (vGuided > 0.005f) {
                // 432 Hz Tibetan singing bowl with gentle warmth + harmonic drone
                val cycle = t % 6.5
                val bellEnv = exp(-cycle * 0.58) * (cycle / 0.06).coerceAtMost(1.0)
                val drone = sin(2.0 * PI * 108.0 * t) * 0.30 +
                    sin(2.0 * PI * 216.0 * t) * 0.15
                val bowl = (sin(2.0 * PI * 432.0 * t) * 0.30 +
                    sin(2.0 * PI * 436.0 * t) * 0.09 +
                    sin(2.0 * PI * 864.0 * t) * 0.08) * bellEnv
                mix += (drone * 0.56 + bowl) * 0.74 * vGuided
            }

            val scaled = (mix * gainNorm * master * 32767.0).toInt().coerceIn(-32000, 32000)
            chunk[i] = scaled.toShort()
            sampleIndex++
        }
    }

    private fun stepPrimaryBird(t: Double, dtSample: Double): Double {
        if (t >= birdNextPhraseAt) {
            birdPhraseStart = t
            birdPattern = rng.nextInt(3)
            birdBaseFreq = when (birdPattern) {
                0 -> 2750.0 + rng.nextDouble() * 550.0 // Sparrow triple-chirp
                1 -> 2250.0 + rng.nextDouble() * 450.0 // Robin melodic warble
                else -> 2500.0 + rng.nextDouble() * 450.0 // Morning flute tweet
            }
            birdPhraseDur = when (birdPattern) {
                0 -> 0.72
                1 -> 0.58
                else -> 0.42
            }
            birdNextPhraseAt = t + birdPhraseDur + 0.50 + rng.nextDouble() * 0.75
        }

        val dt = t - birdPhraseStart
        if (dt < 0.0 || dt > birdPhraseDur) return 0.0

        val instFreq: Double
        val env: Double
        when (birdPattern) {
            0 -> {
                // Sparrow: 3 crisp downward-sweeping chirps with tiny breath pauses
                val slotDur = 0.24
                val slot = (dt / slotDur).toInt().coerceIn(0, 2)
                val local = dt - slot * slotDur
                val noteLen = 0.14
                if (local > noteLen) return 0.0
                val p = local / noteLen
                val pitchLift = when (slot) {
                    1 -> 260.0
                    2 -> 120.0
                    else -> 0.0
                }
                instFreq = (birdBaseFreq + pitchLift + 950.0 * (1.0 - p)) + sin(2.0 * PI * 32.0 * local) * 90.0
                env = sin(PI * p) * (1.0 - 0.12 * p)
            }
            1 -> {
                // Robin: flowing melodic warble rising then settling
                val p = dt / birdPhraseDur
                val contour = sin(PI * p) * 650.0 + sin(2.0 * PI * 3.5 * p) * 340.0
                val vibrato = sin(2.0 * PI * 15.0 * dt) * 140.0
                instFreq = birdBaseFreq + contour + vibrato
                val attack = (dt / 0.04).coerceAtMost(1.0)
                val release = ((birdPhraseDur - dt) / 0.08).coerceAtMost(1.0)
                env = attack * release
            }
            else -> {
                // Morning flute tweet: smooth upward arc with gentle peak shimmer
                val p = dt / birdPhraseDur
                instFreq = birdBaseFreq + 720.0 * sin(PI * p) + sin(2.0 * PI * 11.0 * dt) * 65.0
                env = sin(PI * p)
            }
        }

        val safeFreq = instFreq.coerceIn(1200.0, 6200.0)
        birdPhase += 2.0 * PI * safeFreq * dtSample
        if (birdPhase > 2.0 * PI) birdPhase -= 2.0 * PI
        return (sin(birdPhase) * 0.84 + sin(birdPhase * 2.0) * 0.16) * env
    }

    private fun stepDistantBird(t: Double, dtSample: Double): Double {
        if (t >= distantNextAt) {
            distantStart = t
            distantBaseFreq = 2050.0 + rng.nextDouble() * 850.0
            distantDur = 0.22 + rng.nextDouble() * 0.14
            distantNextAt = t + distantDur + 1.15 + rng.nextDouble() * 1.45
        }
        val dt = t - distantStart
        if (dt < 0.0 || dt > distantDur) return 0.0
        val p = dt / distantDur
        val instFreq = (distantBaseFreq + 520.0 * (1.0 - p) + sin(2.0 * PI * 18.0 * dt) * 110.0)
            .coerceIn(1200.0, 5600.0)
        distantBirdPhase += 2.0 * PI * instFreq * dtSample
        if (distantBirdPhase > 2.0 * PI) distantBirdPhase -= 2.0 * PI
        return sin(distantBirdPhase) * sin(PI * p)
    }
}
