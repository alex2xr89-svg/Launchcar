package com.example.launcher

import android.content.Context
import com.example.ui.CardLayoutSolver
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.MusicVisualizerStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Snapshot of every user-customizable preference on the head unit, including
 * card positions/sizes/visibility, colors, transparency, photos synced from
 * Velo Link, wallpaper, equalizer, odometer style, apps, and voice assistant.
 */
data class DriverProfileSnapshot(
    val themeMode: LauncherThemeMode = LauncherThemeMode.OLED,
    val accentStyle: LauncherAccentStyle = LauncherAccentStyle.NORMAL_TEAL,
    val backgroundStyle: LauncherBackgroundStyle = LauncherBackgroundStyle.THEME_GLOW,
    val customWallpaperPath: String = "",
    val musicVisualizerStyle: MusicVisualizerStyle = MusicVisualizerStyle.BARS,
    val showIcons: Boolean = true,
    val autoLaunchSingleMatch: Boolean = false,
    val use24HourClock: Boolean = true,
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val showPlayerCard: Boolean = true,
    val showMapsCard: Boolean = true,
    val showAndroidAutoCard: Boolean = true,
    val showOdometerCard: Boolean = true,
    val showNotificationsCard: Boolean = false,
    val showEqualizerCard: Boolean = false,
    val showClockCard: Boolean = true,
    val showPhotosCard: Boolean = true,
    val androidAutoPackage: String = "",
    val androidAutoLaunchMode: AndroidAutoLaunchMode = AndroidAutoLaunchMode.FULLSCREEN,
    val odometerDisplayMode: OdometerDisplayMode = OdometerDisplayMode.TECH_GLOW,
    val odometerBackgroundStyle: OdometerBackgroundStyle = OdometerBackgroundStyle.SYSTEM,
    val playerWidthFraction: Float = CardLayoutSolver.DEFAULT_PLAYER.widthFraction,
    val playerHeightFraction: Float = CardLayoutSolver.DEFAULT_PLAYER.heightFraction,
    val playerPosXFraction: Float = CardLayoutSolver.DEFAULT_PLAYER.posXFraction,
    val playerPosYFraction: Float = CardLayoutSolver.DEFAULT_PLAYER.posYFraction,
    val mapsWidthFraction: Float = CardLayoutSolver.DEFAULT_MAPS.widthFraction,
    val mapsHeightFraction: Float = CardLayoutSolver.DEFAULT_MAPS.heightFraction,
    val mapsPosXFraction: Float = CardLayoutSolver.DEFAULT_MAPS.posXFraction,
    val mapsPosYFraction: Float = CardLayoutSolver.DEFAULT_MAPS.posYFraction,
    val androidAutoWidthFraction: Float = CardLayoutSolver.DEFAULT_ANDROID_AUTO.widthFraction,
    val androidAutoHeightFraction: Float = CardLayoutSolver.DEFAULT_ANDROID_AUTO.heightFraction,
    val androidAutoPosXFraction: Float = CardLayoutSolver.DEFAULT_ANDROID_AUTO.posXFraction,
    val androidAutoPosYFraction: Float = CardLayoutSolver.DEFAULT_ANDROID_AUTO.posYFraction,
    val odometerWidthFraction: Float = CardLayoutSolver.DEFAULT_ODOMETER.widthFraction,
    val odometerHeightFraction: Float = CardLayoutSolver.DEFAULT_ODOMETER.heightFraction,
    val odometerPosXFraction: Float = CardLayoutSolver.DEFAULT_ODOMETER.posXFraction,
    val odometerPosYFraction: Float = CardLayoutSolver.DEFAULT_ODOMETER.posYFraction,
    val notificationsWidthFraction: Float = CardLayoutSolver.DEFAULT_NOTIFICATIONS.widthFraction,
    val notificationsHeightFraction: Float = CardLayoutSolver.DEFAULT_NOTIFICATIONS.heightFraction,
    val notificationsPosXFraction: Float = CardLayoutSolver.DEFAULT_NOTIFICATIONS.posXFraction,
    val notificationsPosYFraction: Float = CardLayoutSolver.DEFAULT_NOTIFICATIONS.posYFraction,
    val equalizerWidthFraction: Float = CardLayoutSolver.DEFAULT_EQUALIZER.widthFraction,
    val equalizerHeightFraction: Float = CardLayoutSolver.DEFAULT_EQUALIZER.heightFraction,
    val equalizerPosXFraction: Float = CardLayoutSolver.DEFAULT_EQUALIZER.posXFraction,
    val equalizerPosYFraction: Float = CardLayoutSolver.DEFAULT_EQUALIZER.posYFraction,
    val clockWidthFraction: Float = CardLayoutSolver.DEFAULT_CLOCK.widthFraction,
    val clockHeightFraction: Float = CardLayoutSolver.DEFAULT_CLOCK.heightFraction,
    val clockPosXFraction: Float = CardLayoutSolver.DEFAULT_CLOCK.posXFraction,
    val clockPosYFraction: Float = CardLayoutSolver.DEFAULT_CLOCK.posYFraction,
    val photosWidthFraction: Float = CardLayoutSolver.DEFAULT_PHOTOS.widthFraction,
    val photosHeightFraction: Float = CardLayoutSolver.DEFAULT_PHOTOS.heightFraction,
    val photosPosXFraction: Float = CardLayoutSolver.DEFAULT_PHOTOS.posXFraction,
    val photosPosYFraction: Float = CardLayoutSolver.DEFAULT_PHOTOS.posYFraction,
    val photoPathsRaw: String = "",
    val photoIntervalSeconds: Int = PhotoRepository.DEFAULT_INTERVAL_SECONDS,
    val photosPaused: Boolean = false,
    val eqEnabled: Boolean = true,
    val eqPresetId: String = EqualizerPreset.FLAT.id,
    val eqBandLevelsRaw: String = "",
    val eqBassBoostPercent: Int = 0,
    val uiScale: Float = 1.0f,
    val cardOpacity: Float = LauncherSettingsState.DEFAULT_CARD_OPACITY,
    val gpsSourceMode: GpsSourceMode = GpsSourceMode.PHONE_PRIORITY,
    val assistantName: String = WakeWordMatcher.DEFAULT_NAME,
    val assistantWakeWordEnabled: Boolean = false,
    val assistantOfflineOnly: Boolean = false
) {
    val photoCount: Int
        get() = PhotoRepository.parseStoredPhotoList(photoPathsRaw).size

    val visibleCardCount: Int
        get() = listOf(
            showPlayerCard,
            showMapsCard,
            showAndroidAutoCard,
            showOdometerCard,
            showNotificationsCard,
            showEqualizerCard,
            showClockCard,
            showPhotosCard
        ).count { it }

    fun referencedMediaPaths(): Set<String> = buildSet {
        addAll(PhotoRepository.parseStoredPhotoList(photoPathsRaw))
        if (customWallpaperPath.isNotBlank()) add(customWallpaperPath.trim())
    }
}

