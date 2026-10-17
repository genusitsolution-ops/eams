package com.mark2day.eams.core.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val DarkBgGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF030D16), Color(0xFF071E2D), Color(0xFF0A2B3D))
)

val CyanGradientButton = Brush.horizontalGradient(
    colors = listOf(Color(0xFF00B0FF), Color(0xFF00E5FF), Color(0xFF1DE9B6))
)

/** Teal background of the signed-in screens (dashboard tabs and sub-screens). */
val DashboardBgGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF003447), Color(0xFF00465A), Color(0xFF062B3D))
)

val DisabledButtonBrush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF7FA3AE), Color(0xFF8FB3BD))
)
