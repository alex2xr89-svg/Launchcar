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

        composeTestRule.setContent {
            CompanionTheme {
                CompanionConfigScreen(
                    uiState = CompanionUiState(
                        config = CompanionConfig(serviceEnabled = true),
                        status = CompanionBridgeStatus(
                            isServiceRunning = true,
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
                    onRequestBatteryOptimization = {}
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
    }
}
