package com.pomodoroglass.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp

@Composable
fun PauseGlyph(size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barWidth = w * 0.27f
        val barTop = h * 0.20f
        val barHeight = h * 0.60f
        val radius = CornerRadius(barWidth / 2)
        drawRoundRect(
            color,
            topLeft = Offset(w * 0.19f, barTop),
            size = Size(barWidth, barHeight),
            cornerRadius = radius
        )
        drawRoundRect(
            color,
            topLeft = Offset(w * 0.54f, barTop),
            size = Size(barWidth, barHeight),
            cornerRadius = radius
        )
    }
}

@Composable
fun SkipGlyph(size: Dp, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val triangle = Path().apply {
            moveTo(w * 0.20f, h * 0.18f)
            lineTo(w * 0.62f, h * 0.50f)
            lineTo(w * 0.20f, h * 0.82f)
            close()
        }
        drawPath(triangle, color)
        drawRoundRect(
            color,
            topLeft = Offset(w * 0.70f, h * 0.18f),
            size = Size(w * 0.10f, h * 0.64f),
            cornerRadius = CornerRadius(w * 0.05f)
        )
    }
}
