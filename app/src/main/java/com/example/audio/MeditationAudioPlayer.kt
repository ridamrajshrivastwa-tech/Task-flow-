package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MeditationSoundItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val resId: Int,
    val isEffect: Boolean
)

object MeditationCatalog {
    // Exact 4 meditation tracks uploaded by the user (tracks 4, 5, 6, 7)
    val TRACKS: List<MeditationSoundItem> = listOf(
        MeditationSoundItem(
            key = "rr_drone_bell",
            title = "RR Drone & Bell",
            subtitle = "Deep ambient drone with gentle chimes",
            resId = R.raw.meditation_rr_drone_bell,
            isEffect = false
        ),
        MeditationSoundItem(
            key = "ambient_pad",
            title = "Ambient Meditation",
            subtitle = "Ethereal calm synthesizer pad",
            resId = R.raw.meditation_ambient_pad,
            isEffect = false
        ),
        MeditationSoundItem(
            key = "pure_piano",
            title = "Pure Meditation Tone",
            subtitle = "Soft peaceful piano melody",
            resId = R.raw.meditation_pure_piano,
            isEffect = false
        ),
        MeditationSoundItem(
            key = "uplifting_pad",
            title = "Uplifting Pad Texture",
            subtitle = "Warm flowing atmospheric harmony",
            resId = R.raw.meditation_uplifting_pad,
            isEffect = false
        )
    )

    // Real looping sound effects layered cleanly over any track
    val AMBIENT_EFFECTS: List<MeditationSoundItem> = listOf(
        MeditationSoundItem(
            key = "sfx_soft_rain",
            title = "Soft Rain",
            subtitle = "Gentle stereo rainfall ambience",
            resId = R.raw.sfx_soft_rain,
            isEffect = true
        ),
        MeditationSoundItem(
            key = "sfx_ocean_waves",
            title = "Ocean Waves",
            subtitle = "Slow rhythmic coastal surf",
            resId = R.raw.sfx_ocean_waves,
            isEffect = true
        ),
        MeditationSoundItem(
            key = "sfx_gentle_wind",
            title = "Gentle Wind",
            subtitle = "Calm sweeping breeze",
            resId = R.raw.sfx_gentle_wind,
            isEffect = true
        )
    )

    val ALL_MIXABLE: List<MeditationSoundItem> = TRACKS + AMBIENT_EFFECTS
    val SINGING_BOWL_RES_ID: Int = R.raw.sfx_singing_bowl
}