data class DriverProfile(
    val id: String,
    val name: String,
    val avatarColorHex: Long,
    val snapshot: DriverProfileSnapshot,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val initials: String
        get() {
            val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            return when {
                parts.isEmpty() -> "U"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts[0].first()}${parts[1].first()}".uppercase()
            }
        }
}

data class DriverProfilesState(
    val profiles: List<DriverProfile> = emptyList(),
    val activeProfileId: String = ""
) {
    val activeProfile: DriverProfile?
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    fun referencedMediaPaths(excludeProfileId: String? = null): Set<String> = buildSet {
        profiles.forEach { profile ->
            if (profile.id != excludeProfileId) {
                addAll(profile.snapshot.referencedMediaPaths())
            }
        }
    }
}

class DriverProfileRepository(private val context: Context) {

    private val storageFile: File by lazy {
        File(context.filesDir, FILE_NAME)
    }

    suspend fun loadOrCreate(initialSettings: LauncherSettingsState): DriverProfilesState =
        withContext(Dispatchers.IO) {
            val loaded = runCatching {
                if (!storageFile.exists() || !storageFile.isFile) null
                else parseState(storageFile.readText(Charsets.UTF_8))
            }.getOrNull()

            if (loaded != null && loaded.profiles.isNotEmpty()) {
                val safeActive = if (loaded.profiles.any { it.id == loaded.activeProfileId }) {
                    loaded.activeProfileId
                } else {
                    loaded.profiles.first().id
                }
                return@withContext loaded.copy(activeProfileId = safeActive)
            }

            val defaultProfile = DriverProfile(
                id = DEFAULT_PROFILE_ID,
                name = DEFAULT_PROFILE_NAME,
                avatarColorHex = PROFILE_COLORS.first(),
                snapshot = extractSnapshot(initialSettings),
                updatedAtMs = System.currentTimeMillis()
            )
            val created = DriverProfilesState(
                profiles = listOf(defaultProfile),
                activeProfileId = defaultProfile.id
            )
            saveInternal(created)
            created
        }

