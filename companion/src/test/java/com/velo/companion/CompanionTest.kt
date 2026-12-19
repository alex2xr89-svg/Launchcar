package com.velo.companion

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.velo.companion.ui.CompanionConfigScreen
import com.velo.companion.ui.CompanionTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompanionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun protocolRoundTripMatchesStereoReceiverExpectations() {
        val media = VeloLinkPacket.MediaUpdate(
            title = "Midnight Run",
            artist = "Velo Synth",
            album = "Drive",
            positionMs = 45000L,
            durationMs = 190000L,
            isPlaying = true,
            playbackSpeed = 1.0f,
            sourceApp = "YouTube Music",
            artBase64 = "AQID"
        )
        val decodedMedia = VeloLinkProtocol.decode(VeloLinkProtocol.encode(media)) as VeloLinkPacket.MediaUpdate
        assertEquals(media.title, decodedMedia.title)
        assertEquals(media.artist, decodedMedia.artist)
        assertEquals(media.artBase64, decodedMedia.artBase64)

        val gps = VeloLinkPacket.GpsUpdate(
            latitude = 19.432608,
            longitude = -99.133209,
            speedKmh = 64.5f,
            accuracyMeters = 6,
            timestampMs = 123456789L
        )
        val decodedGps = VeloLinkProtocol.decode(VeloLinkProtocol.encode(gps)) as VeloLinkPacket.GpsUpdate
        assertEquals(gps.latitude, decodedGps.latitude, 0.0001)
        assertEquals(gps.speedKmh, decodedGps.speedKmh, 0.1f)

        val bat = VeloLinkPacket.BatteryUpdate(
            percent = 82,
            isCharging = true,
            pluggedSource = "usb",
            temperatureC = 31.5f,
            timestampMs = 999L
        )
        val decodedBat = VeloLinkProtocol.decode(VeloLinkProtocol.encode(bat)) as VeloLinkPacket.BatteryUpdate
        assertEquals(82, decodedBat.percent)
        assertTrue(decodedBat.isCharging)
        assertEquals("usb", decodedBat.pluggedSource)

        val cmd = VeloLinkPacket.RemoteCommand(action = VeloLinkProtocol.ACTION_NEXT, valueMs = 0L)
        val decodedCmd = VeloLinkProtocol.decode(VeloLinkProtocol.encode(cmd)) as VeloLinkPacket.RemoteCommand
        assertEquals(VeloLinkProtocol.ACTION_NEXT, decodedCmd.action)

        val cfg = VeloLinkPacket.SettingUpdate(
            key = VeloLinkProtocol.KEY_ACCENT_STYLE,
            value = "neon_green"
        )
        val decodedCfg = VeloLinkProtocol.decode(VeloLinkProtocol.encode(cfg)) as VeloLinkPacket.SettingUpdate
        assertEquals(VeloLinkProtocol.KEY_ACCENT_STYLE, decodedCfg.key)
        assertEquals("neon_green", decodedCfg.value)
    }

    @Test
    fun stereoConfigSerializesAllKeysAndUpdatesState() {
        val base = StereoDashboardConfig()
        val updated = base
            .withKeyValue(VeloLinkProtocol.KEY_ACCENT_STYLE, "neon_green")
            .withKeyValue(VeloLinkProtocol.KEY_ODOMETER_BG, "white")
            .withKeyValue(VeloLinkProtocol.KEY_SHOW_PHOTOS, "false")
        assertEquals("neon_green", updated.accentStyle)
        assertEquals("white", updated.odometerBg)
        assertFalse(updated.showPhotos)
        val map = updated.toSettingPairs().toMap()
        assertEquals("neon_green", map[VeloLinkProtocol.KEY_ACCENT_STYLE])
        assertEquals("white", map[VeloLinkProtocol.KEY_ODOMETER_BG])
        assertEquals("false", map[VeloLinkProtocol.KEY_SHOW_PHOTOS])
    }

    @Test
    fun chatBridgeFiltersSystemPlaceholders() {
        assertFalse(
            CompanionChatBridge.shouldAcceptNotification(
                sender = "WhatsApp",
                message = "Buscando mensajes nuevos...",
                isGroupSummary = false
            )
        )
        assertTrue(
            CompanionChatBridge.shouldAcceptNotification(
                sender = "Alex",
                message = "Ya voy llegando",
                isGroupSummary = false
            )
        )
    }

    @Test
    fun configScreenDisplaysControlsAndHandlesInteractions() {
        var serviceToggled = false
        var savedIp = ""
        var changedKey = ""
        var changedValue = ""

        composeTestRule.setContent {
            CompanionTheme {
                CompanionConfigScreen(
                    uiState = CompanionUiState(
                        config = CompanionConfig(serviceEnabled = true),
                        status = CompanionBridgeStatus(
                            isServiceRunning = true,
                            isWifiConnected = true,
                            discoveredCarHost = "192.168.43.1",
                            pairedBtDevices = listOf(PairedBtDevice("Velo Stereo", "00:11:22:33:44:55"))
                        ),
                        permissions = CompanionPermissionsState(
                            hasLocationPermission = true,
                            hasNotificationAccess = false
                        )
                    ),
                    onToggleService = { serviceToggled = true },
                    onSaveWifiHost = { savedIp = it },
                    onSelectBtDevice = {},
                    onRefreshDevices = {},
                    onToggleSendMedia = {},
                    onToggleSendGps = {},
                    onToggleSendBattery = {},
                    onToggleSendChat = {},
                    onToggleStartOnBoot = {},
                    onRequestNotificationAccess = {},
                    onRequestLocationPermission = {},
                    onRequestBluetoothPermission = {},
                    onRequestPostNotificationPermission = {},
                    onRequestBatteryOptimization = {},
                    onStereoSettingChanged = { k, v ->
                        changedKey = k
                        changedValue = v
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("companion_config_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("switch_service_enabled").assertIsDisplayed().performClick()
        assertTrue(serviceToggled)

        composeTestRule.onNodeWithTag("btn_use_detected_ip")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals("192.168.43.1", savedIp)

        // Switch to Stereo Dashboard Settings tab and select Neon Green accent
        composeTestRule.onNodeWithTag("tab_stereo_settings").performClick()
        composeTestRule.onNodeWithTag("stereo_accent_neon_green")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(VeloLinkProtocol.KEY_ACCENT_STYLE, changedKey)
        assertEquals("neon_green", changedValue)
    }
}
