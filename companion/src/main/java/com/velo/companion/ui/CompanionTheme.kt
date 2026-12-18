package com.velo.companion.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CompanionColorScheme = darkColorScheme(
    primary = Color(0xFF00FF66),
    onPrimary = Color(0xFF00240E),
    primaryContainer = Color(0xFF0B3B22),
    onPrimaryContainer = Color(0xFF9BFFBF),
    secondary = Color(0xFF00E5FF),
    onSecondary = Color(0xFF00222A),
    secondaryContainer = Color(0xFF0A323F),
    onSecondaryContainer = Color(0xFFA7F4FF),
    background = Color(0xFF080E17),
    onBackground = Color(0xFFEAF3FF),
    surface = Color(0xFF101926),
    onSurface = Color(0xFFEAF3FF),
    surfaceVariant = Color(0xFF182436),
    onSurfaceVariant = Color(0xFF97ABC2),
    outline = Color(0xFF283A52),
    error = Color(0xFFFF5C72),
    onError = Color(0xFF33000B)
)

@Composable
fun CompanionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CompanionColorScheme,
        content = content
    )
}
