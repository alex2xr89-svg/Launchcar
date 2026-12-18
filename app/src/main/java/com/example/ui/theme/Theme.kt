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
    NORMAL_CRIMSON("normal_crimson", false, Color(0xFFFB7185), NormalCrimsonPalette),
    NORMAL_VIOLET("normal_violet", false, Color(0xFFA78BFA), NormalVioletPalette),
    NORMAL_GOLD("normal_gold", false, Color(0xFFFACC15), NormalGoldPalette),
    NORMAL_ICE("normal_ice", false, Color(0xFF67E8F9), NormalIcePalette),
    NEON_CYAN("neon_cyan", true, Color(0xFF00F5FF), NeonCyanPalette),
    NEON_LIME("neon_lime", true, Color(0xFFB8FF00), NeonLimePalette),
    NEON_MAGENTA("neon_magenta", true, Color(0xFFFF2EF5), NeonMagentaPalette),
    NEON_ORANGE("neon_orange", true, Color(0xFFFF6B00), NeonOrangePalette),
    NEON_PURPLE("neon_purple", true, Color(0xFFBF00FF), NeonPurplePalette),
    NEON_RED("neon_red", true, Color(0xFFFF1E56), NeonRedPalette),
    NEON_BLUE("neon_blue", true, Color(0xFF00A3FF), NeonBluePalette),
    NEON_GOLD("neon_gold", true, Color(0xFFFFD500), NeonGoldPalette),
    NEON_GREEN("neon_green", true, Color(0xFF00FF66), NeonGreenPalette);

    companion object {
        fun fromKey(key: String?): LauncherAccentStyle =
            entries.firstOrNull { it.storageKey == key } ?: NORMAL_TEAL
    }
}

enum class LauncherBackgroundStyle(val storageKey: String) {
    THEME_GLOW("theme_glow"),
    MIDNIGHT_CIRCUIT("midnight_circuit"),
    CARBON_AMBER("carbon_amber"),
    AURORA_DRIVE("aurora_drive"),
    MINIMAL_HORIZON("minimal_horizon"),
    CYBER_GRID("cyber_grid"),
    CARBON_MESH("carbon_mesh"),
    CUSTOM_PHOTO("custom_photo");

    companion object {
        fun fromKey(key: String?): LauncherBackgroundStyle =
            entries.firstOrNull { it.storageKey == key } ?: THEME_GLOW
    }
}

enum class MusicVisualizerStyle(val storageKey: String) {
    BARS("bars"),
    WAVE("wave"),
    MIRROR("mirror"),
    LED_DOTS("led_dots"),
    PULSE_RING("pulse_ring");

    companion object {
        fun fromKey(key: String?): MusicVisualizerStyle =
            entries.firstOrNull { it.storageKey == key } ?: BARS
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
