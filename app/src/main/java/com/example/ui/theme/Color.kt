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

val NormalCoralPalette = AccentPalette(
    primaryDark = Color(0xFFFF8A65),
    onPrimaryDark = Color(0xFF2D1008),
    primaryContainerDark = Color(0xFF471B10),
    onPrimaryContainerDark = Color(0xFFFFCFC0),
    secondaryDark = Color(0xFFFFAB91),
    onSecondaryDark = Color(0xFF2A1109),
    primaryLight = Color(0xFFC2410C),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFFE5DB),
    onPrimaryContainerLight = Color(0xFF431407),
    secondaryLight = Color(0xFFEA580C),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalIndigoPalette = AccentPalette(
    primaryDark = Color(0xFF818CF8),
    onPrimaryDark = Color(0xFF101344),
    primaryContainerDark = Color(0xFF1F2468),
    onPrimaryContainerDark = Color(0xFFC7D2FE),
    secondaryDark = Color(0xFFA5B4FC),
    onSecondaryDark = Color(0xFF161A4A),
    primaryLight = Color(0xFF4338CA),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFE0E7FF),
    onPrimaryContainerLight = Color(0xFF1E1B4B),
    secondaryLight = Color(0xFF4F46E5),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalRosePalette = AccentPalette(
    primaryDark = Color(0xFFF472B6),
    onPrimaryDark = Color(0xFF33061E),
    primaryContainerDark = Color(0xFF4C1030),
    onPrimaryContainerDark = Color(0xFFFBCFE8),
    secondaryDark = Color(0xFFF9A8D4),
    onSecondaryDark = Color(0xFF30081D),
    primaryLight = Color(0xFFBE185D),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFCE7F3),
    onPrimaryContainerLight = Color(0xFF500724),
    secondaryLight = Color(0xFFDB2777),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalLimePalette = AccentPalette(
    primaryDark = Color(0xFFA3E635),
    onPrimaryDark = Color(0xFF152400),
    primaryContainerDark = Color(0xFF233A00),
    onPrimaryContainerDark = Color(0xFFD9F99D),
    secondaryDark = Color(0xFFBEF264),
    onSecondaryDark = Color(0xFF182900),
    primaryLight = Color(0xFF4D7C0F),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFECFCCB),
    onPrimaryContainerLight = Color(0xFF1A2E05),
    secondaryLight = Color(0xFF65A30D),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalCopperPalette = AccentPalette(
    primaryDark = Color(0xFFD98A54),
    onPrimaryDark = Color(0xFF261306),
    primaryContainerDark = Color(0xFF3E210D),
    onPrimaryContainerDark = Color(0xFFF6CBB0),
    secondaryDark = Color(0xFFE5A97C),
    onSecondaryDark = Color(0xFF241205),
    primaryLight = Color(0xFF9A3412),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFDE8DA),
    onPrimaryContainerLight = Color(0xFF3B1506),
    secondaryLight = Color(0xFFB45309),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalSkyPalette = AccentPalette(
    primaryDark = Color(0xFF7DD3FC),
    onPrimaryDark = Color(0xFF002133),
    primaryContainerDark = Color(0xFF0C364D),
    onPrimaryContainerDark = Color(0xFFBAE6FD),
    secondaryDark = Color(0xFF38BDF8),
    onSecondaryDark = Color(0xFF001E2E),
    primaryLight = Color(0xFF0284C7),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFE0F2FE),
    onPrimaryContainerLight = Color(0xFF0C4A6E),
    secondaryLight = Color(0xFF0369A1),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalSlatePalette = AccentPalette(
    primaryDark = Color(0xFFCBD5E1),
    onPrimaryDark = Color(0xFF151C24),
    primaryContainerDark = Color(0xFF27323F),
    onPrimaryContainerDark = Color(0xFFE2E8F0),
    secondaryDark = Color(0xFF94A3B8),
    onSecondaryDark = Color(0xFF111820),
    primaryLight = Color(0xFF475569),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFE2E8F0),
    onPrimaryContainerLight = Color(0xFF0F172A),
    secondaryLight = Color(0xFF64748B),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NormalMintPalette = AccentPalette(
    primaryDark = Color(0xFF5EEAD4),
    onPrimaryDark = Color(0xFF00241F),
    primaryContainerDark = Color(0xFF0B3A33),
    onPrimaryContainerDark = Color(0xFF99F6E4),
    secondaryDark = Color(0xFF2DD4BF),
    onSecondaryDark = Color(0xFF001F1C),
    primaryLight = Color(0xFF0D9488),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFCCFBF1),
    onPrimaryContainerLight = Color(0xFF115E59),
    secondaryLight = Color(0xFF0F766E),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonPinkPalette = AccentPalette(
    primaryDark = Color(0xFFFF2E93),
    onPrimaryDark = Color(0xFF2B0015),
    primaryContainerDark = Color(0xFF470024),
    onPrimaryContainerDark = Color(0xFFFFA6D1),
    secondaryDark = Color(0xFF00F5FF),
    onSecondaryDark = Color(0xFF001E20),
    outlineDarkOverride = Color(0xFF731141),
    primaryLight = Color(0xFFC20063),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFCE7F3),
    onPrimaryContainerLight = Color(0xFF4A0025),
    secondaryLight = Color(0xFF008B99),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonTealPalette = AccentPalette(
    primaryDark = Color(0xFF00FFD1),
    onPrimaryDark = Color(0xFF00211B),
    primaryContainerDark = Color(0xFF003B30),
    onPrimaryContainerDark = Color(0xFF99FFED),
    secondaryDark = Color(0xFF00B8FF),
    onSecondaryDark = Color(0xFF001D2A),
    outlineDarkOverride = Color(0xFF0B6656),
    primaryLight = Color(0xFF008A71),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFCCFBF1),
    onPrimaryContainerLight = Color(0xFF003329),
    secondaryLight = Color(0xFF0070A8),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonIcePalette = AccentPalette(
    primaryDark = Color(0xFF66F0FF),
    onPrimaryDark = Color(0xFF002026),
    primaryContainerDark = Color(0xFF003842),
    onPrimaryContainerDark = Color(0xFFCCF8FF),
    secondaryDark = Color(0xFF80BFFF),
    onSecondaryDark = Color(0xFF001B33),
    outlineDarkOverride = Color(0xFF145E6E),
    primaryLight = Color(0xFF008899),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFE0F7FA),
    onPrimaryContainerLight = Color(0xFF00313A),
    secondaryLight = Color(0xFF0066CC),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonVioletPalette = AccentPalette(
    primaryDark = Color(0xFFA855FF),
    onPrimaryDark = Color(0xFF1D003D),
    primaryContainerDark = Color(0xFF33006B),
    onPrimaryContainerDark = Color(0xFFDEC2FF),
    secondaryDark = Color(0xFFFF2EF5),
    onSecondaryDark = Color(0xFF290027),
    outlineDarkOverride = Color(0xFF531496),
    primaryLight = Color(0xFF7C1FD1),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFF3E8FF),
    onPrimaryContainerLight = Color(0xFF3B0764),
    secondaryLight = Color(0xFFB500AE),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonCoralPalette = AccentPalette(
    primaryDark = Color(0xFFFF4D6D),
    onPrimaryDark = Color(0xFF2C000A),
    primaryContainerDark = Color(0xFF4A0013),
    onPrimaryContainerDark = Color(0xFFFFB8C6),
    secondaryDark = Color(0xFFFFA600),
    onSecondaryDark = Color(0xFF261700),
    outlineDarkOverride = Color(0xFF781429),
    primaryLight = Color(0xFFC9184A),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFFE5EC),
    onPrimaryContainerLight = Color(0xFF590D22),
    secondaryLight = Color(0xFFB36B00),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonAmberPalette = AccentPalette(
    primaryDark = Color(0xFFFFA600),
    onPrimaryDark = Color(0xFF291800),
    primaryContainerDark = Color(0xFF422800),
    onPrimaryContainerDark = Color(0xFFFFDB99),
    secondaryDark = Color(0xFFFFEA00),
    onSecondaryDark = Color(0xFF242000),
    outlineDarkOverride = Color(0xFF6E4400),
    primaryLight = Color(0xFFB86E00),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFFEF3C7),
    onPrimaryContainerLight = Color(0xFF452400),
    secondaryLight = Color(0xFFA16207),
    onSecondaryLight = Color(0xFFFFFFFF)
)

val NeonWhitePalette = AccentPalette(
    primaryDark = Color(0xFFE6F7FF),
    onPrimaryDark = Color(0xFF0A1921),
    primaryContainerDark = Color(0xFF1F3642),
    onPrimaryContainerDark = Color(0xFFFFFFFF),
    secondaryDark = Color(0xFF99E6FF),
    onSecondaryDark = Color(0xFF00212E),
    outlineDarkOverride = Color(0xFF547382),
    primaryLight = Color(0xFF334E5E),
    onPrimaryLight = Color(0xFFFFFFFF),
    primaryContainerLight = Color(0xFFE2F1F8),
    onPrimaryContainerLight = Color(0xFF102A38),
    secondaryLight = Color(0xFF007799),
    onSecondaryLight = Color(0xFFFFFFFF)
)
