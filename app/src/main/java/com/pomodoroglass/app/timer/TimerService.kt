package com.pomodoroglass.app.timer

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.pomodoroglass.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 计时期间的前台服务：常驻通知使用系统倒计时（Chronometer）实时显示剩余时间。
 * 让计时在后台/锁屏时更不容易被系统回收。
 */
class TimerService : Service() {

    companion object {
        private const val CHANNEL_ID = "pomodoro_ongoing"
        private const val NOTIFICATION_ID = 1002
        private const val EXTRA_END_AT = "end_at"
        private const val EXTRA_MODE = "mode"
        private const val ALARM_REQUEST_CODE = 1001

        fun start(context: Context, endAtWallClock: Long, mode: TimerMode) {
            val intent = Intent(context, TimerService::class.java)
                .putExtra(EXTRA_END_AT, endAtWallClock)
                .putExtra(EXTRA_MODE, mode.name)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, TimerService::class.java))
        }

        /**
         * 用系统闹钟机制注册兜底提醒：即使应用进程被系统回收，到点也会被唤醒提醒。
         * setAlarmClock 与系统闹钟同机制，无需额外精确闹钟权限。
         */
        @SuppressLint("MissingPermission")
        fun scheduleAlarm(context: Context, triggerAtWallClock: Long, mode: TimerMode) {
            val am = context.getSystemService(AlarmManager::class.java)
            val intent = Intent(context, AlarmReceiver::class.java)
                .putExtra(EXTRA_MODE, mode.name)
            val pi = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtWallClock, null), pi)
            } catch (_: SecurityException) {
                // 精确闹钟权限不可用时降级为允许空闲期的非精确闹钟
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtWallClock, pi)
            }
        }

        fun cancelAlarm(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java)
            val intent = Intent(context, AlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var updateJob: Job? = null
    private var endAtWallClock = 0L
    private var mode = TimerMode.FOCUS

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        endAtWallClock = intent?.getLongExtra(EXTRA_END_AT, 0L) ?: 0L
        mode = runCatching {
            TimerMode.valueOf(intent?.getStringExtra(EXTRA_MODE) ?: "")
        }.getOrDefault(TimerMode.FOCUS)
        startForeground(NOTIFICATION_ID, buildNotification())
        startUpdating()
        return START_STICKY
    }

    override fun onDestroy() {
        updateJob?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "番茄钟常驻", NotificationManager.IMPORTANCE_LOW).apply {
                description = "计时进行中的常驻提醒"
                setShowBadge(false)
            }
        )
    }

    private fun buildNotification(): android.app.Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_tomato)
            .setContentTitle("${mode.title}进行中")
            .setContentText("点击返回应用")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(endAtWallClock)
            .build()
    }

    private fun startUpdating() {
        updateJob?.cancel()
        updateJob = scope.launch {
            while (isActive) {
                delay(30_000)
                if (endAtWallClock > 0 && endAtWallClock - System.currentTimeMillis() <= 0) {
                    stopSelf()
                    break
                }
            }
        }
    }
}
