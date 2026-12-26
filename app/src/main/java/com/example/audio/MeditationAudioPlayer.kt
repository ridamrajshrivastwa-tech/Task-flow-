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
    RAIN("rain", "Soft Rain", "Gentle warm shower"),
    OCEAN("ocean", "Ocean Waves", "Calm rolling tide"),
    OM("om", "Om Drone", "432 Hz deep harmony"),
    BOWL("bowl", "Singing Bowl", "Crystal chime pulse"),
    FOREST("forest", "Forest Breeze", "Soft rustling air"),
    CUSTOM("custom", "My Audio", "Chosen from phone")
}

class MeditationAudioPlayer {
    @Volatile
    private var playing = false

    @Volatile
    private var volume = 0.7f

    @Volatile
    private var trackThread: Thread? = null

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    fun setVolume(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        volume = clamped
        try {
            mediaPlayer?.setVolume(clamped, clamped)
        } catch (_: Exception) {
        }
        try {
            audioTrack?.setVolume(clamped)
        } catch (_: Exception) {
        }
    }

    fun startBuiltIn(sound: MeditationSound, initialVolume: Float) {
        stop()
        volume = initialVolume.coerceIn(0f, 1f)
        playing = true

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
            playing = false
            return
        }

        audioTrack = track
        try {
            track.setVolume(volume)
            track.play()
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack play failed: ${e.message}")
            stop()
            return
        }

        trackThread = thread(name = "meditation-synth-${sound.key}", isDaemon = true) {
            val chunk = ShortArray(2048)
            val rng = Random(42L)
            var sampleIndex = 0L
            var lp1 = 0.0
            var lp2 = 0.0
            var brown = 0.0

            while (playing) {
                for (i in chunk.indices) {
                    val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
                    val s = when (sound) {
                        MeditationSound.RAIN -> {
                            val w = rng.nextDouble() * 2.0 - 1.0
                            lp1 = 0.88 * lp1 + 0.12 * w
                            lp2 = 0.94 * lp2 + 0.06 * lp1
                            val gentleDrop = if (rng.nextInt(1800) == 0) (rng.nextDouble() * 0.25) else 0.0
                            (lp1 * 0.42 + lp2 * 0.35 + gentleDrop) * 0.55
                        }
                        MeditationSound.OCEAN -> {
                            val w = rng.nextDouble() * 2.0 - 1.0
                            brown = (brown + 0.025 * w).coerceIn(-1.0, 1.0)
                            brown *= 0.992
                            val waveEnv = 0.28 + 0.72 * (0.5 + 0.5 * sin(2.0 * PI * 0.11 * t))
                            val foam = (w * 0.06) * (waveEnv * waveEnv)
                            (brown * 1.45 * waveEnv + foam) * 0.75
                        }
                        MeditationSound.OM -> {
                            val f0 = 108.0 // 432 Hz / 4
                            val vibrato = 1.0 + 0.002 * sin(2.0 * PI * 0.25 * t)
                            val breathe = 0.65 + 0.35 * sin(2.0 * PI * 0.12 * t)
                            val h1 = sin(2.0 * PI * f0 * vibrato * t) * 0.45
                            val h2 = sin(2.0 * PI * f0 * 2.0 * t) * 0.22
                            val h3 = sin(2.0 * PI * f0 * 3.0 * t) * 0.10
                            val h4 = sin(2.0 * PI * 432.0 * t) * 0.05
                            (h1 + h2 + h3 + h4) * breathe * 0.62
                        }
                        MeditationSound.BOWL -> {
                            val cycle = t % 6.0
                            val env = exp(-cycle * 0.65)
                            val attack = (cycle / 0.06).coerceAtMost(1.0)
                            val tone = sin(2.0 * PI * 256.0 * t) * 0.5 +
                                sin(2.0 * PI * 512.8 * t) * 0.26 +
                                sin(2.0 * PI * 771.2 * t) * 0.12 +
                                sin(2.0 * PI * 1024.0 * t) * 0.05
                            tone * env * attack * 0.72
                        }
                        MeditationSound.FOREST -> {
                            val w = rng.nextDouble() * 2.0 - 1.0
                            lp1 = 0.96 * lp1 + 0.04 * w
                            lp2 = 0.99 * lp2 + 0.01 * lp1
                            val breeze = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.08 * t))
                            val harmonic = sin(2.0 * PI * 220.0 * t) * 0.012 * breeze
                            (lp2 * 1.9 + lp1 * 0.35) * breeze * 0.55 + harmonic
                        }
                        MeditationSound.CUSTOM -> 0.0
                    }
                    val v = (s * 32767.0).toInt().coerceIn(-32000, 32000)
                    chunk[i] = v.toShort()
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

    fun startCustom(
        context: Context,
        soundKey: String,
        initialVolume: Float,
        onError: () -> Unit = {}
    ) {
        stop()
        volume = initialVolume.coerceIn(0f, 1f)
        playing = true
        val appCtx = context.applicationContext

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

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
                setVolume(volume, volume)
                setOnErrorListener { _, _, _ ->
                    playing = false
                    onError()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.w(TAG, "Custom meditation audio failed: ${e.message}")
            playing = false
            onError()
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
