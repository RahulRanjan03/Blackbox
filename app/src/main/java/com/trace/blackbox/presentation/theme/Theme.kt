package com.trace.blackbox.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = CyberBlack,
    secondary = ElectricBlue,
    onSecondary = TextPrimary,
    tertiary = CyberAmber,
    background = CyberBlack,
    onBackground = TextPrimary,
    surface = CyberNavyDark,
    onSurface = TextPrimary,
    surfaceVariant = CyberNavySurface,
    onSurfaceVariant = TextSecondary,
    error = CyberCrimson,
    onError = TextPrimary,
    outline = CyberBorder
)

@Composable
fun TraceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}

