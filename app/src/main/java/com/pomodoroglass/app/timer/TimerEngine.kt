package com.pomodoroglass.app.timer

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TimerMode(val title: String, val idleHint: String, val defaultMinutes: Int) {
    FOCUS("专注", "保持专注，开始学习", 25),
    SHORT("短休息", "喝口水，看看远处", 5),
    LONG("长休息", "做点伸展，放松大脑", 15)
}

data class DayStats(val completed: Int, val focusSeconds: Long)

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("pomodoro", Context.MODE_PRIVATE)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    var autoStartNext: Boolean
        get() = prefs.getBoolean("auto_start_next", false)
        set(value) = prefs.edit().putBoolean("auto_start_next", value).apply()

    var soundOn: Boolean
        get() = prefs.getBoolean("sound_on", true)
        set(value) = prefs.edit().putBoolean("sound_on", value).apply()

    var vibrateOn: Boolean
        get() = prefs.getBoolean("vibrate_on", true)
        set(value) = prefs.edit().putBoolean("vibrate_on", value).apply()

    var backgroundKeep: Boolean
        get() = prefs.getBoolean("background_keep", false)
        set(value) = prefs.edit().putBoolean("background_keep", value).apply()

    var themeMode: Int
        get() = prefs.getInt("theme_mode", 0)
        set(value) = prefs.edit().putInt("theme_mode", value).apply()

    fun durationMinutes(mode: TimerMode): Int = when (mode) {
        TimerMode.FOCUS -> prefs.getInt("dur_focus", TimerMode.FOCUS.defaultMinutes)
        TimerMode.SHORT -> prefs.getInt("dur_short", TimerMode.SHORT.defaultMinutes)
        TimerMode.LONG -> prefs.getInt("dur_long", TimerMode.LONG.defaultMinutes)
    }

    fun setDurationMinutes(mode: TimerMode, minutes: Int) {
        prefs.edit()
            .putInt(
                when (mode) {
                    TimerMode.FOCUS -> "dur_focus"
                    TimerMode.SHORT -> "dur_short"
                    TimerMode.LONG -> "dur_long"
                },
                minutes
            )
            .apply()
    }

    fun todayKey(): String = dateFormat.format(Date())

    fun loadToday(): DayStats {
        if (prefs.getString("stats_date", null) != todayKey()) return DayStats(0, 0L)
        return DayStats(prefs.getInt("stats_completed", 0), prefs.getLong("stats_seconds", 0L))
    }

    fun addCompletedFocus(minutes: Int) {
        val today = todayKey()
        if (prefs.getString("stats_date", null) != today) {
            prefs.edit()
                .putString("stats_date", today)
                .putInt("stats_completed", 0)
                .putLong("stats_seconds", 0L)
                .apply()
        }
        prefs.edit()
            .putInt("stats_completed", prefs.getInt("stats_completed", 0) + 1)
            .putLong("stats_seconds", prefs.getLong("stats_seconds", 0L) + minutes * 60L)
            .apply()
    }

    fun markAlarmFired() {
        prefs.edit().putBoolean("alarm_fired", true).apply()
    }

    fun clearAlarmFired() {
        prefs.edit().putBoolean("alarm_fired", false).apply()
    }

    fun consumeAlarmFired(): Boolean {
        val fired = prefs.getBoolean("alarm_fired", false)
        if (fired) {
            prefs.edit().putBoolean("alarm_fired", false).apply()
        }
        return fired
    }
}

class TimerController(
    private val scope: CoroutineScope,
    private val settings: SettingsStore,
    private val onSessionComplete: (TimerMode) -> Unit
) {

    var mode by mutableStateOf(TimerMode.FOCUS)
        private set

    var isRunning by mutableStateOf(false)
        private set

    var remainingMs by mutableLongStateOf(settings.durationMinutes(TimerMode.FOCUS) * 60_000L)
        private set

    var completedToday by mutableIntStateOf(settings.loadToday().completed)
        private set

    var focusSecondsToday by mutableLongStateOf(settings.loadToday().focusSeconds)
        private set

    private var fullMs = settings.durationMinutes(TimerMode.FOCUS) * 60_000L
    private var tickJob: Job? = null
    private var endAtMillis = 0L

    /** 本次计时结束时刻（elapsedRealtime 基准），未计时时为 0 */
    val endAt: Long
        get() = if (isRunning) endAtMillis else 0L

    val progress: Float
        get() = if (fullMs <= 0L) 0f else (remainingMs.toFloat() / fullMs).coerceIn(0f, 1f)

    fun toggle() {
        if (isRunning) pause() else start()
    }

    fun start() {
        if (isRunning) return
        settings.clearAlarmFired()
        if (remainingMs <= 0L) remainingMs = fullMs
        endAtMillis = SystemClock.elapsedRealtime() + remainingMs
        isRunning = true
        tickJob = scope.launch {
            while (isActive) {
                remainingMs = (endAtMillis - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                if (remainingMs <= 0L) {
                    complete()
                    break
                }
                delay(200)
            }
        }
    }

    fun pause() {
        isRunning = false
        tickJob?.cancel()
        tickJob = null
    }

    fun reset() {
        pause()
        remainingMs = fullMs
    }

    fun skip() {
        pause()
        advanceMode()
    }

    fun selectMode(newMode: TimerMode) {
        if (newMode == mode) return
        pause()
        mode = newMode
        fullMs = settings.durationMinutes(newMode) * 60_000L
        remainingMs = fullMs
    }

    fun applyDurationChange(target: TimerMode, minutes: Int) {
        settings.setDurationMinutes(target, minutes)
        if (target == mode) {
            val newFull = minutes * 60_000L
            val atFull = !isRunning && remainingMs == fullMs
            fullMs = newFull
            remainingMs = if (atFull || remainingMs > newFull) newFull else remainingMs
        }
    }

    private suspend fun complete() {
        isRunning = false
        tickJob?.cancel()
        tickJob = null
        val finished = mode
        if (finished == TimerMode.FOCUS) {
            settings.addCompletedFocus(settings.durationMinutes(TimerMode.FOCUS))
            val today = settings.loadToday()
            completedToday = today.completed
            focusSecondsToday = today.focusSeconds
        }
        // 若兜底闹钟已提醒过（进程被回收场景），不再重复播放提醒
        val alarmFired = settings.consumeAlarmFired()
        if (!alarmFired) {
            onSessionComplete(finished)
        }
        advanceMode()
        if (settings.autoStartNext) start()
    }

    private fun advanceMode() {
        mode = when (mode) {
            TimerMode.FOCUS -> {
                if (completedToday > 0 && completedToday % 4 == 0) {
                    TimerMode.LONG
                } else {
                    TimerMode.SHORT
                }
            }
            else -> TimerMode.FOCUS
        }
        fullMs = settings.durationMinutes(mode) * 60_000L
        remainingMs = fullMs
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = (ms + 999L) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
