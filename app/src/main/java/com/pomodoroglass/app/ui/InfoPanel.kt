package com.pomodoroglass.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pomodoroglass.app.R
import kotlin.math.roundToInt

data class TipCard(
    val iconRes: Int,
    val title: String,
    val body: String,
    val accent: Color
)

private val tipCards = listOf(
    TipCard(
        R.drawable.ic_tip_tomato,
        "番茄工作法",
        "选择一个待完成的学习任务，专注 25 分钟，然后休息 5 分钟。每完成 4 个番茄，进入一次 15 分钟的长休息。",
        Color(0xFFFF6B5E)
    ),
    TipCard(
        R.drawable.ic_tip_clock,
        "专注技巧",
        "一次只做一件事。把手机放远、关掉通知，让大脑进入心流状态。计时开始后尽量不要中断。",
        Color(0xFF6C8CFF)
    ),
    TipCard(
        R.drawable.ic_tip_book,
        "学习方法",
        "主动回忆比反复阅读更有效。每轮番茄结束后，花 2 分钟合上书，回想刚才学习的内容。",
        Color(0xFFA78BFA)
    ),
    TipCard(
        R.drawable.ic_tip_leaf,
        "休息建议",
        "休息时离开屏幕：喝水、远眺、伸展身体。不要刷短视频，那不算真正的休息。",
        Color(0xFF34D399)
    )
)

/**
 * 负一屏：从左侧滑入，显示带插图的文本信息，文字可长按复制。
 */
@Composable
fun InfoPanel(colors: AuroraColors, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    val view = LocalView.current
    val density = LocalDensity.current
    val panelWidthPx = (view.width * 0.82f).toInt()
    val slideAnim = remember { Animatable(-panelWidthPx.toFloat()) }
    val panelInteraction = remember { MutableInteractionSource() }
    LaunchedEffect(Unit) {
        slideAnim.animateTo(0f, tween(durationMillis = 320))
    }

    Box(Modifier.fillMaxSize()) {
        // 遮罩：点击面板外区域关闭
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.40f))
                .clickable(onClick = onDismiss)
        )
        // 面板：从左侧滑入
        Box(
            Modifier
                .fillMaxHeight()
                .width(with(density) { panelWidthPx.toDp() })
                .align(Alignment.CenterStart)
                .offset { IntOffset(slideAnim.value.roundToInt(), 0) }
                .clickable(
                    interactionSource = panelInteraction,
                    indication = null,
                    enabled = true,
                    onClick = {}
                )
        ) {
            GlassSurface(
                cornerRadius = 24.dp,
                blurRadius = 28.dp,
                tint = colors.glassTint.copy(
                    alpha = (colors.glassTint.alpha + 0.14f).coerceAtMost(0.62f)
                ),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "学习贴士",
                                color = colors.textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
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
                    Spacer(Modifier.height(18.dp))
                    tipCards.forEach { card ->
                        TipCardView(card, colors)
                        Spacer(Modifier.height(12.dp))
                    }
                    PayCardView(colors)
                }
            }
        }
    }
}

@Composable
private fun PayCardView(colors: AuroraColors) {
    GlassSurface(
        cornerRadius = 20.dp,
        blurRadius = 20.dp,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "打赏作者",
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "如果这个应用对你有帮助，欢迎扫码支持作者 ☕",
                color = colors.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Image(
                painter = painterResource(R.drawable.ic_pay_code),
                contentDescription = "收款码",
                modifier = Modifier.size(170.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "微信 / 支付宝扫码",
                color = colors.textSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun TipCardView(card: TipCard, colors: AuroraColors) {
    GlassSurface(
        cornerRadius = 20.dp,
        blurRadius = 20.dp,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row {
            Icon(
                painter = painterResource(card.iconRes),
                contentDescription = null,
                tint = card.accent,
                modifier = Modifier.size(52.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    card.title,
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                SelectionContainer {
                    Text(
                        card.body,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}
