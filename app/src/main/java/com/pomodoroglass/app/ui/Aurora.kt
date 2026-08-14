package com.pomodoroglass.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection

@Composable
fun AuroraBackdrop(
    colors: AuroraColors,
    content: @Composable BoxScope.() -> Unit
) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val bitmap = remember(size, colors) {
        if (size.width <= 0 || size.height <= 0) null else renderAurora(size, colors)
    }
    val sweepTransition = rememberInfiniteTransition(label = "sweep")
    val sweepT by sweepTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "sweepT"
    )
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { size = it }
                .drawBehind {
                    val bmp = bitmap
                    if (bmp != null) {
                        drawImage(bmp, dstSize = IntSize(size.width, size.height))
                    } else {
                        drawAurora(colors)
                    }
                }
        )
        CompositionLocalProvider(LocalAuroraBitmap provides bitmap) {
            CompositionLocalProvider(LocalAuroraSize provides size) {
                content()
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { drawSweep(sweepT, colors.sweep) }
        )
    }
}

private fun renderAurora(size: IntSize, colors: AuroraColors): ImageBitmap {
    val bitmap = ImageBitmap(size.width, size.height)
    val canvas = Canvas(bitmap)
    val scope = CanvasDrawScope()
    scope.draw(
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = Size(size.width.toFloat(), size.height.toFloat())
    ) {
        drawAurora(colors)
    }
    return bitmap
}

private fun DrawScope.drawAurora(colors: AuroraColors) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom)))
    drawBlob(colors.blobs[0], Offset(w * 0.04f, h * 0.08f), w * 0.62f)
    drawBlob(colors.blobs[1], Offset(w * 0.96f, h * 0.20f), w * 0.56f)
    drawBlob(colors.blobs[2], Offset(w * 0.10f, h * 0.95f), w * 0.68f)
    drawBlob(colors.blobs[3], Offset(w * 0.92f, h * 0.86f), w * 0.50f)
}

private fun DrawScope.drawBlob(blob: Pair<Color, Float>, center: Offset, radius: Float) {
    val color = blob.first
    val alpha = blob.second
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawSweep(t: Float, color: Color) {
    val bandWidth = size.width * 1.15f
    val x = -bandWidth + t * (size.width + bandWidth)
    val brush = Brush.linearGradient(
        colors = listOf(color.copy(alpha = 0f), color.copy(alpha = 0.07f), color.copy(alpha = 0f)),
        start = Offset(x, 0f),
        end = Offset(x + bandWidth, size.height * 0.65f)
    )
    drawRect(brush = brush)
}
