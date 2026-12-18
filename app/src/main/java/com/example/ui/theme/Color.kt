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

val NormalCrimsonPalette = AccentPalette(
    primaryDark = Color(0xFFFB7185),
    onPrimaryDark = Color(0xFF330510),
    primaryContainerDark = Color(0xFF4C0D1B),
    onPrimaryContainerDark = Color(0xFFFFCCD5),
    secondaryDark = Color(0xFFFDA4AF),
    onSecondaryDark = Color(0xFF330812),
    primaryLight = Color(0xFFBE123C),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFFE4E6),
    onPrimaryContainerLight = Color(0xFF4C0519),
    secondaryLight = Color(0xFFE11D48),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalVioletPalette = AccentPalette(
    primaryDark = Color(0xFFA78BFA),
    onPrimaryDark = Color(0xFF1D0D4A),
    primaryContainerDark = Color(0xFF2E1A6B),
    onPrimaryContainerDark = Color(0xFFDDD6FE),
    secondaryDark = Color(0xFFC084FC),
    onSecondaryDark = Color(0xFF250B47),
    primaryLight = Color(0xFF6D28D9),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFEDE9FE),
    onPrimaryContainerLight = Color(0xFF2E1065),
    secondaryLight = Color(0xFF7E22CE),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalGoldPalette = AccentPalette(
    primaryDark = Color(0xFFFACC15),
    onPrimaryDark = Color(0xFF292000),
    primaryContainerDark = Color(0xFF3F3100),
    onPrimaryContainerDark = Color(0xFFFEF08A),
    secondaryDark = Color(0xFFF59E0B),
    onSecondaryDark = Color(0xFF281600),
    primaryLight = Color(0xFFA16207),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFEF9C3),
    onPrimaryContainerLight = Color(0xFF422006),
    secondaryLight = Color(0xFFB45309),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalIcePalette = AccentPalette(
    primaryDark = Color(0xFF67E8F9),
    onPrimaryDark = Color(0xFF002329),
    primaryContainerDark = Color(0xFF0B3840),
    onPrimaryContainerDark = Color(0xFFCFFAFE),
    secondaryDark = Color(0xFF7DD3FC),
    onSecondaryDark = Color(0xFF002133),
    primaryLight = Color(0xFF0E7490),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFCFFAFE),
    onPrimaryContainerLight = Color(0xFF083344),
    secondaryLight = Color(0xFF0284C7),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonPurplePalette = AccentPalette(
    primaryDark = Color(0xFFBF00FF),
    onPrimaryDark = Color(0xFF21002E),
    primaryContainerDark = Color(0xFF3A0052),
    onPrimaryContainerDark = Color(0xFFE9A8FF),
    secondaryDark = Color(0xFF00F5FF),
    onSecondaryDark = Color(0xFF001E20),
    outlineDarkOverride = Color(0xFF5D117D),
    primaryLight = Color(0xFF8600B3),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFF3E8FF),
    onPrimaryContainerLight = Color(0xFF3B0764),
    secondaryLight = Color(0xFF008B99),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonRedPalette = AccentPalette(
    primaryDark = Color(0xFFFF1E56),
    onPrimaryDark = Color(0xFF2E000C),
    primaryContainerDark = Color(0xFF4D0015),
    onPrimaryContainerDark = Color(0xFFFFA6BD),
    secondaryDark = Color(0xFFFFAC41),
    onSecondaryDark = Color(0xFF291700),
    outlineDarkOverride = Color(0xFF73112B),
    primaryLight = Color(0xFFC8003B),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFFE4EB),
    onPrimaryContainerLight = Color(0xFF4A0013),
    secondaryLight = Color(0xFFC25E00),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonBluePalette = AccentPalette(
    primaryDark = Color(0xFF00A3FF),
    onPrimaryDark = Color(0xFF001B2E),
    primaryContainerDark = Color(0xFF002F4F),
    onPrimaryContainerDark = Color(0xFF99DAFF),
    secondaryDark = Color(0xFF00FFCC),
    onSecondaryDark = Color(0xFF00241C),
    outlineDarkOverride = Color(0xFF0B4E78),
    primaryLight = Color(0xFF0070C0),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFE0F2FE),
    onPrimaryContainerLight = Color(0xFF002E4D),
    secondaryLight = Color(0xFF008B70),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonGoldPalette = AccentPalette(
    primaryDark = Color(0xFFFFD500),
    onPrimaryDark = Color(0xFF261F00),
    primaryContainerDark = Color(0xFF403400),
    onPrimaryContainerDark = Color(0xFFFFF099),
    secondaryDark = Color(0xFF00F5FF),
    onSecondaryDark = Color(0xFF001E20),
    outlineDarkOverride = Color(0xFF6B5800),
    primaryLight = Color(0xFFB38B00),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFEF9C3),
    onPrimaryContainerLight = Color(0xFF3D3000),
    secondaryLight = Color(0xFF008B99),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonGreenPalette = AccentPalette(
    primaryDark = Color(0xFF00FF66),
    onPrimaryDark = Color(0xFF00210D),
    primaryContainerDark = Color(0xFF003B18),
    onPrimaryContainerDark = Color(0xFF99FFC0),
    secondaryDark = Color(0xFF00F5FF),
    onSecondaryDark = Color(0xFF001E20),
    outlineDarkOverride = Color(0xFF0B662E),
    primaryLight = Color(0xFF00993D),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFDCFCE7),
    onPrimaryContainerLight = Color(0xFF003314),
    secondaryLight = Color(0xFF008B99),
    onSecondaryLight = Color(0xFFFFFFFF)
)