class MeditationAudioPlayer(
    context: Context,
    private val onError: ((String) -> Unit)? = null
) {
    private val appContext = context.applicationContext
    private val players = mutableMapOf<String, MediaPlayer>()
    private var chimePlayer: MediaPlayer? = null
    private var customFilePlayer: MediaPlayer? = null
    private var customFileUri: Uri? = null
    private var customFileVolume: Float = 0.7f

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _volumes = MutableStateFlow(
        mapOf(
            "rr_drone_bell" to 0.7f,
            "ambient_pad" to 0f,
            "pure_piano" to 0f,
            "uplifting_pad" to 0f,
            "sfx_soft_rain" to 0.25f,
            "sfx_ocean_waves" to 0f,
            "sfx_gentle_wind" to 0f
        )
    )
    val volumes: StateFlow<Map<String, Float>> = _volumes.asStateFlow()

    private var masterVolume: Float = 1f

    private fun buildMediaAttrs() = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private fun ensurePlayer(item: MeditationSoundItem): MediaPlayer? {
        players[item.key]?.let { return it }
        return try {
            val uri = Uri.parse("android.resource://${appContext.packageName}/${item.resId}")
            MediaPlayer().apply {
                setAudioAttributes(buildMediaAttrs())
                setDataSource(appContext, uri)
                isLooping = true
                prepare()
                val v = (_volumes.value[item.key] ?: 0f) * masterVolume
                setVolume(v, v)
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Track ${item.key} error ($what, $extra)")
                    true
                }
                players[item.key] = this
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not prepare meditation sound ${item.key}", e)
            null
        }
    }

    fun setVolume(key: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val updated = _volumes.value.toMutableMap()
        updated[key] = clamped
        _volumes.value = updated

        val item = MeditationCatalog.ALL_MIXABLE.firstOrNull { it.key == key }
        if (_isPlaying.value && item != null) {
            if (clamped > 0.01f) {
                val mp = ensurePlayer(item) ?: return
                val eff = clamped * masterVolume
                runCatching {
                    mp.setVolume(eff, eff)
                    if (!mp.isPlaying) mp.start()
                }
            } else {
                players[key]?.let { mp ->
                    runCatching { if (mp.isPlaying) mp.pause() }
                }
            }
        } else {
            players[key]?.let { mp ->
                val eff = clamped * masterVolume
                runCatching { mp.setVolume(eff, eff) }
            }
        }
    }

    fun applyPreset(presetVolumes: Map<String, Float>) {
        val updated = MeditationCatalog.ALL_MIXABLE.associate { item ->
            item.key to (presetVolumes[item.key] ?: 0f).coerceIn(0f, 1f)
        }
        _volumes.value = updated
        if (_isPlaying.value) {
            syncActivePlayers()
        }
    }

    fun setCustomAudioFile(uri: Uri?, volume: Float = 0.7f) {
        customFileVolume = volume.coerceIn(0f, 1f)
        customFileUri = uri
        runCatching { customFilePlayer?.stop() }
        runCatching { customFilePlayer?.release() }
        customFilePlayer = null
        if (uri != null && _isPlaying.value) {
            startCustomFile()
        }
    }

    fun setCustomFileVolume(volume: Float) {
        customFileVolume = volume.coerceIn(0f, 1f)
        val eff = customFileVolume * masterVolume
        customFilePlayer?.let { mp ->
            runCatching { mp.setVolume(eff, eff) }
        }
    }

    private fun startCustomFile() {
        val uri = customFileUri ?: return
        try {
            val mp = customFilePlayer ?: MediaPlayer().apply {
                setAudioAttributes(buildMediaAttrs())
                setDataSource(appContext, uri)
                isLooping = true
                prepare()
                customFilePlayer = this
            }
            val eff = customFileVolume * masterVolume
            mp.setVolume(eff, eff)
            if (!mp.isPlaying) mp.start()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to play custom meditation audio URI", e)
            runCatching { customFilePlayer?.release() }
            customFilePlayer = null
            onError?.invoke("Could not play selected audio file. Try an MP3 or WAV file.")
        }
    }

    fun setMasterFadeMultiplier(multiplier: Float) {
        masterVolume = multiplier.coerceIn(0f, 1f)
        players.forEach { (key, mp) ->
            val v = (_volumes.value[key] ?: 0f) * masterVolume
            runCatching { mp.setVolume(v, v) }
        }
        customFilePlayer?.let { mp ->
            val eff = customFileVolume * masterVolume
            runCatching { mp.setVolume(eff, eff) }
        }
    }

    fun play() {
        _isPlaying.value = true
        masterVolume = 1f
        syncActivePlayers()
    }

    fun pause() {
        _isPlaying.value = false
        players.values.forEach { mp ->
            runCatching { if (mp.isPlaying) mp.pause() }
        }
        customFilePlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.pause() }
        }
    }

    fun stop() {
        _isPlaying.value = false
        masterVolume = 1f
        players.values.forEach { mp ->
            runCatching {
                if (mp.isPlaying) mp.pause()
                mp.seekTo(0)
            }
        }
        customFilePlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.pause()
                mp.seekTo(0)
            }
        }
    }

    fun playSingingBowlChime(volume: Float = 0.85f) {
        try {
            chimePlayer?.let { prev ->
                runCatching { prev.stop() }
                runCatching { prev.release() }
            }
            val uri = Uri.parse("android.resource://${appContext.packageName}/${MeditationCatalog.SINGING_BOWL_RES_ID}")
            chimePlayer = MediaPlayer().apply {
                setAudioAttributes(buildMediaAttrs())
                setDataSource(appContext, uri)
                isLooping = false
                prepare()
                val eff = (volume * masterVolume).coerceIn(0.1f, 1f)
                setVolume(eff, eff)
                setOnCompletionListener {
                    runCatching { it.release() }
                    if (chimePlayer === it) chimePlayer = null
                }
                start()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play singing bowl chime", e)
        }
    }

    private fun syncActivePlayers() {
        var anyActive = customFileUri != null
        MeditationCatalog.ALL_MIXABLE.forEach { item ->
            val vol = _volumes.value[item.key] ?: 0f
            if (vol > 0.01f) {
                anyActive = true
                val mp = ensurePlayer(item)
                if (mp != null) {
                    val eff = vol * masterVolume
                    runCatching {
                        mp.setVolume(eff, eff)
                        if (!mp.isPlaying) mp.start()
                    }
                }
            } else {
                players[item.key]?.let { mp ->
                    runCatching { if (mp.isPlaying) mp.pause() }
                }
            }
        }
        if (!anyActive) {
            // Ensure default track plays smoothly if user taps Play with all sliders at 0
            setVolume("rr_drone_bell", 0.7f)
        }
        if (customFileUri != null) {
            startCustomFile()
        }
    }

    fun release() {
        _isPlaying.value = false
        players.values.forEach { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        players.clear()
        chimePlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        chimePlayer = null
        customFilePlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        customFilePlayer = null
    }

    companion object {
        private const val TAG = "MeditationAudioPlayer"
    }
}
