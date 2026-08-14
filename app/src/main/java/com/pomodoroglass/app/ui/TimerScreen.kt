package com.pomodoroglass.app.ui

import android.app.Activity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.pomodoroglass.app.timer.SettingsStore
import com.pomodoroglass.app.timer.TimerController
import com.pomodoroglass.app.timer.TimerService
import com.pomodoroglass.app.timer.TimerMode
import com.pomodoroglass.app.timer.formatTime
import com.pomodoroglass.app.util.hapticClick
import com.pomodoroglass.app.util.notifyCompletion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun PomodoroApp() {
    val context = LocalContext.current.applicationContext
    val activity = LocalContext.current as? Activity
    val settings = remember { SettingsStore(context) }
    val scope = rememberCoroutineScope()
    val controller = remember {
        TimerController(
            scope = scope,
            settings = settings,
            onSessionComplete = { mode -> notifyCompletion(context, scope, settings, mode) }
        )
    }
    var themeMode by remember { mutableIntStateOf(settings.themeMode) }
    var showSettings by remember { mutableStateOf(false) }
    var showInfoPanel by remember { mutableStateOf(false) }
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }
    val colors = if (dark) DarkAurora else LightAurora
    val accent = accentFor(controller.mode)
    LaunchedEffect(dark) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
    // 后台常驻：计时运行时启动前台服务并注册系统闹钟兜底
    LaunchedEffect(controller.isRunning, controller.mode, settings.backgroundKeep) {
        if (settings.backgroundKeep && controller.isRunning && controller.remainingMs > 0) {
            val remaining = controller.remainingMs
            TimerService.start(
                context,
                System.currentTimeMillis() + remaining,
                controller.mode
            )
            TimerService.scheduleAlarm(
                context,
                System.currentTimeMillis() + remaining,
                controller.mode
            )
        } else {
            TimerService.stop(context)
            TimerService.cancelAlarm(context)
        }
    }
    val contentBlur by animateDpAsState(
        targetValue = if (showSettings || showInfoPanel) 18.dp else 0.dp,
        animationSpec = tween(durationMillis = 300),
        label = "backdropBlur"
    )

    CompositionLocalProvider(LocalAurora provides colors) {
        AuroraBackdrop(colors = colors) {
            Box(
                Modifier
                    .fillMaxSize()
                    .blur(contentBlur)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            var startX = 0f
                            var startY = 0f
                            var tracking = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: continue
                                val pos = change.position
                                if (change.pressed) {
                                    if (!tracking) {
                                        tracking = true
                                        startX = pos.x
                                        startY = pos.y
                                    } else {
                                        val dx = pos.x - startX
                                        val dy = pos.y - startY
                                        if (dx > 140 && dx > abs(dy) * 2) {
                                            showInfoPanel = true
                                            tracking = false
                                        }
                                    }
                                } else {
                                    tracking = false
                                }
                            }
                        }
                    }
                    .systemBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                Column(Modifier.fillMaxSize()) {
                    Header(
                        colors,
                        onOpenInfo = { showInfoPanel = true },
                        onOpenSettings = { showSettings = true }
                    )
                    Spacer(Modifier.height(16.dp))
                    ModeSelector(controller.mode, colors, controller::selectMode)
                    Spacer(Modifier.weight(1f))
                    TimerRing(
                        progress = controller.progress,
                        accent = accent,
                        colors = colors,
                        timeText = formatTime(controller.remainingMs),
                        statusText = if (controller.isRunning) {
                            "${controller.mode.title} · 进行中"
                        } else {
                            controller.mode.title
                        },
                        hintText = if (controller.isRunning) "保持节奏，专注当下" else controller.mode.idleHint,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.weight(1f))
                    ControlsRow(controller, accent, colors)
                    Spacer(Modifier.height(18.dp))
                    StatsCard(controller, colors)
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            settings = settings,
            colors = colors,
            themeMode = themeMode,
            onThemeModeChange = {
                themeMode = it
                settings.themeMode = it
            },
            onDurationChange = controller::applyDurationChange,
            onDismiss = { showSettings = false }
        )
    }
    if (showInfoPanel) {
        InfoPanel(colors = colors, onDismiss = { showInfoPanel = false })
    }
}

