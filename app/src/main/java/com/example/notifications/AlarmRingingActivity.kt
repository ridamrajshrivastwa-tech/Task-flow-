package com.example.notifications

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TaskFlowDatabase
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.TaskFlowTheme
import com.example.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmRingingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreen()

        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, 0)
        val label = intent.getStringExtra(EXTRA_LABEL).orEmpty().ifBlank { "RR REMINDER Alarm" }
        val snoozeMinutes = intent.getIntExtra(EXTRA_SNOOZE_MIN, 5).coerceAtLeast(1)
        val soundKey = intent.getStringExtra(EXTRA_SOUND_KEY).orEmpty()
        val smartWake = intent.getBooleanExtra(EXTRA_SMART_WAKE, false)
        val soundTitle = CustomRingtoneHelper.displayTitle(soundKey, isAlarm = true)

        if (CustomRingtoneHelper.currentlyPlayingKey() == null) {
            CustomRingtoneHelper.playAlertSound(
                context = this,
                soundKey = soundKey,
                isAlarm = true,
                loop = true,
                smartWake = smartWake
            )
        }

        setContent {
            TaskFlowTheme(themeMode = "BLUE_PURPLE") {
                val istTimeFmt = remember {
                    SimpleDateFormat("hh:mm a", Locale.getDefault()).apply { timeZone = TimeUtils.INDIA_TIME_ZONE }
                }
                val istDateFmt = remember {
                    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).apply { timeZone = TimeUtils.INDIA_TIME_ZONE }
                }
                var currentTime by remember { mutableStateOf(istTimeFmt.format(Date())) }
                var currentDate by remember { mutableStateOf(istDateFmt.format(Date())) }

                LaunchedEffect(Unit) {
                    while (true) {
                        val now = Date()
                        currentTime = istTimeFmt.format(now)
                        currentDate = istDateFmt.format(now)
                        delay(5_000L)
                    }
                }

                val infinite = rememberInfiniteTransition(label = "alarmRingPulse")
                val pulseScale by infinite.animateFloat(
                    initialValue = 0.9f,
                    targetValue = 1.25f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulseScale"
                )
                val pulseAlpha by infinite.animateFloat(
                    initialValue = 0.55f,
                    targetValue = 0.14f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulseAlpha"
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1E3A8A), Color(0xFF4338CA), Color(0xFF7C3AED))
                            )
                        )
                        .padding(horizontal = 24.dp, vertical = 48.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "RR REMINDER",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                )
                            }
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = currentTime,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 54.sp,
                                color = Color.White
                            )
                            Text(
                                text = currentDate,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(200.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(164.dp)
                                        .scale(pulseScale)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.22f),
                                    border = BorderStroke(2.dp, Color.White.copy(alpha = 0.5f)),
                                    modifier = Modifier.size(120.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Alarm,
                                            contentDescription = "Alarm ringing",
                                            tint = Color.White,
                                            modifier = Modifier.size(56.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = if (smartWake) "Smart Wake • ♪ $soundTitle" else "♪ $soundTitle",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedButton(
                                onClick = { snoozeAndFinish(alarmId, snoozeMinutes) },
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .testTag("ringing_snooze_button")
                            ) {
                                Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Snooze ${snoozeMinutes}m", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { dismissAndFinish(alarmId) },
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF4338CA)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .testTag("ringing_dismiss_button")
                            ) {
                                Icon(Icons.Rounded.AlarmOff, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Dismiss", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun configureLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun snoozeAndFinish(alarmId: Int, snoozeMinutes: Int) {
        CustomRingtoneHelper.stopSound()
        NotificationHelper.cancelNotification(this, 40_000 + alarmId)
        val appCtx = applicationContext
        val alarmLabel = intent.getStringExtra(EXTRA_LABEL).orEmpty().ifBlank { "Alarm" }
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                com.example.data.local.UserPreferencesRepository(appCtx)
                    .appendAlarmHistoryEvent(alarmId, alarmLabel, "Snoozed (${snoozeMinutes}m)")
            }
            val db = TaskFlowDatabase.getInstance(appCtx)
            val alarm = db.alarmDao().getById(alarmId)
            if (alarm != null) {
                val snoozeUntil = System.currentTimeMillis() + snoozeMinutes * 60_000L
                TaskFlowScheduler.scheduleAlarm(appCtx, alarm, overrideTriggerMillis = snoozeUntil)
            }
        }
        finish()
    }

    private fun dismissAndFinish(alarmId: Int) {
        CustomRingtoneHelper.stopSound()
        NotificationHelper.cancelNotification(this, 40_000 + alarmId)
        val appCtx = applicationContext
        val alarmLabel = intent.getStringExtra(EXTRA_LABEL).orEmpty().ifBlank { "Alarm" }
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                com.example.data.local.UserPreferencesRepository(appCtx)
                    .appendAlarmHistoryEvent(alarmId, alarmLabel, "Dismissed")
            }
        }
        finish()
    }

    override fun onDestroy() {
        if (isFinishing) {
            CustomRingtoneHelper.stopSound()
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_SNOOZE_MIN = "extra_snooze_min"
        const val EXTRA_SOUND_KEY = "extra_sound_key"
        const val EXTRA_SMART_WAKE = "extra_smart_wake"
    }
}