    suspend fun save(state: DriverProfilesState) = withContext(Dispatchers.IO) {
        saveInternal(state)
    }

    private fun saveInternal(state: DriverProfilesState) {
        runCatching {
            val tmpFile = File(storageFile.parentFile, "$FILE_NAME.tmp")
            val json = serializeState(state)
            tmpFile.writeText(json, Charsets.UTF_8)
            if (storageFile.exists()) storageFile.delete()
            if (!tmpFile.renameTo(storageFile)) {
                storageFile.writeText(json, Charsets.UTF_8)
                tmpFile.delete()
            }
        }
    }

    companion object {
        private const val FILE_NAME = "velo_driver_profiles.json"
        const val DEFAULT_PROFILE_ID = "default_driver"
        const val DEFAULT_PROFILE_NAME = "Conductor 1"
        const val MAX_PROFILE_NAME_LENGTH = 24
        const val MAX_PROFILES = 12

        val PROFILE_COLORS: List<Long> = listOf(
            0xFF2DD4BF, // Teal
            0xFF38BDF8, // Sky
            0xFF4ADE80, // Emerald
            0xFFFBBF24, // Amber
            0xFFA78BFA, // Violet
            0xFFFB7185  // Rose
        )

        fun sanitizeProfileName(raw: String): String {
            val cleaned = raw.trim().replace(Regex("\\s+"), " ").take(MAX_PROFILE_NAME_LENGTH)
            return cleaned.ifBlank { "Conductor" }
        }

        fun generateProfileId(): String = "driver_${UUID.randomUUID().toString().take(12)}"

        fun extractSnapshot(s: LauncherSettingsState): DriverProfileSnapshot = DriverProfileSnapshot(
            themeMode = s.themeMode,
            accentStyle = s.accentStyle,
            backgroundStyle = s.backgroundStyle,
            customWallpaperPath = s.customWallpaperPath,
            musicVisualizerStyle = s.musicVisualizerStyle,
            showIcons = s.showIcons,
            autoLaunchSingleMatch = s.autoLaunchSingleMatch,
            use24HourClock = s.use24HourClock,
            pinnedPackages = s.pinnedPackages,
            hiddenPackages = s.hiddenPackages,
            showPlayerCard = s.showPlayerCard,
            showMapsCard = s.showMapsCard,
            showAndroidAutoCard = s.showAndroidAutoCard,
            showOdometerCard = s.showOdometerCard,
            showNotificationsCard = s.showNotificationsCard,
            showEqualizerCard = s.showEqualizerCard,
            showClockCard = s.showClockCard,
            showPhotosCard = s.showPhotosCard,
            androidAutoPackage = s.androidAutoPackage,
            androidAutoLaunchMode = s.androidAutoLaunchMode,
            odometerDisplayMode = s.odometerDisplayMode,
            odometerBackgroundStyle = s.odometerBackgroundStyle,
            playerWidthFraction = s.playerWidthFraction,
            playerHeightFraction = s.playerHeightFraction,
            playerPosXFraction = s.playerPosXFraction,
            playerPosYFraction = s.playerPosYFraction,
            mapsWidthFraction = s.mapsWidthFraction,
            mapsHeightFraction = s.mapsHeightFraction,
            mapsPosXFraction = s.mapsPosXFraction,
            mapsPosYFraction = s.mapsPosYFraction,
            androidAutoWidthFraction = s.androidAutoWidthFraction,
            androidAutoHeightFraction = s.androidAutoHeightFraction,
            androidAutoPosXFraction = s.androidAutoPosXFraction,
            androidAutoPosYFraction = s.androidAutoPosYFraction,
            odometerWidthFraction = s.odometerWidthFraction,
            odometerHeightFraction = s.odometerHeightFraction,
            odometerPosXFraction = s.odometerPosXFraction,
            odometerPosYFraction = s.odometerPosYFraction,
            notificationsWidthFraction = s.notificationsWidthFraction,
            notificationsHeightFraction = s.notificationsHeightFraction,
            notificationsPosXFraction = s.notificationsPosXFraction,
            notificationsPosYFraction = s.notificationsPosYFraction,
            equalizerWidthFraction = s.equalizerWidthFraction,
            equalizerHeightFraction = s.equalizerHeightFraction,
            equalizerPosXFraction = s.equalizerPosXFraction,
            equalizerPosYFraction = s.equalizerPosYFraction,
            clockWidthFraction = s.clockWidthFraction,
            clockHeightFraction = s.clockHeightFraction,
            clockPosXFraction = s.clockPosXFraction,
            clockPosYFraction = s.clockPosYFraction,
            photosWidthFraction = s.photosWidthFraction,
            photosHeightFraction = s.photosHeightFraction,
            photosPosXFraction = s.photosPosXFraction,
            photosPosYFraction = s.photosPosYFraction,
            photoPathsRaw = s.photoPathsRaw,
            photoIntervalSeconds = s.photoIntervalSeconds,
            photosPaused = s.photosPaused,
            eqEnabled = s.eqEnabled,
            eqPresetId = s.eqPresetId,
            eqBandLevelsRaw = s.eqBandLevelsRaw,
            eqBassBoostPercent = s.eqBassBoostPercent,
            uiScale = s.uiScale,
            cardOpacity = s.cardOpacity,
            gpsSourceMode = s.gpsSourceMode,
            assistantName = s.assistantName,
            assistantWakeWordEnabled = s.assistantWakeWordEnabled,
            assistantOfflineOnly = s.assistantOfflineOnly
        )

        internal fun serializeState(state: DriverProfilesState): String {
            val root = JSONObject()
            root.put("activeProfileId", state.activeProfileId)
            val arr = JSONArray()
            state.profiles.forEach { profile ->
                val obj = JSONObject()
                obj.put("id", profile.id)
                obj.put("name", profile.name)
                obj.put("avatarColorHex", profile.avatarColorHex)
                obj.put("updatedAtMs", profile.updatedAtMs)
                obj.put("snapshot", serializeSnapshot(profile.snapshot))
                arr.put(obj)
            }
            root.put("profiles", arr)
            return root.toString()
        }

        internal fun parseState(raw: String): DriverProfilesState? {
            if (raw.isBlank()) return null
            val root = JSONObject(raw)
            val activeId = root.optString("activeProfileId", "")
            val arr = root.optJSONArray("profiles") ?: return null
            val profiles = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    if (id.isEmpty()) continue
                    val name = sanitizeProfileName(obj.optString("name", DEFAULT_PROFILE_NAME))
                    val color = obj.optLong("avatarColorHex", PROFILE_COLORS[i % PROFILE_COLORS.size])
                    val updatedAt = obj.optLong("updatedAtMs", 0L)
                    val snapObj = obj.optJSONObject("snapshot") ?: JSONObject()
                    add(
                        DriverProfile(
                            id = id,
                            name = name,
                            avatarColorHex = color,
                            snapshot = parseSnapshot(snapObj),
                            updatedAtMs = updatedAt
                        )
                    )
                }
            }
            if (profiles.isEmpty()) return null
            return DriverProfilesState(profiles = profiles, activeProfileId = activeId)
        }

        private fun serializeSnapshot(s: DriverProfileSnapshot): JSONObject = JSONObject().apply {
            put("themeMode", s.themeMode.storageKey)
            put("accentStyle", s.accentStyle.storageKey)
            put("backgroundStyle", s.backgroundStyle.storageKey)
            put("customWallpaperPath", s.customWallpaperPath)
            put("musicVisualizerStyle", s.musicVisualizerStyle.storageKey)
            put("showIcons", s.showIcons)
            put("autoLaunchSingleMatch", s.autoLaunchSingleMatch)
            put("use24HourClock", s.use24HourClock)
            put("pinnedPackages", JSONArray(s.pinnedPackages))
            put("hiddenPackages", JSONArray(s.hiddenPackages.toList()))
            put("showPlayerCard", s.showPlayerCard)
            put("showMapsCard", s.showMapsCard)
            put("showAndroidAutoCard", s.showAndroidAutoCard)
            put("showOdometerCard", s.showOdometerCard)
            put("showNotificationsCard", s.showNotificationsCard)
            put("showEqualizerCard", s.showEqualizerCard)
            put("showClockCard", s.showClockCard)
            put("showPhotosCard", s.showPhotosCard)
            put("androidAutoPackage", s.androidAutoPackage)
            put("androidAutoLaunchMode", s.androidAutoLaunchMode.key)
            put("odometerDisplayMode", s.odometerDisplayMode.storageKey)
            put("odometerBackgroundStyle", s.odometerBackgroundStyle.storageKey)
            put("playerW", s.playerWidthFraction.toDouble())
            put("playerH", s.playerHeightFraction.toDouble())
            put("playerX", s.playerPosXFraction.toDouble())
            put("playerY", s.playerPosYFraction.toDouble())
            put("mapsW", s.mapsWidthFraction.toDouble())
            put("mapsH", s.mapsHeightFraction.toDouble())
            put("mapsX", s.mapsPosXFraction.toDouble())
            put("mapsY", s.mapsPosYFraction.toDouble())
            put("aaW", s.androidAutoWidthFraction.toDouble())
            put("aaH", s.androidAutoHeightFraction.toDouble())
            put("aaX", s.androidAutoPosXFraction.toDouble())
            put("aaY", s.androidAutoPosYFraction.toDouble())
            put("odoW", s.odometerWidthFraction.toDouble())
            put("odoH", s.odometerHeightFraction.toDouble())
            put("odoX", s.odometerPosXFraction.toDouble())
            put("odoY", s.odometerPosYFraction.toDouble())
            put("notifW", s.notificationsWidthFraction.toDouble())
            put("notifH", s.notificationsHeightFraction.toDouble())
            put("notifX", s.notificationsPosXFraction.toDouble())
            put("notifY", s.notificationsPosYFraction.toDouble())
            put("eqW", s.equalizerWidthFraction.toDouble())
            put("eqH", s.equalizerHeightFraction.toDouble())
            put("eqX", s.equalizerPosXFraction.toDouble())
            put("eqY", s.equalizerPosYFraction.toDouble())
            put("clockW", s.clockWidthFraction.toDouble())
            put("clockH", s.clockHeightFraction.toDouble())
            put("clockX", s.clockPosXFraction.toDouble())
            put("clockY", s.clockPosYFraction.toDouble())
            put("photosW", s.photosWidthFraction.toDouble())
            put("photosH", s.photosHeightFraction.toDouble())
            put("photosX", s.photosPosXFraction.toDouble())
            put("photosY", s.photosPosYFraction.toDouble())
            put("photoPathsRaw", s.photoPathsRaw)
            put("photoIntervalSeconds", s.photoIntervalSeconds)
            put("photosPaused", s.photosPaused)
            put("eqEnabled", s.eqEnabled)
            put("eqPresetId", s.eqPresetId)
            put("eqBandLevelsRaw", s.eqBandLevelsRaw)
            put("eqBassBoostPercent", s.eqBassBoostPercent)
            put("uiScale", s.uiScale.toDouble())
            put("cardOpacity", s.cardOpacity.toDouble())
            put("gpsSourceMode", s.gpsSourceMode.key)
            put("assistantName", s.assistantName)
            put("assistantWakeWordEnabled", s.assistantWakeWordEnabled)
            put("assistantOfflineOnly", s.assistantOfflineOnly)
        }

        private fun parseSnapshot(j: JSONObject): DriverProfileSnapshot {
            fun optFloat(key: String, default: Float, min: Float, max: Float): Float {
                val raw = j.optDouble(key, default.toDouble())
                return if (raw.isFinite()) raw.toFloat().coerceIn(min, max) else default
            }
            fun optStringList(key: String): List<String> {
                val arr = j.optJSONArray(key) ?: return emptyList()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i, "").trim()
                        if (v.isNotEmpty()) add(v)
                    }
                }
            }
            return DriverProfileSnapshot(
                themeMode = LauncherThemeMode.fromKey(j.optString("themeMode", LauncherThemeMode.OLED.storageKey)),
                accentStyle = LauncherAccentStyle.fromKey(j.optString("accentStyle", LauncherAccentStyle.NORMAL_TEAL.storageKey)),
                backgroundStyle = LauncherBackgroundStyle.fromKey(j.optString("backgroundStyle", LauncherBackgroundStyle.THEME_GLOW.storageKey)),
                customWallpaperPath = j.optString("customWallpaperPath", ""),
                musicVisualizerStyle = MusicVisualizerStyle.fromKey(j.optString("musicVisualizerStyle", MusicVisualizerStyle.BARS.storageKey)),
                showIcons = j.optBoolean("showIcons", true),
                autoLaunchSingleMatch = j.optBoolean("autoLaunchSingleMatch", false),
                use24HourClock = j.optBoolean("use24HourClock", true),
                pinnedPackages = optStringList("pinnedPackages"),
                hiddenPackages = optStringList("hiddenPackages").toSet(),
                showPlayerCard = j.optBoolean("showPlayerCard", true),
                showMapsCard = j.optBoolean("showMapsCard", true),
                showAndroidAutoCard = j.optBoolean("showAndroidAutoCard", true),
                showOdometerCard = j.optBoolean("showOdometerCard", true),
                showNotificationsCard = j.optBoolean("showNotificationsCard", false),
                showEqualizerCard = j.optBoolean("showEqualizerCard", false),
                showClockCard = j.optBoolean("showClockCard", true),
                showPhotosCard = j.optBoolean("showPhotosCard", true),
                androidAutoPackage = j.optString("androidAutoPackage", ""),
                androidAutoLaunchMode = AndroidAutoLaunchMode.fromKey(j.optString("androidAutoLaunchMode", AndroidAutoLaunchMode.FULLSCREEN.key)),
                odometerDisplayMode = OdometerDisplayMode.fromKey(j.optString("odometerDisplayMode", OdometerDisplayMode.TECH_GLOW.storageKey)),
                odometerBackgroundStyle = OdometerBackgroundStyle.fromKey(j.optString("odometerBackgroundStyle", OdometerBackgroundStyle.SYSTEM.storageKey)),
                playerWidthFraction = optFloat("playerW", CardLayoutSolver.DEFAULT_PLAYER.widthFraction, 0.18f, 1f),
                playerHeightFraction = optFloat("playerH", CardLayoutSolver.DEFAULT_PLAYER.heightFraction, 0.18f, 1f),
                playerPosXFraction = optFloat("playerX", CardLayoutSolver.DEFAULT_PLAYER.posXFraction, 0f, 1f),
                playerPosYFraction = optFloat("playerY", CardLayoutSolver.DEFAULT_PLAYER.posYFraction, 0f, 1f),
                mapsWidthFraction = optFloat("mapsW", CardLayoutSolver.DEFAULT_MAPS.widthFraction, 0.18f, 1f),
                mapsHeightFraction = optFloat("mapsH", CardLayoutSolver.DEFAULT_MAPS.heightFraction, 0.18f, 1f),
                mapsPosXFraction = optFloat("mapsX", CardLayoutSolver.DEFAULT_MAPS.posXFraction, 0f, 1f),
                mapsPosYFraction = optFloat("mapsY", CardLayoutSolver.DEFAULT_MAPS.posYFraction, 0f, 1f),
                androidAutoWidthFraction = optFloat("aaW", CardLayoutSolver.DEFAULT_ANDROID_AUTO.widthFraction, 0.18f, 1f),
                androidAutoHeightFraction = optFloat("aaH", CardLayoutSolver.DEFAULT_ANDROID_AUTO.heightFraction, 0.18f, 1f),
                androidAutoPosXFraction = optFloat("aaX", CardLayoutSolver.DEFAULT_ANDROID_AUTO.posXFraction, 0f, 1f),
                androidAutoPosYFraction = optFloat("aaY", CardLayoutSolver.DEFAULT_ANDROID_AUTO.posYFraction, 0f, 1f),
                odometerWidthFraction = optFloat("odoW", CardLayoutSolver.DEFAULT_ODOMETER.widthFraction, 0.18f, 1f),
                odometerHeightFraction = optFloat("odoH", CardLayoutSolver.DEFAULT_ODOMETER.heightFraction, 0.18f, 1f),
                odometerPosXFraction = optFloat("odoX", CardLayoutSolver.DEFAULT_ODOMETER.posXFraction, 0f, 1f),
                odometerPosYFraction = optFloat("odoY", CardLayoutSolver.DEFAULT_ODOMETER.posYFraction, 0f, 1f),
                notificationsWidthFraction = optFloat("notifW", CardLayoutSolver.DEFAULT_NOTIFICATIONS.widthFraction, 0.18f, 1f),
                notificationsHeightFraction = optFloat("notifH", CardLayoutSolver.DEFAULT_NOTIFICATIONS.heightFraction, 0.18f, 1f),
                notificationsPosXFraction = optFloat("notifX", CardLayoutSolver.DEFAULT_NOTIFICATIONS.posXFraction, 0f, 1f),
                notificationsPosYFraction = optFloat("notifY", CardLayoutSolver.DEFAULT_NOTIFICATIONS.posYFraction, 0f, 1f),
                equalizerWidthFraction = optFloat("eqW", CardLayoutSolver.DEFAULT_EQUALIZER.widthFraction, 0.18f, 1f),
                equalizerHeightFraction = optFloat("eqH", CardLayoutSolver.DEFAULT_EQUALIZER.heightFraction, 0.18f, 1f),
                equalizerPosXFraction = optFloat("eqX", CardLayoutSolver.DEFAULT_EQUALIZER.posXFraction, 0f, 1f),
                equalizerPosYFraction = optFloat("eqY", CardLayoutSolver.DEFAULT_EQUALIZER.posYFraction, 0f, 1f),
                clockWidthFraction = optFloat("clockW", CardLayoutSolver.DEFAULT_CLOCK.widthFraction, 0.18f, 1f),
                clockHeightFraction = optFloat("clockH", CardLayoutSolver.DEFAULT_CLOCK.heightFraction, 0.18f, 1f),
                clockPosXFraction = optFloat("clockX", CardLayoutSolver.DEFAULT_CLOCK.posXFraction, 0f, 1f),
                clockPosYFraction = optFloat("clockY", CardLayoutSolver.DEFAULT_CLOCK.posYFraction, 0f, 1f),
                photosWidthFraction = optFloat("photosW", CardLayoutSolver.DEFAULT_PHOTOS.widthFraction, 0.18f, 1f),
                photosHeightFraction = optFloat("photosH", CardLayoutSolver.DEFAULT_PHOTOS.heightFraction, 0.18f, 1f),
                photosPosXFraction = optFloat("photosX", CardLayoutSolver.DEFAULT_PHOTOS.posXFraction, 0f, 1f),
                photosPosYFraction = optFloat("photosY", CardLayoutSolver.DEFAULT_PHOTOS.posYFraction, 0f, 1f),
                photoPathsRaw = j.optString("photoPathsRaw", ""),
                photoIntervalSeconds = PhotoRepository.clampIntervalSeconds(
                    j.optInt("photoIntervalSeconds", PhotoRepository.DEFAULT_INTERVAL_SECONDS)
                ),
                photosPaused = j.optBoolean("photosPaused", false),
                eqEnabled = j.optBoolean("eqEnabled", true),
                eqPresetId = j.optString("eqPresetId", EqualizerPreset.FLAT.id),
                eqBandLevelsRaw = j.optString("eqBandLevelsRaw", ""),
                eqBassBoostPercent = j.optInt("eqBassBoostPercent", 0).coerceIn(0, 100),
                uiScale = optFloat("uiScale", 1.0f, 0.8f, 1.4f),
                cardOpacity = LauncherSettingsState.clampCardOpacity(
                    optFloat("cardOpacity", LauncherSettingsState.DEFAULT_CARD_OPACITY, 0f, 1f)
                ),
                gpsSourceMode = GpsSourceMode.fromKey(j.optString("gpsSourceMode", GpsSourceMode.PHONE_PRIORITY.key)),
                assistantName = WakeWordMatcher.sanitizeName(j.optString("assistantName", WakeWordMatcher.DEFAULT_NAME)),
                assistantWakeWordEnabled = j.optBoolean("assistantWakeWordEnabled", false),
                assistantOfflineOnly = j.optBoolean("assistantOfflineOnly", false)
            )
        }
    }
}
