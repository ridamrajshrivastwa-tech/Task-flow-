package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.R

data class BundledSoundOption(
    val key: String,
    val title: String,
    val subtitle: String,
    val resId: Int,
    val isAlarm: Boolean
)

object CustomRingtoneHelper {
    private const val TAG = "CustomRingtoneHelper"

    const val DEFAULT_ALARM_SOUND = "alarm_seven_am_breakthrough"
    const val DEFAULT_REMINDER_SOUND = "reminder_deep_siren"

    val ALARM_SOUNDS: List<BundledSoundOption> = listOf(
        BundledSoundOption(
            key = "alarm_seven_am_breakthrough",
            title = "7 AM Breakthrough",
            subtitle = "Energetic wake-up instrumental",
            resId = R.raw.alarm_seven_am_breakthrough,
            isAlarm = true
        ),
        BundledSoundOption(
            key = "alarm_sun_on_the_sill",
            title = "Sun on the Sill",
            subtitle = "Warm morning song",
            resId = R.raw.alarm_sun_on_the_sill,
            isAlarm = true
        ),
        BundledSoundOption(
            key = "alarm_iron_and_hide",
            title = "Iron and Hide",
            subtitle = "Heavy rhythmic alarm beat",
            resId = R.raw.alarm_iron_and_hide,
            isAlarm = true
        )
    )

    val REMINDER_SOUNDS: List<BundledSoundOption> = listOf(
        BundledSoundOption(
            key = "reminder_deep_siren",
            title = "Deep Reverberant Siren",
            subtitle = "Resonant urgent reminder tone",
            resId = R.raw.reminder_deep_siren,
            isAlarm = false
        ),
        BundledSoundOption(
            key = "reminder_rapid_beep",
            title = "Rapid Alarm Beep",
            subtitle = "Crisp repeating alert beep",
            resId = R.raw.reminder_rapid_beep,
            isAlarm = false
        )
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activePlayer: MediaPlayer? = null
    private var activeKey: String? = null
    private var rampRunnable: Runnable? = null
    private var autoStopRunnable: Runnable? = null

    fun resolveSound(soundKey: String?, isAlarm: Boolean): BundledSoundOption {
        val pool = if (isAlarm) ALARM_SOUNDS else REMINDER_SOUNDS
        if (!soundKey.isNullOrBlank()) {
            pool.firstOrNull { it.key == soundKey }?.let { return it }
        }
        return pool.first()
    }

    fun isCustomUri(soundKey: String?): Boolean =
        !soundKey.isNullOrBlank() && (soundKey.startsWith("content://") || soundKey.startsWith("file://"))

    fun displayTitle(soundKey: String?, isAlarm: Boolean): String {
        if (isCustomUri(soundKey)) return "Custom Phone Audio"
        return resolveSound(soundKey, isAlarm).title
    }

    fun rawResUri(context: Context, resId: Int): Uri =
        Uri.parse("android.resource://${context.packageName}/$resId")

    fun currentlyPlayingKey(): String? = activeKey

    fun playAlertSound(
        context: Context,
        soundKey: String?,
        isAlarm: Boolean,
        loop: Boolean = isAlarm,
        smartWake: Boolean = false
    ) {
        stopSound()
        val appCtx = context.applicationContext
        mainHandler.post {
            try {
                val player = MediaPlayer()
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(if (isAlarm) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                player.setAudioAttributes(attrs)
                if (isCustomUri(soundKey)) {
                    player.setDataSource(appCtx, Uri.parse(soundKey))
                } else {
                    val opt = resolveSound(soundKey, isAlarm)
                    player.setDataSource(appCtx, rawResUri(appCtx, opt.resId))
                }
                player.isLooping = loop
                player.prepare()

                if (smartWake && isAlarm) {
                    var step = 0
                    val totalSteps = 18 // 18 * 2.5s = 45s gradual ramp
                    player.setVolume(0.18f, 0.18f)
                    val ramp = object : Runnable {
                        override fun run() {
                            val mp = activePlayer ?: return
                            step++
                            val vol = (0.18f + (0.82f * step / totalSteps)).coerceIn(0.18f, 1f)
                            runCatching { mp.setVolume(vol, vol) }
                            if (step < totalSteps) {
                                mainHandler.postDelayed(this, 2500L)
                            }
                        }
                    }
                    rampRunnable = ramp
                    mainHandler.postDelayed(ramp, 2500L)
                } else {
                    player.setVolume(1f, 1f)
                }

                player.setOnCompletionListener {
                    if (!loop) stopSound()
                }
                player.setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error ($what, $extra); falling back to bundled tone")
                    stopSound()
                    if (isCustomUri(soundKey)) {
                        playAlertSound(appCtx, null, isAlarm, loop, smartWake = false)
                    }
                    true
                }

                activePlayer = player
                activeKey = if (isCustomUri(soundKey)) soundKey else resolveSound(soundKey, isAlarm).key
                player.start()

                // Auto-stop reminders after 15 seconds if not manually dismissed
                if (!isAlarm && !loop) {
                    val stopTask = Runnable { stopSound() }
                    autoStopRunnable = stopTask
                    mainHandler.postDelayed(stopTask, 15_000L)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to play alert sound '$soundKey'", e)
                stopSound()
                if (isCustomUri(soundKey)) {
                    playAlertSound(appCtx, null, isAlarm, loop, smartWake = false)
                }
            }
        }
    }

    fun playPreview(context: Context, soundKey: String?, isAlarm: Boolean, onFinished: () -> Unit = {}) {
        val targetKey = if (isCustomUri(soundKey)) soundKey else resolveSound(soundKey, isAlarm).key
        if (activeKey == targetKey && activePlayer != null) {
            stopSound()
            onFinished()
            return
        }
        stopSound()
        val appCtx = context.applicationContext
        mainHandler.post {
            try {
                val player = MediaPlayer()
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                player.setAudioAttributes(attrs)
                if (isCustomUri(soundKey)) {
                    player.setDataSource(appCtx, Uri.parse(soundKey))
                } else {
                    val opt = resolveSound(soundKey, isAlarm)
                    player.setDataSource(appCtx, rawResUri(appCtx, opt.resId))
                }
                player.isLooping = false
                player.prepare()
                player.setVolume(0.9f, 0.9f)
                player.setOnCompletionListener {
                    stopSound()
                    onFinished()
                }
                player.setOnErrorListener { _, _, _ ->
                    stopSound()
                    onFinished()
                    true
                }
                activePlayer = player
                activeKey = targetKey
                player.start()

                // Stop previews after 18s automatically so they don't keep running
                val stopTask = Runnable {
                    stopSound()
                    onFinished()
                }
                autoStopRunnable = stopTask
                mainHandler.postDelayed(stopTask, 18_000L)
            } catch (e: Exception) {
                Log.w(TAG, "Preview failed for '$soundKey'", e)
                stopSound()
                onFinished()
            }
        }
    }

    fun stopSound() {
        mainHandler.post {
            rampRunnable?.let { mainHandler.removeCallbacks(it) }
            rampRunnable = null
            autoStopRunnable?.let { mainHandler.removeCallbacks(it) }
            autoStopRunnable = null
            val mp = activePlayer
            activePlayer = null
            activeKey = null
            if (mp != null) {
                runCatching {
                    if (mp.isPlaying) mp.stop()
                }
                runCatching { mp.release() }
            }
        }
    }
}
