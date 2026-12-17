package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class LauncherThemeMode(val storageKey: String) {
    OLED("oled"),
    DARK("dark"),
    LIGHT("light");

    companion object {
        fun fromKey(key: String?): LauncherThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: OLED
    }
}

enum class LauncherAccentStyle(
    val storageKey: String,
    val isNeon: Boolean,
    val previewColor: Color,
    val palette: AccentPalette
) {
    NORMAL_TEAL("normal_teal", false, Color(0xFF2DD4BF), NormalTealPalette),
    NORMAL_BLUE("normal_blue", false, Color(0xFF38BDF8), NormalBluePalette),
    NORMAL_AMBER("normal_amber", false, Color(0xFFF59E0B), NormalAmberPalette),
    NORMAL_EMERALD("normal_emerald", false, Color(0xFF34D399), NormalEmeraldPalette),
    NEON_CYAN("neon_cyan", true, Color(0xFF00F5FF), NeonCyanPalette),
    NEON_LIME("neon_lime", true, Color(0xFFB8FF00), NeonLimePalette),
    NEON_MAGENTA("neon_magenta", true, Color(0xFFFF2EF5), NeonMagentaPalette),
    NEON_ORANGE("neon_orange", true, Color(0xFFFF6B00), NeonOrangePalette);

    companion object {
        fun fromKey(key: String?): LauncherAccentStyle =
            entries.firstOrNull { it.storageKey == key } ?: NORMAL_TEAL
    }
}

private val VeloShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun VeloLauncherTheme(
    themeMode: LauncherThemeMode = LauncherThemeMode.OLED,
    accentStyle: LauncherAccentStyle = LauncherAccentStyle.NORMAL_TEAL,
    content: @Composable () -> Unit
) {
    val palette = accentStyle.palette
    val colorScheme = when (themeMode) {
        LauncherThemeMode.OLED -> darkColorScheme(
            primary = palette.primaryDark,
            onPrimary = palette.onPrimaryDark,
            primaryContainer = palette.primaryContainerDark,
            onPrimaryContainer = palette.onPrimaryContainerDark,
            secondary = palette.secondaryDark,
            onSecondary = palette.onSecondaryDark,
            background = OledBackground,
            onBackground = OledOnBackground,
            surface = OledSurface,
            onSurface = OledOnSurface,
            surfaceVariant = OledSurfaceVariant,
            onSurfaceVariant = OledOnSurfaceVariant,
            outline = palette.outlineDarkOverride ?: OledOutline,
            error = StatusDanger
        )
        LauncherThemeMode.DARK -> darkColorScheme(
            primary = palette.primaryDark,
            onPrimary = palette.onPrimaryDark,
            primaryContainer = palette.primaryContainerDark,
            onPrimaryContainer = palette.onPrimaryContainerDark,
            secondary = palette.secondaryDark,
            onSecondary = palette.onSecondaryDark,
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = palette.outlineDarkOverride ?: DarkOutline,
            error = StatusDanger
        )
        LauncherThemeMode.LIGHT -> lightColorScheme(
            primary = palette.primaryLight,
            onPrimary = palette.onPrimaryLight,
            primaryContainer = palette.primaryContainerLight,
            onPrimaryContainer = palette.onPrimaryContainerLight,
            secondary = palette.secondaryLight,
            onSecondary = palette.onSecondaryLight,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutline,
            error = StatusDanger
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VeloTypography,
        shapes = VeloShapes,
        content = content
    )
}

fun effectiveCardSurfaceColor(
    baseColor: Color,
    cardOpacity: Float,
    isMaximized: Boolean = false
): Color {
    val safeOpacity = cardOpacity.coerceIn(0f, 1f)
    val appliedAlpha = if (isMaximized) maxOf(safeOpacity, 0.88f) else safeOpacity
    return baseColor.copy(alpha = appliedAlpha)
}

fun effectiveInnerSurfaceColor(
    baseColor: Color,
    cardOpacity: Float,
    minAlpha: Float = 0.14f
): Color {
    val safeOpacity = cardOpacity.coerceIn(0f, 1f)
    val safeMin = minAlpha.coerceIn(0f, 1f)
    val scaled = (safeMin + (1f - safeMin) * safeOpacity).coerceIn(safeMin, 1f)
    return baseColor.copy(alpha = baseColor.alpha * scaled)
}
