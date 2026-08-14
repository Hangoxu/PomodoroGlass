package com.pomodoroglass.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import com.pomodoroglass.app.timer.TimerMode

data class AuroraColors(
    val bgTop: Color,
    val bgBottom: Color,
    val blobs: List<Pair<Color, Float>>,
    val glassTint: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val sweep: Color,
    val toggleOn: Color
)

val DarkAurora = AuroraColors(
    bgTop = Color(0xFF0B1026),
    bgBottom = Color(0xFF1B1030),
    blobs = listOf(
        Color(0xFF3B5BFF) to 0.62f,
        Color(0xFF8B5CF6) to 0.55f,
        Color(0xFFFF4D8D) to 0.42f,
        Color(0xFF14B8A6) to 0.38f
    ),
    glassTint = Color.White.copy(alpha = 0.10f),
    glassBorder = Color.White.copy(alpha = 0.24f),
    glassHighlight = Color.White,
    textPrimary = Color.White.copy(alpha = 0.96f),
    textSecondary = Color.White.copy(alpha = 0.60f),
    sweep = Color.White,
    toggleOn = Color(0xFF34D399)
)

val LightAurora = AuroraColors(
    bgTop = Color(0xFFE3E8FB),
    bgBottom = Color(0xFFF4E9FA),
    blobs = listOf(
        Color(0xFF93A8FF) to 0.62f,
        Color(0xFFC4A5F8) to 0.58f,
        Color(0xFFFF9EC4) to 0.48f,
        Color(0xFF7FE3CE) to 0.52f
    ),
    glassTint = Color.White.copy(alpha = 0.42f),
    glassBorder = Color.White.copy(alpha = 0.68f),
    glassHighlight = Color.White,
    textPrimary = Color(0xFF181C30),
    textSecondary = Color(0xFF464C66).copy(alpha = 0.86f),
    sweep = Color.White,
    toggleOn = Color(0xFF34D399)
)

data class ModeAccent(val colors: List<Color>, val glow: Color)

val FocusAccent = ModeAccent(listOf(Color(0xFFFF8A5C), Color(0xFFFF4D6D)), Color(0xFFFF4D6D))
val ShortAccent = ModeAccent(listOf(Color(0xFF34D399), Color(0xFF22B8CF)), Color(0xFF22B8CF))
val LongAccent = ModeAccent(listOf(Color(0xFF6C8CFF), Color(0xFFA78BFA)), Color(0xFF8B5CF6))

fun accentFor(mode: TimerMode): ModeAccent = when (mode) {
    TimerMode.FOCUS -> FocusAccent
    TimerMode.SHORT -> ShortAccent
    TimerMode.LONG -> LongAccent
}

val LocalAurora = staticCompositionLocalOf<AuroraColors> { DarkAurora }
val LocalAuroraBitmap = staticCompositionLocalOf<ImageBitmap?> { null }
val LocalAuroraSize = staticCompositionLocalOf<IntSize> { IntSize.Zero }
