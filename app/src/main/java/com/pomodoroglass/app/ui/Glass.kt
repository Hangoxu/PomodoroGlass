package com.pomodoroglass.app.ui

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pomodoroglass.app.util.hapticClick
import kotlin.math.roundToInt

/**
 * 磨砂玻璃面：在面板内放置一张与屏幕极光背景对齐的副本，用 Compose blur 做高斯模糊，
 * 再叠一层半透明白与顶部高光、细描边，模拟苹果系统的 frosted glass。
 * Android 12+ 由系统 RenderEffect 提供真模糊；低版本自动降级为半透明玻璃。
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    blurRadius: Dp = 24.dp,
    tint: Color = LocalAurora.current.glassTint,
    borderColor: Color = LocalAurora.current.glassBorder,
    highlight: Color = LocalAurora.current.glassHighlight,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val backdrop = LocalAuroraBitmap.current
    val rootSize = LocalAuroraSize.current
    var glassPos by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val rootWidth = with(density) { rootSize.width.toDp() }
    val rootHeight = with(density) { rootSize.height.toDp() }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .onGloballyPositioned { glassPos = it.positionInRoot() }
            .clip(shape),
        contentAlignment = contentAlignment
    ) {
        if (backdrop != null && rootSize.width > 0 && rootSize.height > 0) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .offset {
                        IntOffset(
                            -glassPos.x.roundToInt(),
                            -glassPos.y.roundToInt()
                        )
                    }
                    .size(rootWidth, rootHeight)
                    .drawBehind {
                        drawImage(
                            backdrop,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt())
                        )
                    }
                    .blur(blurRadius)
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .drawBehind {
                    drawRect(
                        if (Build.VERSION.SDK_INT >= 31) {
                            tint
                        } else {
                            tint.copy(alpha = 0.55f)
                        }
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to highlight.copy(alpha = 0.32f),
                            0.45f to highlight.copy(alpha = 0.07f),
                            1f to highlight.copy(alpha = 0f)
                        )
                    )
                }
        )
        Box(
            Modifier
                .matchParentSize()
                .border(1.dp, borderColor, shape)
        )
        Box(
            Modifier
                .align(contentAlignment)
                .padding(contentPadding)
                .fillMaxSize()
        ) {
            content()
        }
    }
}

@Composable
fun GlassIconButton(
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalAurora.current.glassTint,
    border: Color = LocalAurora.current.glassBorder,
    icon: @Composable () -> Unit
) {
    GlassSurface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .hapticClick(role = Role.Button, onClick = onClick),
        cornerRadius = size / 2,
        tint = tint,
        borderColor = border
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            icon()
        }
    }
}
