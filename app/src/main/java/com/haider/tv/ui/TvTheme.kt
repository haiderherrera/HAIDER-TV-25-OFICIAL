package com.haider.tv.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val AccentBlue = Color(0xFF00C2FF)
val AccentGreen = Color(0xFF00E676)
val GlassPanel = Color(0xFF151922)
val LiveRed = Color(0xFFE53935)
val ExcursionHighlight = Color(0xFFFF6D00)
val HaiderCursorBrush = Brush.horizontalGradient(listOf(AccentBlue, AccentGreen))

val TvBackgroundBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF07090D),
        GlassPanel,
        Color(0xFF090C11)
    )
)
