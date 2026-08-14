package com.pomodoroglass.app.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pomodoroglass.app.util.ChimePlayer
import com.pomodoroglass.app.util.PomodoroNotifier
import com.pomodoroglass.app.util.VibrationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 兜底闹钟：应用进程被系统回收时，到点由系统唤醒本接收器完成提醒。
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val settings = SettingsStore(appContext)
        settings.markAlarmFired()

        val mode = runCatching {
            TimerMode.valueOf(intent.getStringExtra("mode") ?: "")
        }.getOrDefault(TimerMode.FOCUS)

        PomodoroNotifier.ensureChannel(appContext)
        if (settings.vibrateOn) {
            VibrationHelper.vibrate(appContext)
        }
        if (settings.soundOn) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.Main).launch {
                ChimePlayer.playDone()
                pending.finish()
            }
        }

        val (title, text) = if (mode == TimerMode.FOCUS) {
            "专注完成 🍅" to "很棒！起来活动一下，让大脑休息片刻。"
        } else {
            "休息结束" to "准备开始下一轮专注吧！"
        }
        PomodoroNotifier.show(appContext, title, text)
    }
}
