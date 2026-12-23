package com.example

import android.app.Notification
import android.content.Context
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.example.launcher.AndroidAutoLaunchMode
import com.example.launcher.AppEntry
import com.example.launcher.CarEqualizerRepository
import com.example.launcher.ChatAppType
import com.example.launcher.EqualizerPreset
import com.example.launcher.LauncherPreferences
import com.example.launcher.LauncherSettingsState
import com.example.launcher.LocationRepository
import com.example.launcher.LyricsRepository
import com.example.launcher.MapTileRepository
import com.example.launcher.OdometerBackgroundStyle
import com.example.launcher.OdometerDisplayMode
import com.example.launcher.OdometerUiState
import com.example.launcher.VeloMediaNotificationListener
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.launcher.LauncherUiState
import com.example.launcher.WeatherRepository
import com.example.ui.CardLayoutSolver
import com.example.ui.DashboardCard
import com.example.ui.NormalizedCardLayout
import com.example.ui.OdometerCard
import com.example.ui.SettingsScreen
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.MusicVisualizerStyle
import com.example.ui.theme.VeloLauncherTheme
import com.example.ui.theme.effectiveCardSurfaceColor
import com.example.ui.theme.effectiveInnerSurfaceColor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Velo", appName)
  }

  @Test
  fun `ensureFirebaseInitialized returns default firebase app`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val app = com.example.launcher.ensureFirebaseInitialized(context)
    assertNotNull("Expected default FirebaseApp to be initialized", app)
    assertEquals(
      "1:616916206478:android:4e54cf626d78f85baa1adf",
      app!!.options.applicationId
    )
    assertEquals(app.name, com.google.firebase.FirebaseApp.getInstance().name)
  }

  @Test
  fun `app entry normalizes diacritics for fast search`() {
    val entry = AppEntry(
      packageName = "com.example.cam",
      activityName = "com.example.cam.MainActivity",
      label = "Cámara Rápida",
      isSystemApp = false
    )
    assertEquals("camara rapida", entry.normalizedLabel)
    assertEquals('C', entry.sectionLetter)
  }

  @Test
  fun `lyrics repository cleans youtube title and topic artist`() {
    val normalized = LyricsRepository.normalizeTrackQuery(
      rawTitle = "Soda Stereo - De Música Ligera (Official Video) [HD]",
      rawArtist = "Soda Stereo - Topic"
    )
    assertEquals("Soda Stereo", normalized.artist)
    assertEquals("De Música Ligera", normalized.title)
  }

  @Test
  fun `lyrics repository parses synced lrc and finds active line`() {
    val rawLrc = """
      [00:10.50] Ella durmió al calor de las masas
      [00:18.00] Y yo desperté queriendo soñarla
      [00:25.25] Algún tiempo atrás pensé en escribirle
    """.trimIndent()
    val lines = LyricsRepository.parseSyncedLrc(rawLrc)
    assertEquals(3, lines.size)
    assertEquals(10_500L, lines[0].timestampMs)
    assertEquals(1, LyricsRepository.findActiveLineIndex(lines, 19_000L))
    assertEquals(2, LyricsRepository.findActiveLineIndex(lines, 26_000L))
  }

  @Test
  fun `location repository builds google maps embed urls`() {
    val gpsUrl = LocationRepository.buildEmbedUrl(
      query = "",
      latitude = 19.4326,
      longitude = -99.1332,
      isSatellite = false
    )
    assertTrue(gpsUrl.contains("19.4326,-99.1332"))
    assertTrue(gpsUrl.contains("t=m"))
    assertTrue(gpsUrl.contains("output=embed"))

    val searchSatUrl = LocationRepository.buildEmbedUrl(
      query = "Aeropuerto",
      latitude = null,
      longitude = null,
      isSatellite = true
    )
    assertTrue(searchSatUrl.contains("q=Aeropuerto"))
    assertTrue(searchSatUrl.contains("t=k"))
  }

  @Test
  fun `map tile repository parses nominatim and google geocoding results`() {
    val parsed = MapTileRepository.parseNominatimFirstResult(
      """[{"lat":"19.436076","lon":"-99.071908","display_name":"Aeropuerto Internacional, Ciudad de México, México"}]"""
    )
    assertNotNull(parsed)
    assertEquals("Aeropuerto Internacional", parsed!!.displayName)
    assertEquals(19.436076, parsed.latitude, 0.0001)
    assertEquals(-99.071908, parsed.longitude, 0.0001)
  }

  @Test
  fun `location repository converts gps speed and filters drift noise`() {
    assertEquals(0f, LocationRepository.metersPerSecondToKmh(0.2f), 0.01f)
    assertEquals(0f, LocationRepository.metersPerSecondToKmh(-1f), 0.01f)
    assertEquals(36f, LocationRepository.metersPerSecondToKmh(10f), 0.01f)
    assertEquals(320f, LocationRepository.metersPerSecondToKmh(120f), 0.01f)

    assertEquals(0f, LocationRepository.filterOdometerDeltaMeters(2.0f, 5f, 1000L), 0.01f)
    assertEquals(0f, LocationRepository.filterOdometerDeltaMeters(50f, 120f, 1000L), 0.01f)
    assertEquals(0f, LocationRepository.filterOdometerDeltaMeters(300f, 10f, 1000L), 0.01f)
    assertEquals(25f, LocationRepository.filterOdometerDeltaMeters(25f, 12f, 1000L), 0.01f)
  }

  @Test
  fun `card layout solver keeps default cards non overlapping and blocks move and resize collisions`() {
    val availW = 1000f
    val availH = 500f
    val minW = 220f
    val minH = 140f
    val gap = 12f

    val defaultBounds = CardLayoutSolver.DEFAULT_LAYOUTS.values.map {
      CardLayoutSolver.toBoundsPx(it, availW, availH, minW, minH)
    }
    assertFalse(CardLayoutSolver.hasAnyOverlap(defaultBounds, gap))

    // Move Player far right into Odometer: must stop flush with gap and never overlap
    val player = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_PLAYER, availW, availH, minW, minH)
    val odo = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_ODOMETER, availW, availH, minW, minH)
    val maps = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_MAPS, availW, availH, minW, minH)
    val androidAuto = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_ANDROID_AUTO, availW, availH, minW, minH)
    val notifications = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_NOTIFICATIONS, availW, availH, minW, minH)
    val eq = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_EQUALIZER, availW, availH, minW, minH)
    val photos = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_PHOTOS, availW, availH, minW, minH)
    val clock = CardLayoutSolver.toBoundsPx(CardLayoutSolver.DEFAULT_CLOCK, availW, availH, minW, minH)

    val movedRight = CardLayoutSolver.moveWithoutOverlap(
      moving = player,
      others = listOf(odo, maps, androidAuto, notifications, eq, photos, clock),
      dragDx = 200f,
      dragDy = 0f,
      availW = availW,
      availH = availH,
      minGapPx = gap
    )
    assertFalse(CardLayoutSolver.overlaps(movedRight, maps, gap))
    assertFalse(CardLayoutSolver.overlaps(movedRight, odo, gap))
    assertFalse(CardLayoutSolver.overlaps(movedRight, androidAuto, gap))
    assertFalse(CardLayoutSolver.overlaps(movedRight, notifications, gap))
    assertTrue(movedRight.right <= odo.left - gap + 0.5f)

    // Resize Maps down into Photos (below Maps in 4x2 grid): must clamp with gap and not overlap Android Auto on right
    val resizedMaps = CardLayoutSolver.resizeWithoutOverlap(
      resizing = maps,
      others = listOf(player, odo, androidAuto, notifications, eq, photos, clock),
      dragDx = 0f,
      dragDy = 250f,
      availW = availW,
      availH = availH,
      minW = minW,
      minH = minH,
      minGapPx = gap
    )
    assertFalse(CardLayoutSolver.overlaps(resizedMaps, photos, gap))
    assertFalse(CardLayoutSolver.overlaps(resizedMaps, androidAuto, gap))
    assertFalse(CardLayoutSolver.overlaps(resizedMaps, clock, gap))
    assertFalse(CardLayoutSolver.overlaps(resizedMaps, player, gap))

    // Stored overlapping layout (e.g., old full-height Maps colliding with Equalizer) self-heals
    val overlappingStored = mapOf(
      DashboardCard.PLAYER to NormalizedCardLayout(0.48f, 0.98f, 0.0f, 0.0f),
      DashboardCard.MAPS to NormalizedCardLayout(0.53f, 0.98f, 1.0f, 0.5f),
      DashboardCard.ODOMETER to CardLayoutSolver.DEFAULT_ODOMETER,
      DashboardCard.EQUALIZER to CardLayoutSolver.DEFAULT_EQUALIZER
    )
    val healed = CardLayoutSolver.resolveAllNonOverlapping(
      layouts = overlappingStored,
      availW = availW,
      availH = availH,
      minW = minW,
      minH = minH,
      minGapPx = gap,
      visibleCards = overlappingStored.keys.toList()
    )
    assertEquals(4, healed.size)
    val healedBounds = healed.values.map {
      CardLayoutSolver.toBoundsPx(it, availW, availH, minW, minH)
    }
    assertFalse(CardLayoutSolver.hasAnyOverlap(healedBounds, gap))
  }

  @Test
  fun `car equalizer computes clamped presets, roundtrips levels, and formats labels`() {
    val freqs = CarEqualizerRepository.DEFAULT_BAND_FREQUENCIES_HZ
    val bassBands = CarEqualizerRepository.computePresetBands(
      preset = EqualizerPreset.BASS,
      bandFreqsHz = freqs,
      minMb = -1500,
      maxMb = 1500
    )
    assertEquals(5, bassBands.size)
    assertTrue(bassBands[0] > bassBands[2])
    assertTrue(bassBands.all { it in -1500..1500 })

    val serialized = CarEqualizerRepository.serializeBandLevels(bassBands)
    val deserialized = CarEqualizerRepository.deserializeBandLevels(
      raw = serialized,
      expectedCount = 5,
      minMb = -1500,
      maxMb = 1500
    )
    assertEquals(bassBands, deserialized)

    assertEquals(-1500, CarEqualizerRepository.clampBandLevel(-3000, -1500, 1500))
    assertEquals(1500, CarEqualizerRepository.clampBandLevel(2200, -1500, 1500))
    assertEquals("60 Hz", CarEqualizerRepository.formatFrequencyLabel(60))
    assertEquals("3.6 kHz", CarEqualizerRepository.formatFrequencyLabel(3600))
    assertEquals("14 kHz", CarEqualizerRepository.formatFrequencyLabel(14000))
    assertEquals("+6 dB", CarEqualizerRepository.formatDbLabel(600))
    assertEquals("0 dB", CarEqualizerRepository.formatDbLabel(0))
  }

  @Test
  fun `odometer display mode and card visibility subset resolve cleanly`() {
    assertEquals(OdometerDisplayMode.TECH_GLOW, OdometerDisplayMode.fromKey("tech_glow"))
    assertEquals(OdometerDisplayMode.ANALOG, OdometerDisplayMode.fromKey("analog"))
    assertEquals(OdometerDisplayMode.DIGITAL, OdometerDisplayMode.fromKey("digital"))
    assertEquals(OdometerDisplayMode.TECH_GLOW, OdometerDisplayMode.fromKey(null))

    val customSettings = LauncherSettingsState(
      showPlayerCard = true,
      showMapsCard = false,
      showAndroidAutoCard = false,
      showOdometerCard = true,
      showNotificationsCard = false,
      showEqualizerCard = false,
      showClockCard = false,
      showPhotosCard = false
    )
    assertEquals(listOf(DashboardCard.PLAYER, DashboardCard.ODOMETER), customSettings.visibleCards())
    assertFalse(customSettings.isCardVisible(DashboardCard.MAPS))
    assertFalse(customSettings.isCardVisible(DashboardCard.ANDROID_AUTO))
    assertFalse(customSettings.isCardVisible(DashboardCard.CLOCK))
    assertFalse(customSettings.isCardVisible(DashboardCard.PHOTOS))

    val subsetResolved = CardLayoutSolver.resolveAllNonOverlapping(
      layouts = CardLayoutSolver.DEFAULT_LAYOUTS,
      availW = 1000f,
      availH = 500f,
      minW = 220f,
      minH = 140f,
      minGapPx = 12f,
      visibleCards = customSettings.visibleCards()
    )
    assertEquals(setOf(DashboardCard.PLAYER, DashboardCard.ODOMETER), subsetResolved.keys)

    val emptyResolved = CardLayoutSolver.resolveAllNonOverlapping(
      layouts = CardLayoutSolver.DEFAULT_LAYOUTS,
      availW = 1000f,
      availH = 500f,
      minW = 220f,
      minH = 140f,
      minGapPx = 12f,
      visibleCards = emptyList()
    )
    assertTrue(emptyResolved.isEmpty())
  }

  @Test
  fun `weather repository parses open-meteo current json accurately`() {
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
  }

  @Test
  fun `notification listener extracts facebook and facebook lite messaging and summary lines`() {
    val fbLiteBundle = Bundle().apply {
      putCharSequence(Notification.EXTRA_TITLE, "Facebook Lite")
      putCharSequenceArray(
        Notification.EXTRA_TEXT_LINES,
        arrayOf("Sofía comentó en tu publicación: Buen viaje")
      )
    }
    val fbLiteExtracted = VeloMediaNotificationListener.extractNotificationFields(
      ChatAppType.FACEBOOK_LITE,
      fbLiteBundle
    )
    assertNotNull(fbLiteExtracted)
    assertEquals("Facebook Lite", fbLiteExtracted!!.sender)
    assertEquals("Sofía comentó en tu publicación: Buen viaje", fbLiteExtracted.message)
    assertTrue(fbLiteExtracted.hasDetailedSummaryLines)

    val msgItem = Bundle().apply {
      putCharSequence("sender", "Juan")
      putCharSequence("text", "¿Nos vemos en 10?")
    }
    val fbBundle = Bundle().apply {
      putCharSequence(Notification.EXTRA_CONVERSATION_TITLE, "Grupo Ruta")
      putParcelableArray(Notification.EXTRA_MESSAGES, arrayOf(msgItem))
    }
    val fbExtracted = VeloMediaNotificationListener.extractNotificationFields(
      ChatAppType.FACEBOOK,
      fbBundle
    )
    assertNotNull(fbExtracted)
    assertEquals("Grupo Ruta", fbExtracted!!.sender)
    assertEquals("¿Nos vemos en 10?", fbExtracted.message)
    assertTrue(fbExtracted.hasDetailedSummaryLines)
  }

  @Test
  fun `card surface alpha helpers honor transparency and protect maximized readability`() {
    val base = Color(0xFF161D24)
    val translucent = effectiveCardSurfaceColor(base, cardOpacity = 0.25f, isMaximized = false)
    assertEquals(0.25f, translucent.alpha, 0.01f)

    val zeroAlpha = effectiveCardSurfaceColor(base, cardOpacity = 0.0f, isMaximized = false)
    assertEquals(0.0f, zeroAlpha.alpha, 0.01f)

    val maximized = effectiveCardSurfaceColor(base, cardOpacity = 0.10f, isMaximized = true)
    assertTrue(maximized.alpha >= 0.87f)

    val innerTranslucent = effectiveInnerSurfaceColor(base, cardOpacity = 0.0f, minAlpha = 0.18f)
    assertEquals(0.18f, innerTranslucent.alpha, 0.01f)
  }

  @Test
  fun `launcher preferences persist custom card positions across stereo power cycles`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsBeforePowerOff = LauncherPreferences(context)
    prefsBeforePowerOff.setPlayerCardLayout(0.42f, 0.55f, 0.12f, 0.28f)
    prefsBeforePowerOff.setMapsCardLayout(0.28f, 0.34f, 0.85f, 0.15f)
    prefsBeforePowerOff.setAndroidAutoCardLayout(0.30f, 0.35f, 0.72f, 0.10f)
    prefsBeforePowerOff.setAndroidAutoPackage("com.zjinnova.zlink")
    prefsBeforePowerOff.setAndroidAutoLaunchMode(AndroidAutoLaunchMode.SPLIT_SCREEN)

    // New LauncherPreferences instance simulating cold start / reboot
    val prefsAfterReboot = LauncherPreferences(context)
    val restored = prefsAfterReboot.getSnapshot()
    assertEquals(0.42f, restored.playerWidthFraction, 0.001f)
    assertEquals(0.55f, restored.playerHeightFraction, 0.001f)
    assertEquals(0.12f, restored.playerPosXFraction, 0.001f)
    assertEquals(0.28f, restored.playerPosYFraction, 0.001f)
    assertEquals(0.28f, restored.mapsWidthFraction, 0.001f)
    assertEquals(0.34f, restored.mapsHeightFraction, 0.001f)
    assertEquals(0.85f, restored.mapsPosXFraction, 0.001f)
    assertEquals(0.15f, restored.mapsPosYFraction, 0.001f)
    assertEquals(0.30f, restored.androidAutoWidthFraction, 0.001f)
    assertEquals(0.35f, restored.androidAutoHeightFraction, 0.001f)
    assertEquals(0.72f, restored.androidAutoPosXFraction, 0.001f)
    assertEquals(0.10f, restored.androidAutoPosYFraction, 0.001f)
    assertEquals("com.zjinnova.zlink", restored.androidAutoPackage)
    assertEquals(AndroidAutoLaunchMode.SPLIT_SCREEN, restored.androidAutoLaunchMode)
  }

  @Test
  fun `launcher preferences persist background, visualizer, accent style, and odometer modes`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = LauncherPreferences(context)
    prefs.setBackgroundStyle(LauncherBackgroundStyle.CYBER_GRID)
    prefs.setCustomWallpaperPath("/data/user/0/app/files/velo_wallpaper.jpg")
    prefs.setMusicVisualizerStyle(MusicVisualizerStyle.LED_DOTS)
    prefs.setAccentStyle(LauncherAccentStyle.NEON_GOLD)
    prefs.setOdometerDisplayMode(OdometerDisplayMode.TECH_GLOW)
    prefs.setOdometerBackgroundStyle(OdometerBackgroundStyle.WHITE)

    val restored = LauncherPreferences(context).getSnapshot()
    assertEquals(LauncherBackgroundStyle.CYBER_GRID, restored.backgroundStyle)
    assertEquals("/data/user/0/app/files/velo_wallpaper.jpg", restored.customWallpaperPath)
    assertEquals(MusicVisualizerStyle.LED_DOTS, restored.musicVisualizerStyle)
    assertEquals(LauncherAccentStyle.NEON_GOLD, restored.accentStyle)
    assertEquals(OdometerDisplayMode.TECH_GLOW, restored.odometerDisplayMode)
    assertEquals(OdometerBackgroundStyle.WHITE, restored.odometerBackgroundStyle)
  }

  @Test
  @Config(qualifiers = "w1280dp-h720dp-mdpi")
  fun `settings screen renders visualizers backgrounds colors and odometer modes without crash`() {
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VeloLauncherTheme {
        SettingsScreen(
          uiState = LauncherUiState(hasLoadedSettings = true, isLoading = false),
          onBack = {},
          onRequestDefaultLauncher = {},
          onSetStartOnBoot = {},
          onSetThemeMode = {},
          onSetAccentStyle = {},
          onSetBackgroundStyle = {},
          onPickCustomWallpaper = {},
          onClearCustomWallpaper = {},
          onSetMusicVisualizerStyle = {},
          onSetUiScale = {},
          onSetShowIcons = {},
          onSetAutoLaunchSingleMatch = {},
          onSetUse24HourClock = {},
          onSetCardVisible = { _, _ -> },
          onSetOdometerDisplayMode = {},
          onSetCardOpacity = { _, _ -> },
          onResetAllCardsAndLayouts = {},
          onSetCompanionRole = {},
          onSetCompanionWifiHost = {},
          onSetCompanionBtAddress = {},
          onSetGpsSourceMode = {},
          onRefreshCompanionBridge = {},
          onOpenNotificationAccess = {},
          onUnhideApp = {}
        )
      }
    }

    fun settleCrossfade() {
      composeTestRule.waitForIdle()
      composeTestRule.mainClock.advanceTimeByFrame()
      composeTestRule.mainClock.advanceTimeBy(400L)
      composeTestRule.waitForIdle()
      composeTestRule.mainClock.advanceTimeByFrame()
      composeTestRule.waitForIdle()
    }

    composeTestRule.mainClock.advanceTimeByFrame()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_menu_card_system").assertExists()
    composeTestRule.onNodeWithTag("settings_menu_card_voice_ai").assertExists()
    composeTestRule.onNodeWithTag("settings_menu_card_link").assertExists()
    composeTestRule.onNodeWithTag("settings_menu_card_cards").assertExists().performClick()
    settleCrossfade()
    composeTestRule.onNodeWithTag("settings_submenu_back_button").assertExists()
    composeTestRule.onNodeWithTag("visualizer_live_preview").assertExists()
    composeTestRule.onNodeWithTag("visualizer_chip_pulse_ring").assertExists()
    composeTestRule.onNodeWithTag("odometer_mode_chip_tech_glow").assertExists()
    composeTestRule.onNodeWithTag("odometer_mode_chip_rally_twin").assertExists()
    composeTestRule.onNodeWithTag("settings_odometer_bg_white").assertExists()
    composeTestRule.onNodeWithTag("settings_odometer_bg_black").assertExists()

    composeTestRule.onNodeWithTag("settings_submenu_back_button").performClick()
    settleCrossfade()
    composeTestRule.onNodeWithTag("settings_menu_card_appearance").assertExists().performClick()
    settleCrossfade()
    composeTestRule.onNodeWithTag("bg_chip_carbon_amber").assertExists()
    composeTestRule.onNodeWithTag("color_chip_neon_purple").assertExists()
    composeTestRule.onNodeWithTag("color_chip_neon_green").assertExists()
    composeTestRule.onNodeWithTag("color_chip_normal_mint").assertExists()
    composeTestRule.onNodeWithTag("color_chip_neon_white").assertExists()

    composeTestRule.onNodeWithTag("settings_submenu_back_button").performClick()
    settleCrossfade()
    composeTestRule.onNodeWithTag("settings_menu_card_updates").assertExists().performClick()
    settleCrossfade()
    composeTestRule.onNodeWithTag("settings_update_check_button").assertExists()
  }

  @Test
  fun `app update repository parses github release version json`() {
    val json = """
      {
        "versionCode": 4,
        "versionName": "1.3.0",
        "apkUrl": "https://github.com/alex2xr89/Launchcar/releases/download/v1.3.0/Velo-debug.apk",
        "notes": "32 colores y menú por tarjetas"
      }
    """.trimIndent()
    val parsed = com.example.launcher.AppUpdateRepository.parseVersionJson(json, "alex2xr89/Launchcar")
    assertNotNull(parsed)
    assertEquals(4, parsed!!.versionCode)
    assertEquals("1.3.0", parsed.versionName)
    assertEquals(
      "https://github.com/alex2xr89/Launchcar/releases/download/v1.3.0/Velo-debug.apk",
      parsed.downloadUrl
    )
    assertEquals("32 colores y menú por tarjetas", parsed.releaseNotes)
  }

  @Test
  fun `app update repository parses github release api fallback json`() {
    val apiJson = """
      {
        "tag_name": "v1.4.0",
        "body": "Mejoras de enlace",
        "published_at": "2026-12-23T12:00:00Z",
        "assets": [
          {
            "name": "notes.txt",
            "browser_download_url": "https://github.com/alex2xr89/Launchcar/releases/download/v1.4.0/notes.txt"
          },
          {
            "name": "Velo-debug.apk",
            "browser_download_url": "https://github.com/alex2xr89/Launchcar/releases/download/v1.4.0/Velo-debug.apk"
          }
        ]
      }
    """.trimIndent()
    val parsed = com.example.launcher.AppUpdateRepository.parseGitHubReleaseApiJson(apiJson, "alex2xr89/Launchcar")
    assertNotNull(parsed)
    assertEquals("1.4.0", parsed!!.versionName)
    assertEquals(
      "https://github.com/alex2xr89/Launchcar/releases/download/v1.4.0/Velo-debug.apk",
      parsed.downloadUrl
    )
    assertEquals("Mejoras de enlace", parsed.releaseNotes)
    assertEquals(
      true,
      com.example.launcher.AppUpdateRepository.isNewerVersion(parsed, currentVersionCode = 1, currentVersionName = "1.0")
    )
  }

  @Test
  fun `odometer card renders tech glow gauge and white black background options`() {
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VeloLauncherTheme(accentStyle = LauncherAccentStyle.NEON_GREEN) {
        OdometerCard(
          odometerState = OdometerUiState(hasLocationPermission = true, hasGpsFix = true, speedKmh = 122f),
          displayMode = OdometerDisplayMode.TECH_GLOW,
          backgroundStyle = OdometerBackgroundStyle.WHITE,
          layout = CardLayoutSolver.DEFAULT_ODOMETER,
          isMoving = false,
          isResizing = false,
          isNeonAccent = true,
          isMaximized = false,
          showOptions = true,
          availWidthPx = 1280f,
          availHeightPx = 720f,
          minWidthPx = 220f,
          minHeightPx = 140f,
          onChangeDisplayMode = {},
          onChangeBackgroundStyle = {},
          onResetTrip = {},
          onToggleMaximize = {},
          onOpenOptions = {},
          onCloseOptions = {},
          onBringToFront = {},
          onRequestGpsPermission = {},
          onStartMove = {},
          onDragMove = { _, _ -> },
          onEndMove = {},
          onStartResize = {},
          onDragResize = { _, _ -> },
          onEndResize = {},
          onResetLayout = {},
          onRemoveCard = {}
        )
      }
    }

    composeTestRule.mainClock.advanceTimeByFrame()
    composeTestRule.onNodeWithTag("odometer_tech_glow_display").assertExists()
    composeTestRule.onNodeWithTag("odometer_tech_glow_speed_value").assertExists()
    composeTestRule.onNodeWithTag("odometer_bg_black").assertExists()
    composeTestRule.onNodeWithTag("odometer_bg_white").assertExists()
    composeTestRule.onNodeWithTag("odometer_bg_midnight_blue").assertExists()
  }

  @Test
  fun `cloud link validator and qr pairing payload round trip cleanly`() {
    assertTrue(com.example.launcher.CloudLinkValidator.isValidPin("482913"))
    assertFalse(com.example.launcher.CloudLinkValidator.isValidPin("12345"))
    assertFalse(com.example.launcher.CloudLinkValidator.isValidPin("ab1234"))
    assertEquals("482913", com.example.launcher.CloudLinkValidator.sanitizePinInput("48a2-91 39"))
    assertEquals("482  913", com.example.launcher.CloudLinkValidator.formatPinSpaced("482913"))

    val generated = com.example.launcher.CloudLinkValidator.generateSixDigitPin()
    assertTrue(com.example.launcher.CloudLinkValidator.isValidPin(generated))

    val original = com.example.launcher.QrPairingPayload(
      pin = "482913",
      wifiIp = "10.234.31.31",
      wifiPort = 47471,
      btName = "jeep android bt",
      btAddress = "AA:BB:CC:DD:EE:FF",
      projectId = "gen-lang-client-0872075370",
      databaseId = "ai-studio-android-velo-44568c59-7a2f-4b2a-be21-b9c79f0f522d"
    )
    val json = original.toCompactJson()
    val parsed = com.example.launcher.QrPairingPayload.parse(json)
    assertNotNull(parsed)
    assertEquals(original, parsed)
    assertEquals(null, com.example.launcher.QrPairingPayload.parse("not-json"))
    assertEquals(null, com.example.launcher.QrPairingPayload.parse("""{"pin":"12"}"""))

    val bmp = com.example.launcher.QrCodeGenerator.generateImageBitmap(json, sizePx = 256)
    assertNotNull(bmp)
    assertEquals(256, bmp!!.width)
    assertEquals(256, bmp.height)
  }
}
