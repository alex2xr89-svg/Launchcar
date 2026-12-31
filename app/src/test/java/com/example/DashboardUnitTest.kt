package com.example

import com.example.launcher.AndroidAutoLaunchMode
import com.example.launcher.AndroidAutoRepository
import com.example.launcher.AppEntry
import com.example.launcher.AppUpdateInfo
import com.example.launcher.AppUpdateRepository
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
import com.example.launcher.LyricsTranslationRepository
import com.example.launcher.MapTileRepository
import com.example.launcher.OdometerBackgroundStyle
import com.example.launcher.OdometerDisplayMode
import com.example.launcher.PhotoRepository
import com.example.launcher.VeloLinkPacket
import com.example.launcher.VeloLinkProtocol
import com.example.launcher.VeloNotificationBridge
import com.example.launcher.WeatherRepository
import com.example.launcher.parseCloudSeq
import com.example.launcher.shouldAcceptCloudSeq
import com.example.ui.CardLayoutSolver
import com.example.ui.DashboardCard
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.MusicVisualizerStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardUnitTest {

    @Test
    fun `card layout solver keeps all 8 default cards non overlapping and blocks collisions`() {
        val availW = 1000f
        val availH = 500f
        val minW = 210f
        val minH = 140f
        val gap = 12f

        val defaultBounds = CardLayoutSolver.DEFAULT_LAYOUTS.values.map {
            CardLayoutSolver.toBoundsPx(it, availW, availH, minW, minH)
        }
        assertEquals(8, defaultBounds.size)
        assertFalse(CardLayoutSolver.hasAnyOverlap(defaultBounds, gap))

        val player = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_PLAYER, availW, availH, minW, minH)
        val odo = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_ODOMETER, availW, availH, minW, minH)
        val maps = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_MAPS, availW, availH, minW, minH)
        val androidAuto = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_ANDROID_AUTO, availW, availH, minW, minH)
        val notifications = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_NOTIFICATIONS, availW, availH, minW, minH)
        val eq = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_EQUALIZER, availW, availH, minW, minH)
        val clock = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_CLOCK, availW, availH, minW, minH)
        val photos = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_PHOTOS, availW, availH, minW, minH)

        val movedRight = CardLayoutSolver.moveWithoutOverlap(
            moving = player,
            others = listOf(odo, maps, androidAuto, notifications, eq, clock, photos),
            dragDx = 200f,
            dragDy = 0f,
            availW = availW,
            availH = availH,
            minGapPx = gap
        )
        assertFalse(CardLayoutSolver.overlaps(movedRight, odo, gap))
        assertFalse(CardLayoutSolver.overlaps(movedRight, maps, gap))
        assertFalse(CardLayoutSolver.overlaps(movedRight, androidAuto, gap))
        assertFalse(CardLayoutSolver.overlaps(movedRight, notifications, gap))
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
            showAndroidAutoCard = false,
            showOdometerCard = true,
            showNotificationsCard = false,
            showEqualizerCard = false,
            showClockCard = true,
            showPhotosCard = false
        )
        assertEquals(
            listOf(DashboardCard.PLAYER, DashboardCard.ODOMETER, DashboardCard.CLOCK),
            customSettings.visibleCards()
        )
        assertTrue(customSettings.isCardVisible(DashboardCard.CLOCK))
        assertFalse(customSettings.isCardVisible(DashboardCard.PHOTOS))
        assertFalse(customSettings.isCardVisible(DashboardCard.ANDROID_AUTO))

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

        val fbChat = VeloLinkPacket.ChatNotification(
            id = "fb-1",
            app = ChatAppType.FACEBOOK,
            sender = "Luis Pérez",
            message = "Comentó tu foto",
            timestampMs = 223456L
        )
        val decodedFb = VeloLinkProtocol.decode(VeloLinkProtocol.encode(fbChat)) as? VeloLinkPacket.ChatNotification
        assertEquals(ChatAppType.FACEBOOK, decodedFb!!.app)

        val fbLiteChat = VeloLinkPacket.ChatNotification(
            id = "fbl-1",
            app = ChatAppType.FACEBOOK_LITE,
            sender = "Marta",
            message = "Te mencionó en una publicación",
            timestampMs = 323456L
        )
        val decodedFbLite = VeloLinkProtocol.decode(VeloLinkProtocol.encode(fbLiteChat)) as? VeloLinkPacket.ChatNotification
        assertEquals(ChatAppType.FACEBOOK_LITE, decodedFbLite!!.app)

        val cmd = VeloLinkPacket.RemoteCommand(action = VeloLinkProtocol.ACTION_SEEK, valueMs = 95_000L)
        val decodedCmd = VeloLinkProtocol.decode(VeloLinkProtocol.encode(cmd)) as? VeloLinkPacket.RemoteCommand
        assertNotNull(decodedCmd)
        assertEquals(VeloLinkProtocol.ACTION_SEEK, decodedCmd!!.action)
        assertEquals(95_000L, decodedCmd.valueMs)

        val bat = VeloLinkPacket.BatteryUpdate(
            percent = 84,
            isCharging = true,
            pluggedSource = "ac",
            temperatureC = 32.4f,
            timestampMs = 999_000L
        )
        val decodedBat = VeloLinkProtocol.decode(VeloLinkProtocol.encode(bat)) as? VeloLinkPacket.BatteryUpdate
        assertNotNull(decodedBat)
        assertEquals(84, decodedBat!!.percent)
        assertTrue(decodedBat.isCharging)
        assertEquals("ac", decodedBat.pluggedSource)
        assertEquals(32.4f, decodedBat.temperatureC, 0.15f)
        assertEquals(999_000L, decodedBat.timestampMs)

        assertNull(VeloLinkProtocol.decode("not json"))
        assertNull(VeloLinkProtocol.decode("{\"t\":\"gps\",\"lat\":199.0,\"lon\":0.0}"))
        assertNull(VeloLinkProtocol.decode("{\"t\":\"bat\",\"pct\":150,\"chg\":false}"))
    }

    @Test
    fun `notification bridge filters noise deduplicates and enforces 12 item ram cap`() {
        VeloNotificationBridge.clearAll()
        assertEquals(ChatAppType.WHATSAPP, ChatAppType.fromPackage("com.whatsapp"))
        assertEquals(ChatAppType.WHATSAPP, ChatAppType.fromPackage("com.whatsapp.w4b"))
        assertEquals(ChatAppType.MESSENGER, ChatAppType.fromPackage("com.facebook.orca"))
        assertEquals(ChatAppType.MESSENGER, ChatAppType.fromPackage("com.facebook.mlite"))
        assertEquals(ChatAppType.FACEBOOK, ChatAppType.fromPackage("com.facebook.katana"))
        assertEquals(ChatAppType.FACEBOOK_LITE, ChatAppType.fromPackage("com.facebook.lite"))
        assertEquals(ChatAppType.FACEBOOK, ChatAppType.fromKey("facebook"))
        assertEquals(ChatAppType.FACEBOOK_LITE, ChatAppType.fromKey("facebook_lite"))
        assertNull(ChatAppType.fromPackage("com.android.systemui"))

        assertFalse(VeloNotificationBridge.shouldAcceptMessage("WhatsApp", "Buscando mensajes...", false))
        assertFalse(VeloNotificationBridge.shouldAcceptMessage("Ana", "Hola", true))
        assertTrue(VeloNotificationBridge.shouldAcceptMessage("Ana", "Nos vemos a las 8", false))
        assertFalse(VeloNotificationBridge.shouldAcceptNotification("Facebook", "Facebook está ejecutándose", isGroupSummary = false))
        assertFalse(VeloNotificationBridge.shouldAcceptNotification("Facebook", "En curso", isGroupSummary = false, isOngoing = true))
        assertFalse(VeloNotificationBridge.shouldAcceptNotification("Facebook", "3 nuevos mensajes", isGroupSummary = true, hasDetailedSummaryLines = true))
        assertTrue(VeloNotificationBridge.shouldAcceptNotification("Carlos", "Te etiquetó en un video", isGroupSummary = true, hasDetailedSummaryLines = true))

        // Duplicate within 10s should be suppressed
        VeloNotificationBridge.pushFromPhoneBridge(
            CarChatNotification("n1", ChatAppType.WHATSAPP, "Carlos", "En camino", 10_000L)
        )
        VeloNotificationBridge.pushFromPhoneBridge(
            CarChatNotification("n2", ChatAppType.WHATSAPP, "Carlos", "En camino", 11_000L)
        )
        assertEquals(1, VeloNotificationBridge.notifications.value.size)

        // Bounded RAM cap of 12 notifications (spaced > 10s apart)
        for (idx in 1..15) {
            VeloNotificationBridge.pushFromPhoneBridge(
                CarChatNotification("msg_$idx", ChatAppType.MESSENGER, "Contacto $idx", "Mensaje $idx", 20_000L + idx * 12_000L)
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
    fun `photo repository interval clamping formatting index wrapping and list serialization work cleanly`() {
        assertEquals(PhotoRepository.MIN_INTERVAL_SECONDS, PhotoRepository.clampIntervalSeconds(1))
        assertEquals(45, PhotoRepository.clampIntervalSeconds(45))
        assertEquals(PhotoRepository.MAX_INTERVAL_SECONDS, PhotoRepository.clampIntervalSeconds(9999))

        assertEquals("10s", PhotoRepository.formatIntervalLabel(10))
        assertEquals("1m", PhotoRepository.formatIntervalLabel(60))
        assertEquals("1m 30s", PhotoRepository.formatIntervalLabel(90))

        assertEquals(0, PhotoRepository.nextPhotoIndex(0, 0))
        assertEquals(0, PhotoRepository.nextPhotoIndex(0, 1))
        assertEquals(1, PhotoRepository.nextPhotoIndex(0, 3))
        assertEquals(0, PhotoRepository.nextPhotoIndex(2, 3))

        val encoded = PhotoRepository.serializePhotoList(listOf(" /a.jpg ", "/b.jpg", "/a.jpg", ""))
        assertEquals("/a.jpg|/b.jpg", encoded)
        assertEquals(listOf("/a.jpg", "/b.jpg"), PhotoRepository.parseStoredPhotoList(encoded))
        assertTrue(PhotoRepository.parseStoredPhotoList("   ").isEmpty())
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
        val minW = 210f
        val minH = 140f
        val gap = 12f

        val player = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_PLAYER, availW, availH, minW, minH)
        val odo = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_ODOMETER, availW, availH, minW, minH)
        val eq = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_EQUALIZER, availW, availH, minW, minH)
        val clock = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_CLOCK, availW, availH, minW, minH)
        // Row 0 slot 3 (top-right, x=765..1000) is free! Odometer spans x=255..490.
        val others = listOf(odo, eq, clock)

        // Dragging right by 260px crosses over the odometer (which spans x=255..490)
        val overOdo = CardLayoutSolver.moveFreelyInBounds(player, dragDx = 260f, dragDy = 0f, availW = availW, availH = availH)
        assertEquals(260f, overOdo.left, 0.5f)
        // Dropping directly on top of the odometer is blocked -> null (caller reverts to origin)
        assertNull(CardLayoutSolver.findValidDropNear(overOdo, others, availW, availH, gap))

        // Continuing across into the empty top-right space succeeds and stays there
        val intoEmptyTopRight = CardLayoutSolver.moveFreelyInBounds(overOdo, dragDx = 505f, dragDy = 0f, availW = availW, availH = availH)
        val validDrop = CardLayoutSolver.findValidDropNear(intoEmptyTopRight, others, availW, availH, gap)
        assertNotNull(validDrop)
        assertTrue(validDrop!!.left >= 740f)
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

    @Test
    fun `card opacity clamping and transparency conversions work cleanly`() {
        assertEquals(1.0f, LauncherSettingsState.clampCardOpacity(1.6f), 0.0001f)
        assertEquals(0.0f, LauncherSettingsState.clampCardOpacity(-0.4f), 0.0001f)
        assertEquals(0.45f, LauncherSettingsState.clampCardOpacity(0.45f), 0.0001f)

        assertEquals(0, LauncherSettingsState.transparencyPercent(1.0f))
        assertEquals(25, LauncherSettingsState.transparencyPercent(0.75f))
        assertEquals(75, LauncherSettingsState.transparencyPercent(0.25f))
        assertEquals(100, LauncherSettingsState.transparencyPercent(0.0f))

        assertEquals(0.25f, LauncherSettingsState.opacityFromTransparency(0.75f), 0.0001f)
        assertEquals(1.0f, LauncherSettingsState.opacityFromTransparency(-0.2f), 0.0001f)
        assertEquals(0.0f, LauncherSettingsState.opacityFromTransparency(1.5f), 0.0001f)
    }

    @Test
    fun `android auto receiver detection prioritizes known apps keywords and user override`() {
        val installed = listOf(
            AppEntry("com.spotify.music", "com.spotify.MainActivity", "Spotify", false),
            AppEntry("com.zjinnova.zlink", "com.zjinnova.zlink.Main", "ZLink", false),
            AppEntry("gb.xxy.hr", "gb.xxy.hr.Main", "Headunit Reloaded", false),
            AppEntry("com.custom.autokit.dongle", "com.custom.Main", "AutoKit Pro", false)
        )

        val (detected, active) = AndroidAutoRepository.resolveReceivers(installed, preferredPackage = "")
        assertEquals(3, detected.size)
        // Known priority order puts Headunit Reloaded first when no override is set
        assertEquals("gb.xxy.hr", active?.packageName)
        assertTrue(detected.any { it.packageName == "com.zjinnova.zlink" })
        assertTrue(detected.any { it.packageName == "com.custom.autokit.dongle" })

        // Explicit user preference (even a non-receiver app like Spotify or ZLink) wins as active receiver
        val (detectedOverride, activeOverride) = AndroidAutoRepository.resolveReceivers(
            installed,
            preferredPackage = "com.spotify.music"
        )
        assertEquals("com.spotify.music", activeOverride?.packageName)
        assertEquals(4, detectedOverride.size)

        // Launch mode serialization roundtrip
        assertEquals(AndroidAutoLaunchMode.SPLIT_SCREEN, AndroidAutoLaunchMode.fromKey("split_screen"))
        assertEquals(AndroidAutoLaunchMode.FULLSCREEN, AndroidAutoLaunchMode.fromKey("fullscreen"))
        assertEquals(AndroidAutoLaunchMode.FULLSCREEN, AndroidAutoLaunchMode.fromKey(null))
    }

    @Test
    fun `expanded accent styles, backgrounds, visualizers, and odometer modes resolve cleanly`() {
        assertEquals(32, LauncherAccentStyle.entries.size)
        assertEquals(16, LauncherAccentStyle.entries.count { !it.isNeon })
        assertEquals(16, LauncherAccentStyle.entries.count { it.isNeon })
        LauncherAccentStyle.entries.forEach { style ->
            assertEquals(style, LauncherAccentStyle.fromKey(style.storageKey))
        }
        assertEquals(LauncherAccentStyle.NEON_PURPLE, LauncherAccentStyle.fromKey("neon_purple"))
        assertEquals(LauncherAccentStyle.NEON_GREEN, LauncherAccentStyle.fromKey("neon_green"))
        assertEquals(LauncherAccentStyle.NEON_WHITE, LauncherAccentStyle.fromKey(" NEON-WHITE "))
        assertEquals(LauncherAccentStyle.NORMAL_MINT, LauncherAccentStyle.fromKey("normal mint"))
        assertEquals(LauncherAccentStyle.NORMAL_CRIMSON, LauncherAccentStyle.fromKey("normal_crimson"))
        assertEquals(LauncherAccentStyle.NORMAL_TEAL, LauncherAccentStyle.fromKey(null))

        assertEquals(8, LauncherBackgroundStyle.entries.size)
        LauncherBackgroundStyle.entries.forEach { bg ->
            assertEquals(bg, LauncherBackgroundStyle.fromKey(bg.storageKey))
        }
        assertEquals(LauncherBackgroundStyle.CARBON_AMBER, LauncherBackgroundStyle.fromKey("carbon_amber"))
        assertEquals(LauncherBackgroundStyle.THEME_GLOW, LauncherBackgroundStyle.fromKey("invalid"))

        assertEquals(5, MusicVisualizerStyle.entries.size)
        MusicVisualizerStyle.entries.forEach { vis ->
            assertEquals(vis, MusicVisualizerStyle.fromKey(vis.storageKey))
        }
        assertEquals(MusicVisualizerStyle.PULSE_RING, MusicVisualizerStyle.fromKey("pulse_ring"))
        assertEquals(MusicVisualizerStyle.BARS, MusicVisualizerStyle.fromKey(null))

        assertEquals(6, OdometerDisplayMode.entries.size)
        OdometerDisplayMode.entries.forEach { mode ->
            assertEquals(mode, OdometerDisplayMode.fromKey(mode.storageKey))
        }
        assertEquals(OdometerDisplayMode.TECH_GLOW, OdometerDisplayMode.fromKey("tech_glow"))
        assertEquals(OdometerDisplayMode.TECH_GLOW, OdometerDisplayMode.fromKey(null))
        assertEquals(OdometerDisplayMode.HUD_ARC, OdometerDisplayMode.fromKey("hud_arc"))
        assertEquals(OdometerDisplayMode.MINIMAL_SPLIT, OdometerDisplayMode.fromKey("minimal_split"))
        assertEquals(OdometerDisplayMode.RALLY_TWIN, OdometerDisplayMode.fromKey("rally_twin"))

        assertEquals(8, OdometerBackgroundStyle.entries.size)
        OdometerBackgroundStyle.entries.forEach { bg ->
            assertEquals(bg, OdometerBackgroundStyle.fromKey(bg.storageKey))
        }
        assertEquals(OdometerBackgroundStyle.WHITE, OdometerBackgroundStyle.fromKey("white"))
        assertEquals(OdometerBackgroundStyle.BLACK, OdometerBackgroundStyle.fromKey("black"))
        assertEquals(OdometerBackgroundStyle.SYSTEM, OdometerBackgroundStyle.fromKey("invalid"))
    }

    @Test
    fun `velo link protocol encodes and decodes route updates and clear command`() {
        val samplePoints = listOf(19.43260 to -99.13320, 19.43510 to -99.14100, 19.42890 to -99.16760)
        val poly = MapTileRepository.encodeGooglePolyline(samplePoints)
        assertTrue(poly.isNotEmpty())
        val decodedPts = MapTileRepository.decodeGooglePolyline(poly)
        assertEquals(samplePoints.size, decodedPts.size)
        samplePoints.zip(decodedPts).forEach { (expected, actual) ->
            assertEquals(expected.first, actual.first, 0.0001)
            assertEquals(expected.second, actual.second, 0.0001)
        }

        val packet = VeloLinkPacket.RouteUpdate(
            destinationName = "Ángel de la Independencia",
            destLat = 19.427025,
            destLon = -99.167665,
            originLat = 19.432608,
            originLon = -99.133209,
            originName = "Zócalo",
            distanceMeters = 5240.5,
            durationSeconds = 910.0,
            routeIndex = 1,
            label = "Más corta",
            polyline = poly,
            clear = false
        )
        val encoded = VeloLinkProtocol.encode(packet)
        val decoded = VeloLinkProtocol.decode(encoded) as? VeloLinkPacket.RouteUpdate
        assertNotNull(decoded)
        assertEquals(packet.destinationName, decoded!!.destinationName)
        assertEquals(packet.destLat, decoded.destLat, 0.00001)
        assertEquals(packet.destLon, decoded.destLon, 0.00001)
        assertEquals(packet.originLat!!, decoded.originLat!!, 0.00001)
        assertEquals(packet.originLon!!, decoded.originLon!!, 0.00001)
        assertEquals("Zócalo", decoded.originName)
        assertEquals(1, decoded.routeIndex)
        assertEquals("Más corta", decoded.label)
        assertEquals(poly, decoded.polyline)
        assertFalse(decoded.clear)

        val clearPacket = VeloLinkPacket.RouteUpdate(destinationName = "", destLat = 0.0, destLon = 0.0, clear = true)
        val decodedClear = VeloLinkProtocol.decode(VeloLinkProtocol.encode(clearPacket)) as? VeloLinkPacket.RouteUpdate
        assertNotNull(decodedClear)
        assertTrue(decodedClear!!.clear)

        val clearCmd = VeloLinkPacket.RemoteCommand(action = VeloLinkProtocol.ACTION_CLEAR_ROUTE)
        val decodedCmd = VeloLinkProtocol.decode(VeloLinkProtocol.encode(clearCmd)) as? VeloLinkPacket.RemoteCommand
        assertEquals(VeloLinkProtocol.ACTION_CLEAR_ROUTE, decodedCmd!!.action)
    }

    @Test
    fun `osrm multi route parser sorts fastest first and labels shortest alternative`() {
        val sampleMultiOsrm = """
            {
              "code": "Ok",
              "routes": [
                {
                  "geometry": {"coordinates": [[-99.13, 19.43], [-99.15, 19.44], [-99.17, 19.43]], "type": "LineString"},
                  "distance": 4200.0,
                  "duration": 900.0
                },
                {
                  "geometry": {"coordinates": [[-99.13, 19.43], [-99.14, 19.45], [-99.17, 19.43]], "type": "LineString"},
                  "distance": 5100.0,
                  "duration": 660.0
                }
              ]
            }
        """.trimIndent()
        val options = MapTileRepository.parseOsrmRoutesJson(sampleMultiOsrm)
        assertEquals(2, options.size)
        assertEquals("Más rápida", options[0].label)
        assertTrue(options[0].isFastest)
        assertEquals(660.0, options[0].durationSeconds, 0.1)
        assertEquals("Más corta", options[1].label)
        assertTrue(options[1].isShortest)
        assertEquals(4200.0, options[1].distanceMeters, 0.1)
    }

    @Test
    fun `lyrics translation line normalizer preserves exact count alignment`() {
        val exact = listOf("Hola", "Mundo")
        assertEquals(exact, LyricsTranslationRepository.normalizeTranslatedLines(exact, 2))
        assertEquals(listOf("Hola", "Mundo"), LyricsTranslationRepository.normalizeTranslatedLines(listOf("Hola", "Mundo", "Extra"), 2))
        assertEquals(listOf("Hola", "", ""), LyricsTranslationRepository.normalizeTranslatedLines(listOf("Hola"), 3))
        assertEquals(emptyList<String>(), LyricsTranslationRepository.normalizeTranslatedLines(exact, 0))
    }

    @Test
    fun `companion bridge ranks hotspot and wifi ipv4 interfaces ahead of cellular and vpn`() {
        val candidates = listOf(
            "rmnet_data0" to "10.12.34.56",
            "tun0" to "10.8.0.2",
            "wlan0" to "192.168.1.42",
            "ap0" to "192.168.43.1"
        )
        val sorted = candidates.sortedBy { (iface, ip) ->
            com.example.launcher.CompanionBridgeRepository.rankIpv4Interface(iface, ip)
        }.map { it.second }
        assertEquals(listOf("192.168.43.1", "192.168.1.42", "10.8.0.2", "10.12.34.56"), sorted)
    }

    @Test
    fun `companion bridge parses host with optional port and validates private lan ipv4`() {
        assertEquals(
            "192.168.43.1" to 47471,
            com.example.launcher.CompanionBridgeRepository.parseHostAndPort("192.168.43.1")
        )
        assertEquals(
            "192.168.43.1" to 47471,
            com.example.launcher.CompanionBridgeRepository.parseHostAndPort("  192.168.43.1:47471  ")
        )
        assertEquals(
            "192.168.1.25" to 50000,
            com.example.launcher.CompanionBridgeRepository.parseHostAndPort("http://192.168.1.25:50000/status")
        )
        assertEquals(
            "10.0.0.5" to 47471,
            com.example.launcher.CompanionBridgeRepository.parseHostAndPort("10.0.0.5:invalid")
        )
        assertNull(com.example.launcher.CompanionBridgeRepository.parseHostAndPort("   "))

        assertTrue(com.example.launcher.CompanionBridgeRepository.isPrivateLanIpv4("192.168.43.1"))
        assertTrue(com.example.launcher.CompanionBridgeRepository.isPrivateLanIpv4("10.0.0.1"))
        assertTrue(com.example.launcher.CompanionBridgeRepository.isPrivateLanIpv4("172.20.10.1"))
        assertFalse(com.example.launcher.CompanionBridgeRepository.isPrivateLanIpv4("8.8.8.8"))
        assertFalse(com.example.launcher.CompanionBridgeRepository.isPrivateLanIpv4("172.32.0.1"))
        assertFalse(com.example.launcher.CompanionBridgeRepository.isPrivateLanIpv4("not-an-ip"))

        assertTrue(com.example.launcher.CompanionBridgeRepository.isSelfOrLoopbackHost("127.0.0.1", listOf("10.234.31.31")))
        assertTrue(com.example.launcher.CompanionBridgeRepository.isSelfOrLoopbackHost("10.234.31.31", listOf("10.234.31.31")))
        assertTrue(com.example.launcher.CompanionBridgeRepository.isSelfOrLoopbackHost("::1", emptyList()))
        assertFalse(com.example.launcher.CompanionBridgeRepository.isSelfOrLoopbackHost("10.234.31.31", listOf("10.234.31.84")))

        assertTrue(com.example.launcher.CompanionBridgeRepository.isHotspotInterfaceName("ap0"))
        assertTrue(com.example.launcher.CompanionBridgeRepository.isHotspotInterfaceName("swlan0"))
        assertTrue(com.example.launcher.CompanionBridgeRepository.isHotspotInterfaceName("softap0"))
        assertTrue(com.example.launcher.CompanionBridgeRepository.isHotspotInterfaceName("uap0"))
        assertTrue(com.example.launcher.CompanionBridgeRepository.isHotspotInterfaceName("p2p-wlan0-0"))
        assertFalse(com.example.launcher.CompanionBridgeRepository.isHotspotInterfaceName("wlan0"))
        assertFalse(com.example.launcher.CompanionBridgeRepository.isHotspotInterfaceName("rmnet0"))

        assertEquals(
            "192.168.43.1",
            com.example.launcher.CompanionBridgeRepository.pickLocalHotspotCandidateIp(
                listOf("rmnet0" to "10.0.0.1", "wlan0" to "192.168.43.1")
            )
        )
        assertEquals(
            "192.168.187.1",
            com.example.launcher.CompanionBridgeRepository.pickLocalHotspotCandidateIp(
                listOf("wlan0" to "192.168.1.50", "ap0" to "192.168.187.1")
            )
        )
        assertNull(
            com.example.launcher.CompanionBridgeRepository.pickLocalHotspotCandidateIp(
                listOf("wlan0" to "192.168.1.50", "rmnet0" to "10.0.0.1")
            )
        )

        assertEquals("192.168.43.1", com.example.launcher.CompanionBridgeRepository.inferGatewayFromLocalIp("192.168.43.128"))
        assertEquals("10.0.0.1", com.example.launcher.CompanionBridgeRepository.inferGatewayFromLocalIp("10.0.0.42"))
        assertNull(com.example.launcher.CompanionBridgeRepository.inferGatewayFromLocalIp("192.168.43.1"))
        assertNull(com.example.launcher.CompanionBridgeRepository.inferGatewayFromLocalIp("8.8.8.8"))

        val candidates = com.example.launcher.CompanionBridgeRepository.buildHotspotSubnetCandidates(
            hotspotIp = "192.168.43.1",
            preferredClientIp = "192.168.43.179"
        )
        assertEquals("192.168.43.179", candidates.first())
        assertFalse(candidates.contains("192.168.43.1"))
        assertEquals(253, candidates.size)
        assertTrue(com.example.launcher.CompanionBridgeRepository.buildHotspotSubnetCandidates("8.8.8.8").isEmpty())

        assertEquals(47471, com.example.launcher.CompanionBridgeRepository.parseHotspotBeaconPort("{\"t\":\"velo_hello\"}"))
        assertEquals(48000, com.example.launcher.CompanionBridgeRepository.parseHotspotBeaconPort("{\"t\":\"velo_hello\",\"port\":48000}"))
        assertEquals(47471, com.example.launcher.CompanionBridgeRepository.parseHotspotBeaconPort("{\"t\":\"velo_hello\",\"port\":99999}"))
    }

    @Test
    fun `app update repository normalizes repo slugs and compares versions accurately`() {
        assertEquals(
            "alex2xr89/Launchcar",
            AppUpdateRepository.normalizeRepoSlug("https://github.com/alex2xr89/Launchcar.git/")
        )
        assertEquals(
            "owner/velo-fork",
            AppUpdateRepository.normalizeRepoSlug("  owner/velo-fork  ")
        )
        assertEquals(
            AppUpdateRepository.DEFAULT_GITHUB_REPO,
            AppUpdateRepository.normalizeRepoSlug("invalid-slug")
        )

        val newerByCode = AppUpdateInfo(versionCode = 2, versionName = "1.0", downloadUrl = "https://example.com/app.apk")
        assertTrue(AppUpdateRepository.isNewerVersion(newerByCode, currentVersionCode = 1, currentVersionName = "1.0"))

        val sameByCode = AppUpdateInfo(versionCode = 1, versionName = "1.0", downloadUrl = "https://example.com/app.apk")
        assertFalse(AppUpdateRepository.isNewerVersion(sameByCode, currentVersionCode = 1, currentVersionName = "1.0"))

        val newerBySemVer = AppUpdateInfo(versionCode = 1, versionName = "v1.2.0", downloadUrl = "https://example.com/app.apk")
        assertTrue(AppUpdateRepository.isNewerVersion(newerBySemVer, currentVersionCode = 1, currentVersionName = "1.1.9"))

        val olderByCode = AppUpdateInfo(versionCode = 1, versionName = "9.9.9", downloadUrl = "https://example.com/app.apk")
        assertFalse(AppUpdateRepository.isNewerVersion(olderByCode, currentVersionCode = 2, currentVersionName = "1.0"))
    }

    @Test
    fun `cloud link seq parser accepts millisecond timestamps, string numbers, and transitions`() {
        val ms1 = 1_765_000_000_100L
        val ms2 = 1_765_000_000_250L

        assertEquals(ms1, parseCloudSeq(mapOf("seq" to ms1, "key" to "accent_style", "value" to "neon_pink")))
        assertEquals(ms2, parseCloudSeq(mapOf("seq" to ms2.toString())))
        assertEquals(ms1, parseCloudSeq(mapOf("timestampMs" to ms1)))
        assertEquals(-1L, parseCloudSeq(mapOf("seq" to 0L)))

        // Accepts initial millis seq
        assertTrue(shouldAcceptCloudSeq(seq = ms1, lastSeq = -1L, signature = "a|1", lastSignature = ""))
        // Accepts increasing millis seq
        assertTrue(shouldAcceptCloudSeq(seq = ms2, lastSeq = ms1, signature = "a|2", lastSignature = "a|1"))
        // Rejects duplicate same-ms same-signature
        assertFalse(shouldAcceptCloudSeq(seq = ms2, lastSeq = ms2, signature = "a|2", lastSignature = "a|2"))
        // Accepts same-ms distinct update
        assertTrue(shouldAcceptCloudSeq(seq = ms2, lastSeq = ms2, signature = "a|3", lastSignature = "a|2"))
        // Rejects stale older millis seq
        assertFalse(shouldAcceptCloudSeq(seq = ms1, lastSeq = ms2, signature = "a|1", lastSignature = "a|2"))
        // Accepts transition from small counter to epoch millis and vice versa
        assertTrue(shouldAcceptCloudSeq(seq = ms1, lastSeq = 5L, signature = "a|1", lastSignature = "a|0"))
        assertTrue(shouldAcceptCloudSeq(seq = 1L, lastSeq = ms1, signature = "a|2", lastSignature = "a|1"))
    }

    @Test
    fun `google sign in error classifier detects head unit auto cancel and config errors`() {
        val autoCancel = com.example.launcher.classifyCredentialCancellation(
            rawMessage = "activity is cancelled by the user.",
            elapsedMs = 450L
        )
        assertTrue(autoCancel.suggestBrowserFallback)
        assertTrue(autoCancel.message.contains("navegador", ignoreCase = true))

        val slowCancelWithActivityMsg = com.example.launcher.classifyCredentialCancellation(
            rawMessage = "activity is cancelled by the user.",
            elapsedMs = 5_000L
        )
        assertTrue(slowCancelWithActivityMsg.suggestBrowserFallback)
        assertTrue(slowCancelWithActivityMsg.message.contains("navegador", ignoreCase = true))

        val shaMismatch = com.example.launcher.classifyCredentialCancellation(
            rawMessage = "[16] Account reauth failed.",
            elapsedMs = 300L,
            appSha1 = "AA:BB:CC:DD"
        )
        assertTrue(shaMismatch.suggestBrowserFallback)
        assertTrue(shaMismatch.message.contains("SHA-1", ignoreCase = true))
        assertTrue(shaMismatch.message.contains("AA:BB:CC:DD"))

        val genericFailure = com.example.launcher.classifyCredentialFailure(
            errorMessage = "No credentials available",
            fallbackType = "TYPE_NO_CREDENTIAL"
        )
        assertTrue(genericFailure.suggestBrowserFallback)
        assertTrue(genericFailure.message.contains("No credentials available"))
    }
}
