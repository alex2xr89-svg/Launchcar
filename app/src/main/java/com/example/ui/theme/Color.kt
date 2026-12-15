package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Base Surface / Background Tokens
val OledBackground = Color(0xFF000000)
val OledSurface = Color(0xFF090C0E)
val OledSurfaceVariant = Color(0xFF11161A)
val OledOnBackground = Color(0xFFF4F7F8)
val OledOnSurface = Color(0xFFE6ECEF)
val OledOnSurfaceVariant = Color(0xFF8D99A4)
val OledOutline = Color(0xFF1E262C)

val DarkBackground = Color(0xFF0F1419)
val DarkSurface = Color(0xFF161D24)
val DarkSurfaceVariant = Color(0xFF1F2832)
val DarkOnBackground = Color(0xFFF1F5F9)
val DarkOnSurface = Color(0xFFE2E8F0)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF2B3643)

val LightBackground = Color(0xFFF6F7F4)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEAECE7)
val LightOnBackground = Color(0xFF11181C)
val LightOnSurface = Color(0xFF182026)
val LightOnSurfaceVariant = Color(0xFF5C6770)
val LightOutline = Color(0xFFD5DBD4)

val StatusDanger = Color(0xFFEF4444)

// Accent Tokens
data class AccentPalette(
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val secondaryDark: Color,
    val onSecondaryDark: Color,
    val outlineDarkOverride: Color? = null,
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val secondaryLight: Color,
    val onSecondaryLight: Color
)

val NormalTealPalette = AccentPalette(
    primaryDark = Color(0xFF2DD4BF),
    onPrimaryDark = Color(0xFF001F1C),
    primaryContainerDark = Color(0xFF0D2C28),
    onPrimaryContainerDark = Color(0xFF7AF2E2),
    secondaryDark = Color(0xFFA3E635),
    onSecondaryDark = Color(0xFF142100),
    primaryLight = Color(0xFF0F766E),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFCCFBF1),
    onPrimaryContainerLight = Color(0xFF083A35),
    secondaryLight = Color(0xFF4D7C0F),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalBluePalette = AccentPalette(
    primaryDark = Color(0xFF38BDF8),
    onPrimaryDark = Color(0xFF001E2E),
    primaryContainerDark = Color(0xFF0C2D42),
    onPrimaryContainerDark = Color(0xFF9EE4FF),
    secondaryDark = Color(0xFF60A5FA),
    onSecondaryDark = Color(0xFF001A3D),
    primaryLight = Color(0xFF0369A1),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFE0F2FE),
    onPrimaryContainerLight = Color(0xFF07314D),
    secondaryLight = Color(0xFF2563EB),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalAmberPalette = AccentPalette(
    primaryDark = Color(0xFFF59E0B),
    onPrimaryDark = Color(0xFF261600),
    primaryContainerDark = Color(0xFF382200),
    onPrimaryContainerDark = Color(0xFFFDE68A),
    secondaryDark = Color(0xFFFB923C),
    onSecondaryDark = Color(0xFF2A1100),
    primaryLight = Color(0xFFB45309),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFEF3C7),
    onPrimaryContainerLight = Color(0xFF451A03),
    secondaryLight = Color(0xFFC2410C),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalEmeraldPalette = AccentPalette(
    primaryDark = Color(0xFF34D399),
    onPrimaryDark = Color(0xFF002115),
    primaryContainerDark = Color(0xFF0A2E21),
    onPrimaryContainerDark = Color(0xFF9BF6D1),
    secondaryDark = Color(0xFFA3E635),
    onSecondaryDark = Color(0xFF142100),
    primaryLight = Color(0xFF047857),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFD1FAE5),
    onPrimaryContainerLight = Color(0xFF022C22),
    secondaryLight = Color(0xFF4D7C0F),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonCyanPalette = AccentPalette(
    primaryDark = Color(0xFF00F5FF),
    onPrimaryDark = Color(0xFF001A1C),
    primaryContainerDark = Color(0xFF00383C),
    onPrimaryContainerDark = Color(0xFF9DFBFF),
    secondaryDark = Color(0xFF00FF87),
    onSecondaryDark = Color(0xFF002110),
    outlineDarkOverride = Color(0xFF0B585E),
    primaryLight = Color(0xFF0099A8),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFCFFAFE),
    onPrimaryContainerLight = Color(0xFF00363D),
    secondaryLight = Color(0xFF00A859),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonLimePalette = AccentPalette(
    primaryDark = Color(0xFFB8FF00),
    onPrimaryDark = Color(0xFF172100),
    primaryContainerDark = Color(0xFF273800),
    onPrimaryContainerDark = Color(0xFFE4FF8F),
    secondaryDark = Color(0xFF00F5FF),
    onSecondaryDark = Color(0xFF001E20),
    outlineDarkOverride = Color(0xFF456100),
    primaryLight = Color(0xFF5C8A00),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFECFCCB),
    onPrimaryContainerLight = Color(0xFF203300),
    secondaryLight = Color(0xFF008B99),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonMagentaPalette = AccentPalette(
    primaryDark = Color(0xFFFF2EF5),
    onPrimaryDark = Color(0xFF290027),
    primaryContainerDark = Color(0xFF40003C),
    onPrimaryContainerDark = Color(0xFFFFA8FC),
    secondaryDark = Color(0xFF00F5FF),
    onSecondaryDark = Color(0xFF001E20),
    outlineDarkOverride = Color(0xFF6B1467),
    primaryLight = Color(0xFFC000B8),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFCE7F3),
    onPrimaryContainerLight = Color(0xFF4A044E),
    secondaryLight = Color(0xFF008B99),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonOrangePalette = AccentPalette(
    primaryDark = Color(0xFFFF6B00),
    onPrimaryDark = Color(0xFF291000),
    primaryContainerDark = Color(0xFF401B00),
    onPrimaryContainerDark = Color(0xFFFFBC85),
    secondaryDark = Color(0xFFFFEA00),
    onSecondaryDark = Color(0xFF242000),
    outlineDarkOverride = Color(0xFF6B3100),
    primaryLight = Color(0xFFD94E00),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFFEDD5),
    onPrimaryContainerLight = Color(0xFF431407),
    secondaryLight = Color(0xFFA16207),
    onSecondaryLight = Color(0xFFFFFFFF)
)
