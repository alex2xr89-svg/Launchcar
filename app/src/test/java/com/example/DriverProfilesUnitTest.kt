package com.example

import com.example.launcher.AndroidAutoLaunchMode
import com.example.launcher.DriverProfile
import com.example.launcher.DriverProfileRepository
import com.example.launcher.DriverProfileSnapshot
import com.example.launcher.DriverProfilesState
import com.example.launcher.GpsSourceMode
import com.example.launcher.OdometerBackgroundStyle
import com.example.launcher.OdometerDisplayMode
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.MusicVisualizerStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DriverProfilesUnitTest {

    @Test
    fun serializeAndParse_preservesLayoutPhotosColorsAndVeloLinkSettings() {
        val snapA = DriverProfileSnapshot(
            themeMode = LauncherThemeMode.DARK,
            accentStyle = LauncherAccentStyle.NORMAL_AMBER,
            backgroundStyle = LauncherBackgroundStyle.CUSTOM_PHOTO,
            customWallpaperPath = "/files/velo_wallpaper_a.jpg",
            musicVisualizerStyle = MusicVisualizerStyle.WAVE,
            cardOpacity = 0.42f,
            uiScale = 1.15f,
            use24HourClock = false,
            showEqualizerCard = true,
            showNotificationsCard = true,
            playerWidthFraction = 0.48f,
            playerHeightFraction = 0.52f,
            playerPosXFraction = 0.12f,
            playerPosYFraction = 0.85f,
            photoPathsRaw = "/files/velo_photos/sync_a_1.jpg|/files/velo_photos/sync_a_2.jpg",
            photoIntervalSeconds = 30,
            photosPaused = true,
            eqEnabled = true,
            eqPresetId = "rock",
            eqBandLevelsRaw = "100,200,0,-100,300",
            eqBassBoostPercent = 65,
            odometerDisplayMode = OdometerDisplayMode.ANALOG,
            odometerBackgroundStyle = OdometerBackgroundStyle.GRAPHITE,
            androidAutoPackage = "com.zjinnova.zlink5",
            androidAutoLaunchMode = AndroidAutoLaunchMode.SPLIT_SCREEN,
            gpsSourceMode = GpsSourceMode.CAR_LOCAL,
            assistantName = "Nova",
            assistantWakeWordEnabled = true,
            assistantOfflineOnly = true,
            pinnedPackages = listOf("com.spotify.music", "com.waze"),
            hiddenPackages = setOf("com.example.hidden")
        )
        val snapB = DriverProfileSnapshot(
            themeMode = LauncherThemeMode.LIGHT,
            accentStyle = LauncherAccentStyle.NORMAL_BLUE,
            cardOpacity = 0.75f,
            photoPathsRaw = "/files/velo_photos/sync_b_1.jpg"
        )
        val state = DriverProfilesState(
            profiles = listOf(
                DriverProfile("p1", "Alex", 0xFF2DD4BF, snapA, 1000L),
                DriverProfile("p2", "Maria", 0xFFFBBF24, snapB, 2000L)
            ),
            activeProfileId = "p2"
        )

        val json = DriverProfileRepository.serializeState(state)
        val parsed = DriverProfileRepository.parseState(json)
        assertNotNull(parsed)
        assertEquals("p2", parsed!!.activeProfileId)
        assertEquals(2, parsed.profiles.size)

        val restoredA = parsed.profiles[0].snapshot
        assertEquals(LauncherThemeMode.DARK, restoredA.themeMode)
        assertEquals(LauncherAccentStyle.NORMAL_AMBER, restoredA.accentStyle)
        assertEquals("/files/velo_wallpaper_a.jpg", restoredA.customWallpaperPath)
        assertEquals(0.42f, restoredA.cardOpacity, 0.001f)
        assertEquals(0.48f, restoredA.playerWidthFraction, 0.001f)
        assertEquals(0.85f, restoredA.playerPosYFraction, 0.001f)
        assertEquals(2, restoredA.photoCount)
        assertEquals(30, restoredA.photoIntervalSeconds)
        assertTrue(restoredA.photosPaused)
        assertEquals("rock", restoredA.eqPresetId)
        assertEquals(65, restoredA.eqBassBoostPercent)
        assertEquals("Nova", restoredA.assistantName)
        assertTrue(restoredA.assistantWakeWordEnabled)
        assertEquals(listOf("com.spotify.music", "com.waze"), restoredA.pinnedPackages)
        assertEquals(setOf("com.example.hidden"), restoredA.hiddenPackages)
    }

    @Test
    fun referencedMediaPaths_isolatesOtherProfilesPhotosAndWallpaper() {
        val state = DriverProfilesState(
            profiles = listOf(
                DriverProfile(
                    "p1",
                    "Alex",
                    0xFF2DD4BF,
                    DriverProfileSnapshot(
                        photoPathsRaw = "/p/a1.jpg|/p/shared.jpg",
                        customWallpaperPath = "/w/a.jpg"
                    )
                ),
                DriverProfile(
                    "p2",
                    "Maria",
                    0xFFFBBF24,
                    DriverProfileSnapshot(
                        photoPathsRaw = "/p/b1.jpg|/p/shared.jpg",
                        customWallpaperPath = "/w/b.jpg"
                    )
                )
            ),
            activeProfileId = "p1"
        )
        val protectedForP1 = state.referencedMediaPaths(excludeProfileId = "p1")
        assertTrue("/p/b1.jpg" in protectedForP1)
        assertTrue("/p/shared.jpg" in protectedForP1)
        assertTrue("/w/b.jpg" in protectedForP1)
        assertFalse("/p/a1.jpg" in protectedForP1)
        assertFalse("/w/a.jpg" in protectedForP1)
    }

    @Test
    fun sanitizeProfileName_andInitials_handleEdgeCases() {
        assertEquals("Conductor", DriverProfileRepository.sanitizeProfileName("   "))
        assertEquals("Alex R", DriverProfileRepository.sanitizeProfileName("  Alex   R  "))
        assertEquals(
            "AR",
            DriverProfile("id", "Alex Ruiz", 0xFF2DD4BF, DriverProfileSnapshot()).initials
        )
        assertEquals(
            "AL",
            DriverProfile("id", "Alex", 0xFF2DD4BF, DriverProfileSnapshot()).initials
        )
    }
}
