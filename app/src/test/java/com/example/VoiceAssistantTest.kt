package com.example

import com.example.launcher.CarAudioSnapshot
import com.example.launcher.CarChatNotification
import com.example.launcher.CarEqualizerUiState
import com.example.launcher.ChatAppType
import com.example.launcher.EqualizerPreset
import com.example.launcher.LauncherSettingsState
import com.example.launcher.LauncherUiState
import com.example.launcher.LocalVoiceCommandParser
import com.example.launcher.MediaPlayerUiState
import com.example.launcher.OdometerBackgroundStyle
import com.example.launcher.OdometerDisplayMode
import com.example.launcher.OdometerUiState
import com.example.launcher.VeloVoiceAssistantRepository
import com.example.launcher.VoiceCardMapper
import com.example.launcher.VoiceCommandContextBuilder
import com.example.launcher.WakeWordMatch
import com.example.launcher.WakeWordMatcher
import com.example.launcher.WeatherData
import com.example.ui.DashboardCard
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VoiceAssistantTest {

    @Test
    fun parsePlanJsonExtractsReplyAndMultipleActions() {
        val raw = """
            {
              "reply": "Listo, activé el color verde neón y avancé a la siguiente canción.",
              "actions": [
                {"type": "set_accent", "value": "neon_green", "summary": "Color: Verde Neón"},
                {"type": "next", "value": "", "summary": "Siguiente canción"}
              ]
            }
        """.trimIndent()

        val plan = VeloVoiceAssistantRepository.parsePlanJson(raw)
        assertEquals("Listo, activé el color verde neón y avancé a la siguiente canción.", plan.reply)
        assertEquals(2, plan.actions.size)
        assertEquals("set_accent", plan.actions[0].type)
        assertEquals("neon_green", plan.actions[0].value)
        assertEquals("Color: Verde Neón", plan.actions[0].summary)
        assertEquals("next", plan.actions[1].type)
    }

    @Test
    fun parsePlanJsonHandlesInformationalReplyWithNoActions() {
        val raw = """{"reply":"Vas a 65 kilómetros por hora y hay 23 grados.","actions":[]}"""
        val plan = VeloVoiceAssistantRepository.parsePlanJson(raw)
        assertEquals("Vas a 65 kilómetros por hora y hay 23 grados.", plan.reply)
        assertTrue(plan.actions.isEmpty())
    }

    @Test
    fun voiceCardMapperMapsSpanishAndKeys() {
        assertEquals(DashboardCard.ODOMETER, VoiceCardMapper.parseCard("odómetro"))
        assertEquals(DashboardCard.EQUALIZER, VoiceCardMapper.parseCard("ecualizador"))
        assertEquals(DashboardCard.MAPS, VoiceCardMapper.parseCard("maps"))
        assertEquals(LauncherThemeMode.OLED, VoiceCardMapper.parseTheme("oled"))
        assertEquals(LauncherThemeMode.LIGHT, VoiceCardMapper.parseTheme("claro"))
        assertEquals(LauncherAccentStyle.NEON_GREEN, VoiceCardMapper.parseAccent("neon_green"))
        assertEquals(OdometerDisplayMode.TECH_GLOW, VoiceCardMapper.parseOdometerMode("tech_glow"))
        assertEquals(OdometerBackgroundStyle.WHITE, VoiceCardMapper.parseOdometerBg("white"))
        assertEquals(EqualizerPreset.ROCK, VoiceCardMapper.parseEqPreset("rock"))
    }

    @Test
    fun contextBuilderIncludesLiveTelemetryAndNotifications() {
        val state = LauncherUiState(
            clockText = "10:45",
            dateText = "Sáb, 19 dic",
            weather = WeatherData(tempCelsius = 24),
            odometer = OdometerUiState(speedKmh = 72f, tripDistanceKm = 14.5, totalDistanceKm = 320.2),
            audio = CarAudioSnapshot(volumePercent = 65, isMuted = false),
            media = MediaPlayerUiState(trackTitle = "Midnight City", trackArtist = "M83", isPlaying = true),
            equalizer = CarEqualizerUiState(isEnabled = true, presetId = "rock", bassBoostPercent = 30),
            settings = LauncherSettingsState(accentStyle = LauncherAccentStyle.NEON_GREEN),
            chatNotifications = listOf(
                CarChatNotification(
                    id = "1",
                    app = ChatAppType.WHATSAPP,
                    sender = "Ana",
                    message = "Ya llegué",
                    timestampMs = 1000L
                )
            )
        )

        val ctx = VoiceCommandContextBuilder.build(state)
        assertTrue(ctx.contains("10:45"))
        assertTrue(ctx.contains("24°C"))
        assertTrue(ctx.contains("72 km/h"))
        assertTrue(ctx.contains("Midnight City"))
        assertTrue(ctx.contains("65%"))
        assertTrue(ctx.contains("neon_green"))
        assertTrue(ctx.contains("WhatsApp: Ana: Ya llegué"))
    }

    @Test
    fun wakeWordMatcherExtractsCommandWithGreetingAndAccents() {
        assertEquals(
            WakeWordMatch.Matched("pon color verde neón"),
            WakeWordMatcher.extractCommand("Oye Nova, pon color verde neón", "Nova")
        )
        assertEquals(
            WakeWordMatch.Matched("siguiente canción"),
            WakeWordMatcher.extractCommand("Hola Jarvis siguiente canción", "jarvis")
        )
        assertEquals(
            WakeWordMatch.Matched(""),
            WakeWordMatcher.extractCommand("¿Oye Velo?", "Velo")
        )
        assertEquals(
            WakeWordMatch.NotMatched,
            WakeWordMatcher.extractCommand("pon la radio en el coche", "Nova")
        )
        assertEquals("Velo", WakeWordMatcher.sanitizeName("   "))
        assertEquals("Mi Copiloto", WakeWordMatcher.sanitizeName("  Mi   Copiloto  "))
    }

    @Test
    fun localParserHandlesOfflineCommandsAndQuestions() {
        val state = LauncherUiState(
            clockText = "08:30",
            weather = WeatherData(tempCelsius = 21),
            odometer = OdometerUiState(speedKmh = 60f, tripDistanceKm = 12.3),
            media = MediaPlayerUiState(trackTitle = "Starboy", trackArtist = "The Weeknd"),
            settings = LauncherSettingsState(assistantName = "Nova")
        )

        val multi = LocalVoiceCommandParser.parse("pon modo oscuro y color verde neón", state)
        assertEquals(2, multi?.actions?.size)
        assertEquals("set_theme", multi?.actions?.get(0)?.type)
        assertEquals("dark", multi?.actions?.get(0)?.value)
        assertEquals("set_accent", multi?.actions?.get(1)?.type)
        assertEquals("neon_green", multi?.actions?.get(1)?.value)

        val speedAnswer = LocalVoiceCommandParser.parse("¿A qué velocidad voy?", state)
        assertTrue(speedAnswer?.reply?.contains("60") == true)

        val nameAnswer = LocalVoiceCommandParser.parse("¿Cómo te llamas?", state)
        assertTrue(nameAnswer?.reply?.contains("Nova") == true)

        val maps = LocalVoiceCommandParser.parse("llévame a gasolinera", state)
        assertEquals("search_maps", maps?.actions?.firstOrNull()?.type)

        val unknown = LocalVoiceCommandParser.parse("cuéntame un chiste sobre gatos", state)
        assertEquals(null, unknown)
    }
}
