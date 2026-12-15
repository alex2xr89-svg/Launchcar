package com.example

import com.example.launcher.CarEqualizerRepository
import com.example.launcher.EqualizerPreset
import com.example.launcher.LauncherSettingsState
import com.example.launcher.LocationRepository
import com.example.launcher.MapTileRepository
import com.example.launcher.OdometerDisplayMode
import com.example.launcher.WeatherRepository
import com.example.ui.CardLayoutSolver
import com.example.ui.DashboardCard
import com.example.ui.NormalizedCardLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardUnitTest {

    @Test
    fun `card layout solver keeps all 6 default cards non overlapping and blocks collisions`() {
        val availW = 1000f
        val availH = 500f
        val minW = 220f
        val minH = 140f
        val gap = 12f

        val defaultBounds = CardLayoutSolver.DEFAULT_LAYOUTS.values.map {
            CardLayoutSolver.toBoundsPx(it, availW, availH, minW, minH)
        }
        assertEquals(6, defaultBounds.size)
        assertFalse(CardLayoutSolver.hasAnyOverlap(defaultBounds, gap))

        val player = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_PLAYER, availW, availH, minW, minH)
        val odo = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_ODOMETER, availW, availH, minW, minH)
        val maps = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_MAPS, availW, availH, minW, minH)
        val eq = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_EQUALIZER, availW, availH, minW, minH)
        val weather = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_WEATHER, availW, availH, minW, minH)
        val clock = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_CLOCK, availW, availH, minW, minH)

        val movedRight = CardLayoutSolver.moveWithoutOverlap(
            moving = player,
            others = listOf(odo, maps, eq, weather, clock),
            dragDx = 200f,
            dragDy = 0f,
            availW = availW,
            availH = availH,
            minGapPx = gap
        )
        assertFalse(CardLayoutSolver.overlaps(movedRight, odo, gap))
        assertFalse(CardLayoutSolver.overlaps(movedRight, maps, gap))
        assertTrue(movedRight.right <= odo.left - gap + 0.5f)
    }

    @Test
    fun `weather repository parses open-meteo json and describes weather codes`() {
        val sampleJson = """
          {
            "latitude": 19.4326,
            "current_units": {"temperature_2m": "°C"},
            "current": {
              "temperature_2m": 26.4,
              "relative_humidity_2m": 38,
              "weather_code": 2,
              "wind_speed_10m": 14.5,
              "is_day": 1
            }
          }
        """.trimIndent()
        val parsed = WeatherRepository.parseOpenMeteoJson(sampleJson, "Ciudad de México")
        assertNotNull(parsed)
        assertEquals(26, parsed!!.tempCelsius)
        assertEquals(38, parsed.humidity)
        assertEquals(14.5f, parsed.windSpeedKmh, 0.01f)
        assertEquals("Parcialmente Nublado", parsed.condition)
        assertFalse(parsed.isNight)
        assertEquals("Ciudad de México", parsed.locationName)

        assertEquals("Despejado", WeatherRepository.getWeatherDescription(0))
        assertEquals("Lluvia", WeatherRepository.getWeatherDescription(61))
        assertEquals("Tormenta", WeatherRepository.getWeatherDescription(95))
    }

    @Test
    fun `card visibility and equalizer presets resolve cleanly`() {
        val customSettings = LauncherSettingsState(
            showPlayerCard = true,
            showMapsCard = false,
            showOdometerCard = true,
            showEqualizerCard = false,
            showClockCard = false,
            showWeatherCard = true
        )
        assertEquals(
            listOf(DashboardCard.PLAYER, DashboardCard.ODOMETER, DashboardCard.WEATHER),
            customSettings.visibleCards()
        )
        assertTrue(customSettings.isCardVisible(DashboardCard.WEATHER))
        assertFalse(customSettings.isCardVisible(DashboardCard.CLOCK))

        val bassBands = CarEqualizerRepository.computePresetBands(
            preset = EqualizerPreset.BASS,
            bandFreqsHz = CarEqualizerRepository.DEFAULT_BAND_FREQUENCIES_HZ,
            minMb = -1500,
            maxMb = 1500
        )
        assertEquals(5, bassBands.size)
        assertEquals(OdometerDisplayMode.DIGITAL, OdometerDisplayMode.fromKey("digital"))
        assertEquals(36f, LocationRepository.metersPerSecondToKmh(10f), 0.01f)
    }
}