@Composable
private fun Header(
    colors: AuroraColors,
    onOpenInfo: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            size = 44.dp,
            onClick = onOpenInfo,
            tint = colors.glassTint,
            border = colors.glassBorder
        ) {
            Icon(
                Icons.Filled.Menu,
                contentDescription = "学习贴士",
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "番茄专注",
                color = colors.textPrimary,
                fontSize = 27.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                todayLabel(),
                color = colors.textSecondary,
                fontSize = 13.sp
            )
        }
        GlassIconButton(
            size = 44.dp,
            onClick = onOpenSettings,
            tint = colors.glassTint,
            border = colors.glassBorder
        ) {
            Icon(
                Icons.Filled.Settings,
                contentDescription = "设置",
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ModeSelector(
    selected: TimerMode,
    colors: AuroraColors,
    onSelect: (TimerMode) -> Unit
) {
    GlassSurface(
        cornerRadius = 999.dp,
        blurRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        tint = colors.glassTint,
        borderColor = colors.glassBorder,
        contentPadding = PaddingValues(5.dp)
    ) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TimerMode.entries.forEach { mode ->
                val isSelected = mode == selected
                val accent = accentFor(mode)
                val backgroundModifier = if (isSelected) {
                    Modifier.background(Brush.linearGradient(accent.colors))
                } else {
                    Modifier
                }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .then(backgroundModifier)
                        .hapticClick { onSelect(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        mode.title,
                        color = if (isSelected) Color.White else colors.textSecondary,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlsRow(
    controller: TimerController,
    accent: ModeAccent,
    colors: AuroraColors
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            size = 56.dp,
            onClick = controller::skip,
            tint = colors.glassTint,
            border = colors.glassBorder
        ) {
            SkipGlyph(
                size = 22.dp,
                color = colors.textPrimary,
                modifier = Modifier.semantics { contentDescription = "跳过" }
            )
        }

        val glowTransition = rememberInfiniteTransition(label = "playGlow")
        val glowAlpha by glowTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "playGlowAlpha"
        )
        Box(
            Modifier
                .size(84.dp)
                .shadow(20.dp, CircleShape, spotColor = accent.glow.copy(alpha = glowAlpha))
                .clip(CircleShape)
                .background(Brush.linearGradient(accent.colors))
                .hapticClick(onClick = controller::toggle)
                .semantics {
                    contentDescription = if (controller.isRunning) "暂停" else "开始"
                },
            contentAlignment = Alignment.Center
        ) {
            if (controller.isRunning) {
                PauseGlyph(size = 30.dp, color = Color.White)
            } else {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(40.dp)
                        .padding(start = 4.dp)
                )
            }
        }

        GlassIconButton(
            size = 56.dp,
            onClick = controller::reset,
            tint = colors.glassTint,
            border = colors.glassBorder
        ) {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = "重置",
                tint = colors.textPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun StatsCard(controller: TimerController, colors: AuroraColors) {
    GlassSurface(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.fillMaxWidth()) {
            StatItem(
                "今日番茄",
                "${controller.completedToday}",
                "个",
                colors,
                Modifier.weight(1f)
            )
            DividerDot(colors)
            StatItem(
                "专注时长",
                "${controller.focusSecondsToday / 60}",
                "分钟",
                colors,
                Modifier.weight(1f)
            )
            DividerDot(colors)
            val cycle = if (controller.completedToday == 0) 0 else (controller.completedToday - 1) % 4 + 1
            StatItem(
                "本轮进度",
                "$cycle/4",
                "",
                colors,
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    unit: String,
    colors: AuroraColors,
    modifier: Modifier = Modifier
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            color = colors.textSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                color = colors.textPrimary,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(3.dp))
                Text(
                    unit,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun DividerDot(colors: AuroraColors) {
    Box(
        Modifier
            .width(1.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(1.dp))
            .background(colors.glassBorder.copy(alpha = 0.5f))
    )
}

private fun todayLabel(): String =
    SimpleDateFormat("M月d日 EEEE", Locale.CHINESE).format(Date())
