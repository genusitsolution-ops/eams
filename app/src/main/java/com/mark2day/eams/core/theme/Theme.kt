package com.mark2day.eams.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * TEAL theme. The approved screens paint their own dark-teal headers and white sheets, so the
 * Material scheme is fixed to the brand palette (no wallpaper-based dynamic colour, no dark
 * variant) to keep dialogs, date pickers and text fields consistent with those screens.
 */
private val TealColorScheme = lightColorScheme(
    primary = TealBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F6FF),
    onPrimaryContainer = TealInk,
    secondary = Color(0xFF00838F),
    onSecondary = Color.White,
    tertiary = Color(0xFF1DE9B6),
    background = Color.White,
    onBackground = Color(0xFF1C1B1F),
    surface = Color.White,
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = SheetCard,
    onSurfaceVariant = TextMuted,
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun EAMSTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TealColorScheme,
        typography = Typography,
        content = content
    )
}
