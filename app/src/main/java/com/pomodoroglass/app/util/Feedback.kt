package com.pomodoroglass.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.pomodoroglass.app.R
import com.pomodoroglass.app.timer.SettingsStore
import com.pomodoroglass.app.timer.TimerMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun notifyCompletion(
    context: Context,
    scope: CoroutineScope,
    settings: SettingsStore,
    mode: TimerMode
) {
    PomodoroNotifier.ensureChannel(context)
    if (settings.soundOn) {
        scope.launch { ChimePlayer.playDone() }
    }
    if (settings.vibrateOn) {
        VibrationHelper.vibrate(context)
    }
    val (title, text) = when (mode) {
        TimerMode.FOCUS -> "专注完成 🍅" to "很棒！起来活动一下，让大脑休息片刻。"
        else -> "休息结束" to "准备开始下一轮专注吧！"
    }
    PomodoroNotifier.show(context, title, text)
}

object ChimePlayer {
    suspend fun playDone() {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 90)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 180)
            delay(240)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 180)
            delay(240)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 500)
            delay(550)
            tone.release()
        } catch (_: Exception) {
            // 无音频设备时静默忽略
        }
    }
}

object VibrationHelper {
    private fun vibrator(context: Context): Vibrator? {
        try {
            return if (Build.VERSION.SDK_INT >= 31) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
        } catch (_: Exception) {
            return null
        }
    }

    private fun vibrateOnce(context: Context, durationMs: Long, amplitude: Int) {
        val v = vibrator(context) ?: return
        try {
            if (v.hasVibrator()) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            }
        } catch (_: Exception) {
            // 忽略振动失败
        }
    }

    /** 点击 UI 时的轻微触感 */
    fun tap(context: Context) = vibrateOnce(context, 18L, 70)

    /** 滚轮每滚过一个值时的轻 tick */
    fun tick(context: Context) = vibrateOnce(context, 10L, 50)

    /** 专注/休息完成的提醒振动 */
    fun vibrate(context: Context) {
        val v = vibrator(context) ?: return
        try {
            if (v.hasVibrator()) {
                v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 180, 300), -1))
            }
        } catch (_: Exception) {
            // 忽略振动失败
        }
    }
}

/**
 * 带轻触反馈的可点击 Modifier：点击时先轻微震动再执行动作。
 */
@Composable
fun Modifier.hapticClick(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val context = LocalContext.current.applicationContext
    return clickable(enabled = enabled, role = role, onClick = {
        VibrationHelper.tap(context)
        onClick()
    })
}

object PomodoroNotifier {
    private const val CHANNEL_ID = "pomodoro_reminder"
    private const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "番茄钟提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "专注或休息结束时提醒你"
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tomato)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
}
