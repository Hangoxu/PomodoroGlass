package com.pomodoroglass.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoroglass.app.timer.SettingsStore
import com.pomodoroglass.app.timer.TimerMode
import com.pomodoroglass.app.util.hapticClick

@Composable
fun SettingsSheet(
    settings: SettingsStore,
    colors: AuroraColors,
    themeMode: Int,
    onThemeModeChange: (Int) -> Unit,
    onDurationChange: (TimerMode, Int) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current.applicationContext
    var autoStart by remember { mutableStateOf(settings.autoStartNext) }
    var soundOn by remember { mutableStateOf(settings.soundOn) }
    var vibrateOn by remember { mutableStateOf(settings.vibrateOn) }
    var backgroundKeep by remember { mutableStateOf(settings.backgroundKeep) }
    val panelInteraction = remember { MutableInteractionSource() }

    Box(Modifier.fillMaxSize()) {
        // 遮罩：点击面板外区域关闭
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .hapticClick(onClick = onDismiss)
        ) {
        }
        // 底部面板：固定高度（屏幕 92%），已到极限无法继续上滑
        Box(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .align(Alignment.BottomCenter)
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null,
                    enabled = true,
                    onClick = {}
                )
        ) {
            GlassSurface(
                cornerRadius = 30.dp,
                blurRadius = 30.dp,
                tint = colors.glassTint.copy(
                    alpha = (colors.glassTint.alpha + 0.14f).coerceAtMost(0.62f)
                ),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "设置",
                            color = colors.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        GlassIconButton(
                            size = 34.dp,
                            onClick = onDismiss,
                            tint = colors.glassTint,
                            border = colors.glassBorder
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "关闭",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    SectionTitle("时长（分钟）", colors)
                    DurationWheels(settings, onDurationChange, colors)

                    SectionTitle("行为", colors)
                    ToggleRow(
                        "自动开始下一阶段",
                        autoStart,
                        {
                            autoStart = it
                            settings.autoStartNext = it
                        },
                        colors
                    )
                    ToggleRow(
                        "完成提示音",
                        soundOn,
                        {
                            soundOn = it
                            settings.soundOn = it
                        },
                        colors
                    )
                    ToggleRow(
                        "振动提醒",
                        vibrateOn,
                        {
                            vibrateOn = it
                            settings.vibrateOn = it
                        },
                        colors
                    )
                    ToggleRow(
                        "后台常驻",
                        backgroundKeep,
                        {
                            backgroundKeep = it
                            settings.backgroundKeep = it
                        },
                        colors
                    )
                    if (backgroundKeep) {
                        Text(
                            "计时时会驻留后台，到点即使应用被回收也会提醒。建议允许本应用后台运行、不受电池限制。",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassTint)
                                .clickable {
                                    // 部分品牌（如 ColorOS）没有标准的电池优化页，
                                    // 找不到时降级到应用详情页，避免崩溃退出
                                    try {
                                        context.startActivity(
                                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    } catch (_: Exception) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                                    .setData(Uri.parse("package:${context.packageName}"))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "去系统设置允许后台运行",
                                color = colors.textPrimary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    SectionTitle("外观", colors)
                    ThemeSegmented(themeMode, onThemeModeChange, colors)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, colors: AuroraColors) {
    Text(
        text,
        color = colors.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun DurationWheels(
    settings: SettingsStore,
    onChange: (TimerMode, Int) -> Unit,
    colors: AuroraColors
) {
    val focusState = rememberLazyListState()
    val shortState = rememberLazyListState()
    val longState = rememberLazyListState()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TimerMode.entries.forEach { mode ->
            val state = when (mode) {
                TimerMode.FOCUS -> focusState
                TimerMode.SHORT -> shortState
                TimerMode.LONG -> longState
            }
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    mode.title,
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                WheelPicker(
                    listState = state,
                    start = 1,
                    end = 90,
                    initial = settings.durationMinutes(mode),
                    colors = colors,
                    onValueChange = { minutes -> onChange(mode, minutes) }
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    colors: AuroraColors
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        GlassSwitch(checked, onCheckedChange, colors)
    }
}

@Composable
private fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    colors: AuroraColors
) {
    val trackWidth = 50.dp
    val trackHeight = 30.dp
    val knobSize = 24.dp
    val offset by animateDpAsState(
        targetValue = if (checked) trackWidth - knobSize - 4.dp else 4.dp,
        animationSpec = tween(200),
        label = "switchKnob"
    )
    Box(
        Modifier
            .size(trackWidth, trackHeight)
            .clip(RoundedCornerShape(trackHeight / 2))
            .background(if (checked) colors.toggleOn else colors.glassTint)
            .hapticClick { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .padding(start = offset)
                .size(knobSize)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun ThemeSegmented(
    themeMode: Int,
    onChange: (Int) -> Unit,
    colors: AuroraColors
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(colors.glassTint)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val options = listOf(0 to "跟随系统", 1 to "浅色", 2 to "深色")
        options.forEach { (value, label) ->
            val selected = value == themeMode
            val backgroundModifier = if (selected) {
                Modifier.background(Brush.linearGradient(LongAccent.colors))
            } else {
                Modifier
            }
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(999.dp))
                    .then(backgroundModifier)
                    .hapticClick { onChange(value) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (selected) Color.White else colors.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}
