package com.example

import com.example.launcher.CarChatNotification
import com.example.launcher.CarEqualizerRepository
import com.example.launcher.CarMediaRepository
import com.example.launcher.ChatAppType
import com.example.launcher.CompanionDeviceRole
import com.example.launcher.EqualizerPreset
import com.example.launcher.GpsSourceMode
import com.example.launcher.LauncherSettingsState
import com.example.launcher.LocationRepository
import com.example.launcher.LyricLine
import com.example.launcher.LyricsRepository
import com.example.launcher.MapTileRepository
import com.example.launcher.MapTileStyle
import com.example.launcher.OdometerDisplayMode
import com.example.launcher.VeloLinkPacket
import com.example.launcher.VeloLinkProtocol
import com.example.launcher.VeloNotificationBridge
import com.example.launcher.WeatherRepository
import com.example.ui.CardLayoutSolver
import com.example.ui.DashboardCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun `velo link protocol encodes and decodes media gps chat and command packets`() {
        val media = VeloLinkPacket.MediaUpdate(
            title = "Música \"En Vivo\" \\ Acústica",
            artist = "Banda Demo",
            album = "Gira\n2026",
            positionMs = 45_000L,
            durationMs = 210_000L,
            isPlaying = true,
            playbackSpeed = 1.0f,
            sourceApp = "Bluetooth Audio",
            artBase64 = "AQID"
        )
        val decodedMedia = VeloLinkProtocol.decode(VeloLinkProtocol.encode(media)) as? VeloLinkPacket.MediaUpdate
        assertNotNull(decodedMedia)
        assertEquals(media.title, decodedMedia!!.title)
        assertEquals(media.artist, decodedMedia.artist)
        assertEquals(media.album, decodedMedia.album)
        assertEquals(45_000L, decodedMedia.positionMs)
        assertEquals(210_000L, decodedMedia.durationMs)
        assertTrue(decodedMedia.isPlaying)
        assertEquals("AQID", decodedMedia.artBase64)

        val gps = VeloLinkPacket.GpsUpdate(
            latitude = 19.432608,
            longitude = -99.133209,
            speedKmh = 72.5f,
            accuracyMeters = 6,
            timestampMs = 1_700_000_000_000L
        )
        val decodedGps = VeloLinkProtocol.decode(VeloLinkProtocol.encode(gps)) as? VeloLinkPacket.GpsUpdate
        assertNotNull(decodedGps)
        assertEquals(19.432608, decodedGps!!.latitude, 0.00001)
        assertEquals(-99.133209, decodedGps.longitude, 0.00001)
        assertEquals(72.5f, decodedGps.speedKmh, 0.1f)
        assertEquals(6, decodedGps.accuracyMeters)

        val chat = VeloLinkPacket.ChatNotification(
            id = "wa-1",
            app = ChatAppType.MESSENGER,
            sender = "Ana López",
            message = "¿Ya vas llegando?",
            timestampMs = 123456L
        )
        val decodedChat = VeloLinkProtocol.decode(VeloLinkProtocol.encode(chat)) as? VeloLinkPacket.ChatNotification
        assertNotNull(decodedChat)
        assertEquals(ChatAppType.MESSENGER, decodedChat!!.app)
        assertEquals("Ana López", decodedChat.sender)
        assertEquals("¿Ya vas llegando?", decodedChat.message)

        val cmd = VeloLinkPacket.RemoteCommand(action = VeloLinkProtocol.ACTION_SEEK, valueMs = 95_000L)
        val decodedCmd = VeloLinkProtocol.decode(VeloLinkProtocol.encode(cmd)) as? VeloLinkPacket.RemoteCommand
        assertNotNull(decodedCmd)
        assertEquals(VeloLinkProtocol.ACTION_SEEK, decodedCmd!!.action)
        assertEquals(95_000L, decodedCmd.valueMs)

        assertNull(VeloLinkProtocol.decode("not json"))
        assertNull(VeloLinkProtocol.decode("{\"t\":\"gps\",\"lat\":199.0,\"lon\":0.0}"))
    }

    @Test
    fun `notification bridge filters noise deduplicates and enforces 12 item ram cap`() {
        VeloNotificationBridge.clearAll()
        assertEquals(ChatAppType.WHATSAPP, ChatAppType.fromPackage("com.whatsapp"))
        assertEquals(ChatAppType.WHATSAPP, ChatAppType.fromPackage("com.whatsapp.w4b"))
        assertEquals(ChatAppType.MESSENGER, ChatAppType.fromPackage("com.facebook.orca"))
        assertNull(ChatAppType.fromPackage("com.android.systemui"))

        assertFalse(VeloNotificationBridge.shouldAcceptMessage("WhatsApp", "Buscando mensajes...", false))
        assertFalse(VeloNotificationBridge.shouldAcceptMessage("Ana", "Hola", true))
        assertTrue(VeloNotificationBridge.shouldAcceptMessage("Ana", "Nos vemos a las 8", false))

        // Duplicate within 3s should be suppressed
        VeloNotificationBridge.pushFromPhoneBridge(
            CarChatNotification("n1", ChatAppType.WHATSAPP, "Carlos", "En camino", 10_000L)
        )
        VeloNotificationBridge.pushFromPhoneBridge(
            CarChatNotification("n2", ChatAppType.WHATSAPP, "Carlos", "En camino", 11_000L)
        )
        assertEquals(1, VeloNotificationBridge.notifications.value.size)

        // Bounded RAM cap of 12 notifications
        for (idx in 1..15) {
            VeloNotificationBridge.pushFromPhoneBridge(
                CarChatNotification("msg_$idx", ChatAppType.MESSENGER, "Contacto $idx", "Mensaje $idx", 20_000L + idx * 4_000L)
            )
        }
        assertEquals(12, VeloNotificationBridge.notifications.value.size)
        assertEquals("msg_15", VeloNotificationBridge.notifications.value.first().id)
        VeloNotificationBridge.clearAll()
    }

    @Test
    fun `bluetooth media helpers and companion modes resolve cleanly`() {
        assertEquals("03:45", CarMediaRepository.formatDurationMs(225_000L))
        assertEquals("1:02:05", CarMediaRepository.formatDurationMs(3_725_000L))
        assertTrue(CarMediaRepository.isBluetoothAvrcpPackage("com.android.bluetooth"))
        assertTrue(CarMediaRepository.isBluetoothAvrcpPackage("com.google.android.bluetooth"))
        assertFalse(CarMediaRepository.isBluetoothAvrcpPackage("com.spotify.music"))

        assertEquals(CompanionDeviceRole.PHONE_TRANSMITTER, CompanionDeviceRole.fromKey("phone_transmitter"))
        assertEquals(CompanionDeviceRole.CAR_RECEIVER, CompanionDeviceRole.fromKey("unknown"))
        assertEquals(GpsSourceMode.PHONE_ONLY, GpsSourceMode.fromKey("phone_only"))
        assertEquals(GpsSourceMode.PHONE_PRIORITY, GpsSourceMode.fromKey(null))
    }

    @Test
    fun `map tile urls use keyless openstreetmap and arcgis providers`() {
        val darkUrl = MapTileRepository.buildTileUrl(MapTileStyle.STREET_DARK, 14, 3678, 7291)
        val lightUrl = MapTileRepository.buildTileUrl(MapTileStyle.STREET_LIGHT, 14, 3678, 7291)
        val satUrl = MapTileRepository.buildTileUrl(MapTileStyle.SATELLITE, 14, 3678, 7291)
        val fallbackUrl = MapTileRepository.buildFallbackTileUrl(MapTileStyle.STREET_DARK, 14, 3678, 7291)

        assertTrue(darkUrl.contains("tile.openstreetmap.org"))
        assertTrue(lightUrl.contains("tile.openstreetmap.org"))
        assertTrue(satUrl.contains("arcgisonline.com"))
        assertNotNull(fallbackUrl)
        assertTrue(fallbackUrl!!.contains("arcgisonline.com"))
        assertFalse(darkUrl.contains("cartocdn"))
        assertFalse(lightUrl.contains("cartocdn"))
    }

    @Test
    fun `osrm route json parser extracts points distance and duration cleanly`() {
        val sampleOsrm = """
            {"code":"Ok","routes":[{"legs":[{"steps":[],"summary":"","duration":523.4,"distance":4561.6}],"duration":523.4,"distance":4561.6,"geometry":{"coordinates":[[-99.133292,19.432001],[-99.140712,19.436113],[-99.167700,19.427000]],"type":"LineString"}}]}
        """.trimIndent()
        val parsed = MapTileRepository.parseOsrmRouteJson(sampleOsrm)
        assertNotNull(parsed)
        assertEquals(3, parsed!!.points.size)
        assertEquals(19.432001, parsed.points[0].first, 0.00001)
        assertEquals(-99.133292, parsed.points[0].second, 0.00001)
        assertEquals(19.427000, parsed.points[2].first, 0.00001)
        assertEquals(4561.6, parsed.distanceMeters, 0.1)
        assertEquals(523.4, parsed.durationSeconds, 0.1)

        assertEquals("4.6 km · 8 min", MapTileRepository.formatRouteSummary(4561.6, 523.4))
        assertEquals("650 m · 2 min", MapTileRepository.formatRouteSummary(650.0, 125.0))
        assertEquals("85.2 km · 1 h 15 min", MapTileRepository.formatRouteSummary(85_200.0, 4500.0))

        assertNull(MapTileRepository.parseOsrmRouteJson("""{"code":"NoRoute","routes":[]}"""))
    }

    @Test
    fun `card drag moves freely across cards and only accepts drop in free space`() {
        val availW = 1000f
        val availH = 500f
        val minW = 220f
        val minH = 140f
        val gap = 12f

        val player = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_PLAYER, availW, availH, minW, minH)
        val odo = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_ODOMETER, availW, availH, minW, minH)
        val eq = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_EQUALIZER, availW, availH, minW, minH)
        val weather = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_WEATHER, availW, availH, minW, minH)
        // Notice top-right (MAPS slot) is free!
        val others = listOf(odo, eq, weather)

        // Dragging right by 350px crosses over the odometer (which starts around x=340)
        val overOdo = CardLayoutSolver.moveFreelyInBounds(player, dragDx = 350f, dragDy = 0f, availW = availW, availH = availH)
        assertEquals(350f, overOdo.left, 0.5f)
        // Dropping directly on top of the odometer is blocked -> null (caller reverts to origin)
        assertNull(CardLayoutSolver.findValidDropNear(overOdo, others, availW, availH, gap))

        // Continuing across into the empty top-right slot succeeds and stays there
        val intoEmptyTopRight = CardLayoutSolver.moveFreelyInBounds(overOdo, dragDx = 330f, dragDy = 0f, availW = availW, availH = availH)
        val validDrop = CardLayoutSolver.findValidDropNear(intoEmptyTopRight, others, availW, availH, gap)
        assertNotNull(validDrop)
        assertTrue(validDrop!!.left >= 670f)
    }

    @Test
    fun `lyrics single line resolver selects active line for synced and plain tracks`() {
        assertEquals(-1, LyricsRepository.resolveSingleLineIndex(emptyList(), isSynced = true, positionMs = 0L, durationMs = 10_000L))

        val syncedLines = listOf(
            LyricLine(timestampMs = 5_000L, text = "Primera linea"),
            LyricLine(timestampMs = 12_000L, text = "Segunda linea"),
            LyricLine(timestampMs = 20_000L, text = "Tercera linea")
        )
        // Before first timestamp, fallback cleanly to line 0
        assertEquals(0, LyricsRepository.resolveSingleLineIndex(syncedLines, isSynced = true, positionMs = 1_000L, durationMs = 30_000L))
        assertEquals(1, LyricsRepository.resolveSingleLineIndex(syncedLines, isSynced = true, positionMs = 13_000L, durationMs = 30_000L))
        assertEquals(2, LyricsRepository.resolveSingleLineIndex(syncedLines, isSynced = true, positionMs = 25_000L, durationMs = 30_000L))

        val plainLines = listOf(
            LyricLine(null, "A"),
            LyricLine(null, "B"),
            LyricLine(null, "C"),
            LyricLine(null, "D"),
            LyricLine(null, "E")
        )
        assertEquals(0, LyricsRepository.resolveSingleLineIndex(plainLines, isSynced = false, positionMs = 0L, durationMs = 100_000L))
        assertEquals(2, LyricsRepository.resolveSingleLineIndex(plainLines, isSynced = false, positionMs = 50_000L, durationMs = 100_000L))
        assertEquals(4, LyricsRepository.resolveSingleLineIndex(plainLines, isSynced = false, positionMs = 100_000L, durationMs = 100_000L))
        assertEquals(3, LyricsRepository.resolveSingleLineIndex(plainLines, isSynced = false, positionMs = 0L, durationMs = 0L, fallbackStepIndex = 3))
    }

    @Test
    fun `google maps api key guard and geocoding directions parsers work cleanly`() {
        assertFalse(MapTileRepository.isGoogleMapsApiKeyConfigured(""))
        assertFalse(MapTileRepository.isGoogleMapsApiKeyConfigured("MY_MAPS_API_KEY"))
        assertFalse(MapTileRepository.isGoogleMapsApiKeyConfigured("YOUR_API_KEY_HERE"))
        assertTrue(MapTileRepository.isGoogleMapsApiKeyConfigured("AIzaSyDemoKey1234567890"))

        val geocodeJson = """
            {
              "results": [{
                "formatted_address": "Zócalo, Centro Histórico, Ciudad de México, Mexico",
                "geometry": {
                  "bounds": {"northeast": {"lat": 19.44, "lng": -99.12}},
                  "location": {"lat": 19.4326077, "lng": -99.133208}
                }
              }],
              "status": "OK"
            }
        """.trimIndent()
        val place = MapTileRepository.parseGoogleGeocodingJson(geocodeJson)
        assertNotNull(place)
        assertEquals("Zócalo", place!!.displayName)
        assertEquals(19.4326077, place.latitude, 0.00001)
        assertEquals(-99.133208, place.longitude, 0.00001)
        assertNull(MapTileRepository.parseGoogleGeocodingJson("""{"status":"REQUEST_DENIED"}"""))

        // Standard Google sample polyline "_p~iF~ps|U_ulLnnqC_mqNvxq`@" -> (38.5,-120.2), (40.7,-120.95), (43.252,-126.453)
        val decoded = MapTileRepository.decodeGooglePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, decoded.size)
        assertEquals(38.5, decoded[0].first, 0.001)
        assertEquals(-120.2, decoded[0].second, 0.001)
        assertEquals(43.252, decoded[2].first, 0.001)
        assertEquals(-126.453, decoded[2].second, 0.001)

        val directionsJson = """
            {
              "routes": [{
                "legs": [{
                  "distance": {"text": "4.8 km", "value": 4820},
                  "duration": {"text": "9 min", "value": 540}
                }],
                "overview_polyline": {"points": "_p~iF~ps|U_ulLnnqC_mqNvxq`@"}
              }],
              "status": "OK"
            }
        """.trimIndent()
        val route = MapTileRepository.parseGoogleDirectionsJson(directionsJson)
        assertNotNull(route)
        assertEquals(3, route!!.points.size)
        assertEquals(4820.0, route.distanceMeters, 0.1)
        assertEquals(540.0, route.durationSeconds, 0.1)
        assertNull(MapTileRepository.parseGoogleDirectionsJson("""{"routes":[],"status":"ZERO_RESULTS"}"""))
    }
}
