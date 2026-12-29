package com.example.launcher

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.CardLayoutSolver
import com.example.ui.DashboardCard
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.MusicVisualizerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.veloDataStore by preferencesDataStore(name = "velo_launcher_prefs")

data class LauncherSettingsState(
    val themeMode: LauncherThemeMode = LauncherThemeMode.OLED,
    val accentStyle: LauncherAccentStyle = LauncherAccentStyle.NORMAL_TEAL,
    val backgroundStyle: LauncherBackgroundStyle = LauncherBackgroundStyle.THEME_GLOW,
    val customWallpaperPath: String = "",
    val musicVisualizerStyle: MusicVisualizerStyle = MusicVisualizerStyle.BARS,
    val showIcons: Boolean = true,
    val autoLaunchSingleMatch: Boolean = false,
    val use24HourClock: Boolean = true,
    val startOnBoot: Boolean = true,
    val lastBootTimestamp: Long = 0L,
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val pinsInitialized: Boolean = false,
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
    val photoIntervalSeconds: Int = 10,
    val photosPaused: Boolean = false,
    val eqEnabled: Boolean = true,
    val eqPresetId: String = EqualizerPreset.FLAT.id,
    val eqBandLevelsRaw: String = "",
    val eqBassBoostPercent: Int = 0,
    val odometerTotalKm: Double = 0.0,
    val uiScale: Float = 1.0f,
    val cardOpacity: Float = DEFAULT_CARD_OPACITY,
    val companionRole: CompanionDeviceRole = CompanionDeviceRole.CAR_RECEIVER,
    val companionWifiHost: String = "",
    val companionBtAddress: String = "",
    val companionCloudPin: String = "",
    val companionHotspotSsid: String = "",
    val gpsSourceMode: GpsSourceMode = GpsSourceMode.PHONE_PRIORITY,
    val assistantName: String = WakeWordMatcher.DEFAULT_NAME,
    val assistantWakeWordEnabled: Boolean = false,
    val assistantOfflineOnly: Boolean = false,
    val updateRepoSlug: String = AppUpdateRepository.DEFAULT_GITHUB_REPO
) {
    fun isCardVisible(card: DashboardCard): Boolean = when (card) {
        DashboardCard.PLAYER -> showPlayerCard
        DashboardCard.MAPS -> showMapsCard
        DashboardCard.ANDROID_AUTO -> showAndroidAutoCard
        DashboardCard.ODOMETER -> showOdometerCard
        DashboardCard.NOTIFICATIONS -> showNotificationsCard
        DashboardCard.EQUALIZER -> showEqualizerCard
        DashboardCard.CLOCK -> showClockCard
        DashboardCard.PHOTOS -> showPhotosCard
    }

    fun visibleCards(): List<DashboardCard> =
        DashboardCard.entries.filter { isCardVisible(it) }

    companion object {
        const val MIN_CARD_OPACITY = 0.0f
        const val MAX_CARD_OPACITY = 1.0f
        const val DEFAULT_CARD_OPACITY = 0.58f

        fun clampCardOpacity(opacity: Float): Float =
            opacity.coerceIn(MIN_CARD_OPACITY, MAX_CARD_OPACITY)

        fun transparencyFraction(cardOpacity: Float): Float =
            (1f - clampCardOpacity(cardOpacity)).coerceIn(0f, 1f)

        fun transparencyPercent(cardOpacity: Float): Int =
            kotlin.math.round(transparencyFraction(cardOpacity) * 100f).toInt()

        fun opacityFromTransparency(transparencyFraction: Float): Float =
            clampCardOpacity(1f - transparencyFraction.coerceIn(0f, 1f))
    }
}

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_STYLE = stringPreferencesKey("accent_style")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val MUSIC_VISUALIZER_STYLE = stringPreferencesKey("music_visualizer_style")
        val SHOW_ICONS = booleanPreferencesKey("show_icons")
        val AUTO_LAUNCH_SINGLE = booleanPreferencesKey("auto_launch_single")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val LAST_BOOT_TS = longPreferencesKey("last_boot_ts")
        val PINNED_PACKAGES_ORDERED = stringPreferencesKey("pinned_packages_ordered")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val PINS_INITIALIZED = booleanPreferencesKey("pins_initialized")
        val PLAYER_WIDTH_FRACTION = floatPreferencesKey("player_width_fraction")
        val PLAYER_HEIGHT_FRACTION = floatPreferencesKey("player_height_fraction")
        val PLAYER_POS_X_FRACTION = floatPreferencesKey("player_pos_x_fraction")
        val PLAYER_POS_Y_FRACTION = floatPreferencesKey("player_pos_y_fraction")
        val PLAYER_LAYOUT_CUSTOMIZED = booleanPreferencesKey("player_layout_customized")
        val MAPS_WIDTH_FRACTION = floatPreferencesKey("maps_width_fraction")
        val MAPS_HEIGHT_FRACTION = floatPreferencesKey("maps_height_fraction")
        val MAPS_POS_X_FRACTION = floatPreferencesKey("maps_pos_x_fraction")
        val MAPS_POS_Y_FRACTION = floatPreferencesKey("maps_pos_y_fraction")
        val MAPS_LAYOUT_CUSTOMIZED = booleanPreferencesKey("maps_layout_customized")
        val SHOW_ANDROID_AUTO_CARD = booleanPreferencesKey("show_android_auto_card")
        val ANDROID_AUTO_WIDTH_FRACTION = floatPreferencesKey("android_auto_width_fraction")
        val ANDROID_AUTO_HEIGHT_FRACTION = floatPreferencesKey("android_auto_height_fraction")
        val ANDROID_AUTO_POS_X_FRACTION = floatPreferencesKey("android_auto_pos_x_fraction")
        val ANDROID_AUTO_POS_Y_FRACTION = floatPreferencesKey("android_auto_pos_y_fraction")
        val ANDROID_AUTO_LAYOUT_CUSTOMIZED = booleanPreferencesKey("android_auto_layout_customized")
        val ANDROID_AUTO_PACKAGE = stringPreferencesKey("android_auto_package")
        val ANDROID_AUTO_LAUNCH_MODE = stringPreferencesKey("android_auto_launch_mode")
        val ODOMETER_WIDTH_FRACTION = floatPreferencesKey("odometer_width_fraction")
        val ODOMETER_HEIGHT_FRACTION = floatPreferencesKey("odometer_height_fraction")
        val ODOMETER_POS_X_FRACTION = floatPreferencesKey("odometer_pos_x_fraction")
        val ODOMETER_POS_Y_FRACTION = floatPreferencesKey("odometer_pos_y_fraction")
        val ODOMETER_LAYOUT_CUSTOMIZED = booleanPreferencesKey("odometer_layout_customized")
        val EQUALIZER_WIDTH_FRACTION = floatPreferencesKey("equalizer_width_fraction")
        val EQUALIZER_HEIGHT_FRACTION = floatPreferencesKey("equalizer_height_fraction")
        val EQUALIZER_POS_X_FRACTION = floatPreferencesKey("equalizer_pos_x_fraction")
        val EQUALIZER_POS_Y_FRACTION = floatPreferencesKey("equalizer_pos_y_fraction")
        val EQUALIZER_LAYOUT_CUSTOMIZED = booleanPreferencesKey("equalizer_layout_customized")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET_ID = stringPreferencesKey("eq_preset_id")
        val EQ_BAND_LEVELS_MB = stringPreferencesKey("eq_band_levels_mb")
        val EQ_BASS_BOOST_PERCENT = intPreferencesKey("eq_bass_boost_percent")
        val SHOW_PLAYER_CARD = booleanPreferencesKey("show_player_card")
        val SHOW_MAPS_CARD = booleanPreferencesKey("show_maps_card")
        val SHOW_ODOMETER_CARD = booleanPreferencesKey("show_odometer_card")
        val SHOW_NOTIFICATIONS_CARD = booleanPreferencesKey("show_notifications_card")
        val NOTIFICATIONS_WIDTH_FRACTION = floatPreferencesKey("notifications_width_fraction")
        val NOTIFICATIONS_HEIGHT_FRACTION = floatPreferencesKey("notifications_height_fraction")
        val NOTIFICATIONS_POS_X_FRACTION = floatPreferencesKey("notifications_pos_x_fraction")
        val NOTIFICATIONS_POS_Y_FRACTION = floatPreferencesKey("notifications_pos_y_fraction")
        val NOTIFICATIONS_LAYOUT_CUSTOMIZED = booleanPreferencesKey("notifications_layout_customized")
        val SHOW_EQUALIZER_CARD = booleanPreferencesKey("show_equalizer_card")
        val SHOW_CLOCK_CARD = booleanPreferencesKey("show_clock_card")
        val CLOCK_WIDTH_FRACTION = floatPreferencesKey("clock_width_fraction")
        val CLOCK_HEIGHT_FRACTION = floatPreferencesKey("clock_height_fraction")
        val CLOCK_POS_X_FRACTION = floatPreferencesKey("clock_pos_x_fraction")
        val CLOCK_POS_Y_FRACTION = floatPreferencesKey("clock_pos_y_fraction")
        val CLOCK_LAYOUT_CUSTOMIZED = booleanPreferencesKey("clock_layout_customized")
        val SHOW_PHOTOS_CARD = booleanPreferencesKey("show_photos_card")
        val PHOTOS_WIDTH_FRACTION = floatPreferencesKey("photos_width_fraction")
        val PHOTOS_HEIGHT_FRACTION = floatPreferencesKey("photos_height_fraction")
        val PHOTOS_POS_X_FRACTION = floatPreferencesKey("photos_pos_x_fraction")
        val PHOTOS_POS_Y_FRACTION = floatPreferencesKey("photos_pos_y_fraction")
        val PHOTOS_LAYOUT_CUSTOMIZED = booleanPreferencesKey("photos_layout_customized")
        val PHOTO_PATHS_RAW = stringPreferencesKey("photo_paths_raw")
        val PHOTO_INTERVAL_SECONDS = intPreferencesKey("photo_interval_seconds")
        val PHOTOS_PAUSED = booleanPreferencesKey("photos_paused")
        val ODOMETER_DISPLAY_MODE = stringPreferencesKey("odometer_display_mode")
        val ODOMETER_BACKGROUND_STYLE = stringPreferencesKey("odometer_background_style")
        val ODOMETER_TOTAL_METERS = longPreferencesKey("odometer_total_meters")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val CARD_OPACITY = floatPreferencesKey("card_opacity")
        val COMPANION_ROLE = stringPreferencesKey("companion_role")
        val COMPANION_WIFI_HOST = stringPreferencesKey("companion_wifi_host")
        val COMPANION_BT_ADDRESS = stringPreferencesKey("companion_bt_address")
        val COMPANION_CLOUD_PIN = stringPreferencesKey("companion_cloud_pin")
        val COMPANION_HOTSPOT_SSID = stringPreferencesKey("companion_hotspot_ssid")
        val GPS_SOURCE_MODE = stringPreferencesKey("gps_source_mode")
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val ASSISTANT_WAKE_WORD_ENABLED = booleanPreferencesKey("assistant_wake_word_enabled")
        val ASSISTANT_OFFLINE_ONLY = booleanPreferencesKey("assistant_offline_only")
        val UPDATE_REPO_SLUG = stringPreferencesKey("update_repo_slug")
    }

    val settingsFlow: Flow<LauncherSettingsState> = context.veloDataStore.data.map { prefs ->
        val rawPins = prefs[Keys.PINNED_PACKAGES_ORDERED].orEmpty()
        val pinnedList = if (rawPins.isBlank()) {
            emptyList()
        } else {
            rawPins.split("|").filter { it.isNotBlank() }
        }
        val playerCustomized = prefs[Keys.PLAYER_LAYOUT_CUSTOMIZED] ?: false
        val playerW = if (playerCustomized) {
            (prefs[Keys.PLAYER_WIDTH_FRACTION] ?: CardLayoutSolver.DEFAULT_PLAYER.widthFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_PLAYER.widthFraction
        }
        val playerH = if (playerCustomized) {
            (prefs[Keys.PLAYER_HEIGHT_FRACTION] ?: CardLayoutSolver.DEFAULT_PLAYER.heightFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_PLAYER.heightFraction
        }
        val playerX = if (playerCustomized) {
            (prefs[Keys.PLAYER_POS_X_FRACTION] ?: CardLayoutSolver.DEFAULT_PLAYER.posXFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_PLAYER.posXFraction
        }
        val playerY = if (playerCustomized) {
            (prefs[Keys.PLAYER_POS_Y_FRACTION] ?: CardLayoutSolver.DEFAULT_PLAYER.posYFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_PLAYER.posYFraction
        }

        val mapsCustomized = prefs[Keys.MAPS_LAYOUT_CUSTOMIZED] ?: false
        val mapsW = if (mapsCustomized) {
            (prefs[Keys.MAPS_WIDTH_FRACTION] ?: CardLayoutSolver.DEFAULT_MAPS.widthFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_MAPS.widthFraction
        }
        val mapsH = if (mapsCustomized) {
            (prefs[Keys.MAPS_HEIGHT_FRACTION] ?: CardLayoutSolver.DEFAULT_MAPS.heightFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_MAPS.heightFraction
        }
        val mapsX = if (mapsCustomized) {
            (prefs[Keys.MAPS_POS_X_FRACTION] ?: CardLayoutSolver.DEFAULT_MAPS.posXFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_MAPS.posXFraction
        }
        val mapsY = if (mapsCustomized) {
            (prefs[Keys.MAPS_POS_Y_FRACTION] ?: CardLayoutSolver.DEFAULT_MAPS.posYFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_MAPS.posYFraction
        }

        val aaCustomized = prefs[Keys.ANDROID_AUTO_LAYOUT_CUSTOMIZED] ?: false
        val aaW = if (aaCustomized) {
            (prefs[Keys.ANDROID_AUTO_WIDTH_FRACTION] ?: CardLayoutSolver.DEFAULT_ANDROID_AUTO.widthFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_ANDROID_AUTO.widthFraction
        }
        val aaH = if (aaCustomized) {
            (prefs[Keys.ANDROID_AUTO_HEIGHT_FRACTION] ?: CardLayoutSolver.DEFAULT_ANDROID_AUTO.heightFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_ANDROID_AUTO.heightFraction
        }
        val aaX = if (aaCustomized) {
            (prefs[Keys.ANDROID_AUTO_POS_X_FRACTION] ?: CardLayoutSolver.DEFAULT_ANDROID_AUTO.posXFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_ANDROID_AUTO.posXFraction
        }
        val aaY = if (aaCustomized) {
            (prefs[Keys.ANDROID_AUTO_POS_Y_FRACTION] ?: CardLayoutSolver.DEFAULT_ANDROID_AUTO.posYFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_ANDROID_AUTO.posYFraction
        }

        val odoCustomized = prefs[Keys.ODOMETER_LAYOUT_CUSTOMIZED] ?: false
        val odoW = if (odoCustomized) {
            (prefs[Keys.ODOMETER_WIDTH_FRACTION] ?: CardLayoutSolver.DEFAULT_ODOMETER.widthFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_ODOMETER.widthFraction
        }
        val odoH = if (odoCustomized) {
            (prefs[Keys.ODOMETER_HEIGHT_FRACTION] ?: CardLayoutSolver.DEFAULT_ODOMETER.heightFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_ODOMETER.heightFraction
        }
        val odoX = if (odoCustomized) {
            (prefs[Keys.ODOMETER_POS_X_FRACTION] ?: CardLayoutSolver.DEFAULT_ODOMETER.posXFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_ODOMETER.posXFraction
        }
        val odoY = if (odoCustomized) {
            (prefs[Keys.ODOMETER_POS_Y_FRACTION] ?: CardLayoutSolver.DEFAULT_ODOMETER.posYFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_ODOMETER.posYFraction
        }

        val notifCustomized = prefs[Keys.NOTIFICATIONS_LAYOUT_CUSTOMIZED] ?: false
        val notifW = if (notifCustomized) {
            (prefs[Keys.NOTIFICATIONS_WIDTH_FRACTION] ?: CardLayoutSolver.DEFAULT_NOTIFICATIONS.widthFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_NOTIFICATIONS.widthFraction
        }
        val notifH = if (notifCustomized) {
            (prefs[Keys.NOTIFICATIONS_HEIGHT_FRACTION] ?: CardLayoutSolver.DEFAULT_NOTIFICATIONS.heightFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_NOTIFICATIONS.heightFraction
        }
        val notifX = if (notifCustomized) {
            (prefs[Keys.NOTIFICATIONS_POS_X_FRACTION] ?: CardLayoutSolver.DEFAULT_NOTIFICATIONS.posXFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_NOTIFICATIONS.posXFraction
        }
        val notifY = if (notifCustomized) {
            (prefs[Keys.NOTIFICATIONS_POS_Y_FRACTION] ?: CardLayoutSolver.DEFAULT_NOTIFICATIONS.posYFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_NOTIFICATIONS.posYFraction
        }

        val eqCustomized = prefs[Keys.EQUALIZER_LAYOUT_CUSTOMIZED] ?: false
        val eqW = if (eqCustomized) {
            (prefs[Keys.EQUALIZER_WIDTH_FRACTION] ?: CardLayoutSolver.DEFAULT_EQUALIZER.widthFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_EQUALIZER.widthFraction
        }
        val eqH = if (eqCustomized) {
            (prefs[Keys.EQUALIZER_HEIGHT_FRACTION] ?: CardLayoutSolver.DEFAULT_EQUALIZER.heightFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_EQUALIZER.heightFraction
        }
        val eqX = if (eqCustomized) {
            (prefs[Keys.EQUALIZER_POS_X_FRACTION] ?: CardLayoutSolver.DEFAULT_EQUALIZER.posXFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_EQUALIZER.posXFraction
        }
        val eqY = if (eqCustomized) {
            (prefs[Keys.EQUALIZER_POS_Y_FRACTION] ?: CardLayoutSolver.DEFAULT_EQUALIZER.posYFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_EQUALIZER.posYFraction
        }

        val clockCustomized = prefs[Keys.CLOCK_LAYOUT_CUSTOMIZED] ?: false
        val clockW = if (clockCustomized) {
            (prefs[Keys.CLOCK_WIDTH_FRACTION] ?: CardLayoutSolver.DEFAULT_CLOCK.widthFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_CLOCK.widthFraction
        }
        val clockH = if (clockCustomized) {
            (prefs[Keys.CLOCK_HEIGHT_FRACTION] ?: CardLayoutSolver.DEFAULT_CLOCK.heightFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_CLOCK.heightFraction
        }
        val clockX = if (clockCustomized) {
            (prefs[Keys.CLOCK_POS_X_FRACTION] ?: CardLayoutSolver.DEFAULT_CLOCK.posXFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_CLOCK.posXFraction
        }
        val clockY = if (clockCustomized) {
            (prefs[Keys.CLOCK_POS_Y_FRACTION] ?: CardLayoutSolver.DEFAULT_CLOCK.posYFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_CLOCK.posYFraction
        }

        val photosCustomized = prefs[Keys.PHOTOS_LAYOUT_CUSTOMIZED] ?: false
        val photosW = if (photosCustomized) {
            (prefs[Keys.PHOTOS_WIDTH_FRACTION] ?: CardLayoutSolver.DEFAULT_PHOTOS.widthFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_PHOTOS.widthFraction
        }
        val photosH = if (photosCustomized) {
            (prefs[Keys.PHOTOS_HEIGHT_FRACTION] ?: CardLayoutSolver.DEFAULT_PHOTOS.heightFraction).coerceIn(0.18f, 1.0f)
        } else {
            CardLayoutSolver.DEFAULT_PHOTOS.heightFraction
        }
        val photosX = if (photosCustomized) {
            (prefs[Keys.PHOTOS_POS_X_FRACTION] ?: CardLayoutSolver.DEFAULT_PHOTOS.posXFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_PHOTOS.posXFraction
        }
        val photosY = if (photosCustomized) {
            (prefs[Keys.PHOTOS_POS_Y_FRACTION] ?: CardLayoutSolver.DEFAULT_PHOTOS.posYFraction).coerceIn(0f, 1f)
        } else {
            CardLayoutSolver.DEFAULT_PHOTOS.posYFraction
        }

        val totalMeters = (prefs[Keys.ODOMETER_TOTAL_METERS] ?: 0L).coerceAtLeast(0L)

        LauncherSettingsState(
            themeMode = LauncherThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            accentStyle = LauncherAccentStyle.fromKey(prefs[Keys.ACCENT_STYLE]),
            backgroundStyle = LauncherBackgroundStyle.fromKey(prefs[Keys.BACKGROUND_STYLE]),
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH].orEmpty(),
            musicVisualizerStyle = MusicVisualizerStyle.fromKey(prefs[Keys.MUSIC_VISUALIZER_STYLE]),
            showIcons = prefs[Keys.SHOW_ICONS] ?: true,
            autoLaunchSingleMatch = prefs[Keys.AUTO_LAUNCH_SINGLE] ?: false,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: true,
            startOnBoot = prefs[Keys.START_ON_BOOT] ?: true,
            lastBootTimestamp = prefs[Keys.LAST_BOOT_TS] ?: 0L,
            pinnedPackages = pinnedList,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            pinsInitialized = prefs[Keys.PINS_INITIALIZED] ?: false,
            showPlayerCard = prefs[Keys.SHOW_PLAYER_CARD] ?: true,
            showMapsCard = prefs[Keys.SHOW_MAPS_CARD] ?: true,
            showAndroidAutoCard = prefs[Keys.SHOW_ANDROID_AUTO_CARD] ?: true,
            showOdometerCard = prefs[Keys.SHOW_ODOMETER_CARD] ?: true,
            showNotificationsCard = false,
            showEqualizerCard = false,
            showClockCard = prefs[Keys.SHOW_CLOCK_CARD] ?: true,
            showPhotosCard = prefs[Keys.SHOW_PHOTOS_CARD] ?: true,
            androidAutoPackage = prefs[Keys.ANDROID_AUTO_PACKAGE].orEmpty(),
            androidAutoLaunchMode = AndroidAutoLaunchMode.fromKey(prefs[Keys.ANDROID_AUTO_LAUNCH_MODE]),
            odometerDisplayMode = OdometerDisplayMode.fromKey(prefs[Keys.ODOMETER_DISPLAY_MODE]),
            odometerBackgroundStyle = OdometerBackgroundStyle.fromKey(prefs[Keys.ODOMETER_BACKGROUND_STYLE]),
            playerWidthFraction = playerW,
            playerHeightFraction = playerH,
            playerPosXFraction = playerX,
            playerPosYFraction = playerY,
            mapsWidthFraction = mapsW,
            mapsHeightFraction = mapsH,
            mapsPosXFraction = mapsX,
            mapsPosYFraction = mapsY,
            androidAutoWidthFraction = aaW,
            androidAutoHeightFraction = aaH,
            androidAutoPosXFraction = aaX,
            androidAutoPosYFraction = aaY,
            odometerWidthFraction = odoW,
            odometerHeightFraction = odoH,
            odometerPosXFraction = odoX,
            odometerPosYFraction = odoY,
            notificationsWidthFraction = notifW,
            notificationsHeightFraction = notifH,
            notificationsPosXFraction = notifX,
            notificationsPosYFraction = notifY,
            equalizerWidthFraction = eqW,
            equalizerHeightFraction = eqH,
            equalizerPosXFraction = eqX,
            equalizerPosYFraction = eqY,
            clockWidthFraction = clockW,
            clockHeightFraction = clockH,
            clockPosXFraction = clockX,
            clockPosYFraction = clockY,
            photosWidthFraction = photosW,
            photosHeightFraction = photosH,
            photosPosXFraction = photosX,
            photosPosYFraction = photosY,
            photoPathsRaw = prefs[Keys.PHOTO_PATHS_RAW].orEmpty(),
            photoIntervalSeconds = PhotoRepository.clampIntervalSeconds(
                prefs[Keys.PHOTO_INTERVAL_SECONDS] ?: PhotoRepository.DEFAULT_INTERVAL_SECONDS
            ),
            photosPaused = prefs[Keys.PHOTOS_PAUSED] ?: false,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqPresetId = prefs[Keys.EQ_PRESET_ID] ?: EqualizerPreset.FLAT.id,
            eqBandLevelsRaw = prefs[Keys.EQ_BAND_LEVELS_MB].orEmpty(),
            eqBassBoostPercent = (prefs[Keys.EQ_BASS_BOOST_PERCENT] ?: 0).coerceIn(0, 100),
            odometerTotalKm = totalMeters / 1000.0,
            uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.55f, 1.25f),
            cardOpacity = LauncherSettingsState.clampCardOpacity(
                prefs[Keys.CARD_OPACITY] ?: LauncherSettingsState.DEFAULT_CARD_OPACITY
            ),
            companionRole = CompanionDeviceRole.fromKey(prefs[Keys.COMPANION_ROLE]),
            companionWifiHost = prefs[Keys.COMPANION_WIFI_HOST].orEmpty(),
            companionBtAddress = prefs[Keys.COMPANION_BT_ADDRESS].orEmpty(),
            companionCloudPin = prefs[Keys.COMPANION_CLOUD_PIN].orEmpty(),
            companionHotspotSsid = prefs[Keys.COMPANION_HOTSPOT_SSID].orEmpty(),
            gpsSourceMode = GpsSourceMode.fromKey(prefs[Keys.GPS_SOURCE_MODE]),
            assistantName = WakeWordMatcher.sanitizeName(prefs[Keys.ASSISTANT_NAME].orEmpty()),
            assistantWakeWordEnabled = prefs[Keys.ASSISTANT_WAKE_WORD_ENABLED] ?: false,
            assistantOfflineOnly = prefs[Keys.ASSISTANT_OFFLINE_ONLY] ?: false,
            updateRepoSlug = AppUpdateRepository.normalizeRepoSlug(prefs[Keys.UPDATE_REPO_SLUG])
        )
    }

    suspend fun getSnapshot(): LauncherSettingsState = settingsFlow.first()

    suspend fun setThemeMode(mode: LauncherThemeMode) {
        context.veloDataStore.edit { it[Keys.THEME_MODE] = mode.storageKey }
    }

    suspend fun setAccentStyle(style: LauncherAccentStyle) {
        context.veloDataStore.edit { it[Keys.ACCENT_STYLE] = style.storageKey }
    }

    suspend fun setBackgroundStyle(style: LauncherBackgroundStyle) {
        context.veloDataStore.edit { it[Keys.BACKGROUND_STYLE] = style.storageKey }
    }

    suspend fun setCustomWallpaperPath(path: String) {
        context.veloDataStore.edit { it[Keys.CUSTOM_WALLPAPER_PATH] = path }
    }

    suspend fun setMusicVisualizerStyle(style: MusicVisualizerStyle) {
        context.veloDataStore.edit { it[Keys.MUSIC_VISUALIZER_STYLE] = style.storageKey }
    }

    suspend fun setUiScale(scale: Float) {
        context.veloDataStore.edit { it[Keys.UI_SCALE] = scale.coerceIn(0.55f, 1.25f) }
    }

    suspend fun setCardOpacity(opacity: Float) {
        context.veloDataStore.edit {
            it[Keys.CARD_OPACITY] = LauncherSettingsState.clampCardOpacity(opacity)
        }
    }

    suspend fun setShowIcons(enabled: Boolean) {
        context.veloDataStore.edit { it[Keys.SHOW_ICONS] = enabled }
    }

    suspend fun setAutoLaunchSingleMatch(enabled: Boolean) {
        context.veloDataStore.edit { it[Keys.AUTO_LAUNCH_SINGLE] = enabled }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        context.veloDataStore.edit { it[Keys.USE_24H_CLOCK] = enabled }
    }

    suspend fun setStartOnBoot(enabled: Boolean) {
        context.veloDataStore.edit { it[Keys.START_ON_BOOT] = enabled }
    }

    suspend fun recordBootTimestamp(timestampMillis: Long) {
        context.veloDataStore.edit { it[Keys.LAST_BOOT_TS] = timestampMillis }
    }

    suspend fun initializeDefaultPins(packages: List<String>) {
        context.veloDataStore.edit { prefs ->
            if (prefs[Keys.PINS_INITIALIZED] != true) {
                prefs[Keys.PINNED_PACKAGES_ORDERED] = packages.distinct().joinToString("|")
                prefs[Keys.PINS_INITIALIZED] = true
            }
        }
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.veloDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES_ORDERED]
                .orEmpty()
                .split("|")
                .filter { it.isNotBlank() }
                .toMutableList()

            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                if (current.size >= 9) {
                    current.removeAt(0)
                }
                current.add(packageName)
            }
            prefs[Keys.PINNED_PACKAGES_ORDERED] = current.joinToString("|")
            prefs[Keys.PINS_INITIALIZED] = true
        }
    }

    suspend fun hidePackage(packageName: String) {
        context.veloDataStore.edit { prefs ->
            val hidden = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            hidden.add(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = hidden

            val pinned = prefs[Keys.PINNED_PACKAGES_ORDERED]
                .orEmpty()
                .split("|")
                .filter { it.isNotBlank() && it != packageName }
            prefs[Keys.PINNED_PACKAGES_ORDERED] = pinned.joinToString("|")
        }
    }

    suspend fun unhidePackage(packageName: String) {
        context.veloDataStore.edit { prefs ->
            val hidden = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            hidden.remove(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = hidden
        }
    }

    suspend fun setPlayerCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PLAYER_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.PLAYER_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PLAYER_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PLAYER_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.PLAYER_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetPlayerCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PLAYER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.PLAYER_WIDTH_FRACTION] = CardLayoutSolver.DEFAULT_PLAYER.widthFraction
            prefs[Keys.PLAYER_HEIGHT_FRACTION] = CardLayoutSolver.DEFAULT_PLAYER.heightFraction
            prefs[Keys.PLAYER_POS_X_FRACTION] = CardLayoutSolver.DEFAULT_PLAYER.posXFraction
            prefs[Keys.PLAYER_POS_Y_FRACTION] = CardLayoutSolver.DEFAULT_PLAYER.posYFraction
        }
    }

    suspend fun setMapsCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.MAPS_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.MAPS_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.MAPS_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.MAPS_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.MAPS_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetMapsCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.MAPS_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.MAPS_WIDTH_FRACTION] = CardLayoutSolver.DEFAULT_MAPS.widthFraction
            prefs[Keys.MAPS_HEIGHT_FRACTION] = CardLayoutSolver.DEFAULT_MAPS.heightFraction
            prefs[Keys.MAPS_POS_X_FRACTION] = CardLayoutSolver.DEFAULT_MAPS.posXFraction
            prefs[Keys.MAPS_POS_Y_FRACTION] = CardLayoutSolver.DEFAULT_MAPS.posYFraction
        }
    }

    suspend fun setAndroidAutoCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ANDROID_AUTO_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.ANDROID_AUTO_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.ANDROID_AUTO_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.ANDROID_AUTO_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.ANDROID_AUTO_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetAndroidAutoCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ANDROID_AUTO_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.ANDROID_AUTO_WIDTH_FRACTION] = CardLayoutSolver.DEFAULT_ANDROID_AUTO.widthFraction
            prefs[Keys.ANDROID_AUTO_HEIGHT_FRACTION] = CardLayoutSolver.DEFAULT_ANDROID_AUTO.heightFraction
            prefs[Keys.ANDROID_AUTO_POS_X_FRACTION] = CardLayoutSolver.DEFAULT_ANDROID_AUTO.posXFraction
            prefs[Keys.ANDROID_AUTO_POS_Y_FRACTION] = CardLayoutSolver.DEFAULT_ANDROID_AUTO.posYFraction
        }
    }

    suspend fun setAndroidAutoPackage(packageName: String) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ANDROID_AUTO_PACKAGE] = packageName.trim()
        }
    }

    suspend fun setAndroidAutoLaunchMode(mode: AndroidAutoLaunchMode) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ANDROID_AUTO_LAUNCH_MODE] = mode.key
        }
    }

    suspend fun setOdometerCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ODOMETER_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.ODOMETER_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.ODOMETER_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.ODOMETER_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.ODOMETER_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetOdometerCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ODOMETER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.ODOMETER_WIDTH_FRACTION] = CardLayoutSolver.DEFAULT_ODOMETER.widthFraction
            prefs[Keys.ODOMETER_HEIGHT_FRACTION] = CardLayoutSolver.DEFAULT_ODOMETER.heightFraction
            prefs[Keys.ODOMETER_POS_X_FRACTION] = CardLayoutSolver.DEFAULT_ODOMETER.posXFraction
            prefs[Keys.ODOMETER_POS_Y_FRACTION] = CardLayoutSolver.DEFAULT_ODOMETER.posYFraction
        }
    }

    suspend fun setNotificationsCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.NOTIFICATIONS_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.NOTIFICATIONS_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.NOTIFICATIONS_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.NOTIFICATIONS_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetNotificationsCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.NOTIFICATIONS_WIDTH_FRACTION] = CardLayoutSolver.DEFAULT_NOTIFICATIONS.widthFraction
            prefs[Keys.NOTIFICATIONS_HEIGHT_FRACTION] = CardLayoutSolver.DEFAULT_NOTIFICATIONS.heightFraction
            prefs[Keys.NOTIFICATIONS_POS_X_FRACTION] = CardLayoutSolver.DEFAULT_NOTIFICATIONS.posXFraction
            prefs[Keys.NOTIFICATIONS_POS_Y_FRACTION] = CardLayoutSolver.DEFAULT_NOTIFICATIONS.posYFraction
        }
    }

    suspend fun setEqualizerCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.EQUALIZER_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.EQUALIZER_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.EQUALIZER_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.EQUALIZER_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.EQUALIZER_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetEqualizerCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.EQUALIZER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.EQUALIZER_WIDTH_FRACTION] = CardLayoutSolver.DEFAULT_EQUALIZER.widthFraction
            prefs[Keys.EQUALIZER_HEIGHT_FRACTION] = CardLayoutSolver.DEFAULT_EQUALIZER.heightFraction
            prefs[Keys.EQUALIZER_POS_X_FRACTION] = CardLayoutSolver.DEFAULT_EQUALIZER.posXFraction
            prefs[Keys.EQUALIZER_POS_Y_FRACTION] = CardLayoutSolver.DEFAULT_EQUALIZER.posYFraction
        }
    }

    suspend fun setClockCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.CLOCK_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.CLOCK_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.CLOCK_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.CLOCK_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.CLOCK_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetClockCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.CLOCK_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.CLOCK_WIDTH_FRACTION] = CardLayoutSolver.DEFAULT_CLOCK.widthFraction
            prefs[Keys.CLOCK_HEIGHT_FRACTION] = CardLayoutSolver.DEFAULT_CLOCK.heightFraction
            prefs[Keys.CLOCK_POS_X_FRACTION] = CardLayoutSolver.DEFAULT_CLOCK.posXFraction
            prefs[Keys.CLOCK_POS_Y_FRACTION] = CardLayoutSolver.DEFAULT_CLOCK.posYFraction
        }
    }

    suspend fun setPhotosCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PHOTOS_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.PHOTOS_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PHOTOS_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PHOTOS_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.PHOTOS_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetPhotosCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PHOTOS_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.PHOTOS_WIDTH_FRACTION] = CardLayoutSolver.DEFAULT_PHOTOS.widthFraction
            prefs[Keys.PHOTOS_HEIGHT_FRACTION] = CardLayoutSolver.DEFAULT_PHOTOS.heightFraction
            prefs[Keys.PHOTOS_POS_X_FRACTION] = CardLayoutSolver.DEFAULT_PHOTOS.posXFraction
            prefs[Keys.PHOTOS_POS_Y_FRACTION] = CardLayoutSolver.DEFAULT_PHOTOS.posYFraction
        }
    }

    suspend fun setPhotoPaths(paths: List<String>) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PHOTO_PATHS_RAW] = PhotoRepository.serializePhotoList(paths)
        }
    }

    suspend fun setPhotoIntervalSeconds(seconds: Int) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PHOTO_INTERVAL_SECONDS] = PhotoRepository.clampIntervalSeconds(seconds)
        }
    }

    suspend fun setPhotosPaused(paused: Boolean) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PHOTOS_PAUSED] = paused
        }
    }

    suspend fun setEqualizerAudioConfig(
        enabled: Boolean,
        presetId: String,
        bandLevelsMb: List<Int>,
        bassBoostPercent: Int
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = enabled
            prefs[Keys.EQ_PRESET_ID] = presetId
            prefs[Keys.EQ_BAND_LEVELS_MB] = CarEqualizerRepository.serializeBandLevels(bandLevelsMb)
            prefs[Keys.EQ_BASS_BOOST_PERCENT] = bassBoostPercent.coerceIn(0, 100)
        }
    }

    suspend fun setCardVisible(card: DashboardCard, visible: Boolean) {
        context.veloDataStore.edit { prefs ->
            when (card) {
                DashboardCard.PLAYER -> prefs[Keys.SHOW_PLAYER_CARD] = visible
                DashboardCard.MAPS -> prefs[Keys.SHOW_MAPS_CARD] = visible
                DashboardCard.ANDROID_AUTO -> prefs[Keys.SHOW_ANDROID_AUTO_CARD] = visible
                DashboardCard.ODOMETER -> prefs[Keys.SHOW_ODOMETER_CARD] = visible
                DashboardCard.NOTIFICATIONS -> prefs[Keys.SHOW_NOTIFICATIONS_CARD] = visible
                DashboardCard.EQUALIZER -> prefs[Keys.SHOW_EQUALIZER_CARD] = visible
                DashboardCard.CLOCK -> prefs[Keys.SHOW_CLOCK_CARD] = visible
                DashboardCard.PHOTOS -> prefs[Keys.SHOW_PHOTOS_CARD] = visible
            }
        }
    }

    suspend fun setOdometerDisplayMode(mode: OdometerDisplayMode) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ODOMETER_DISPLAY_MODE] = mode.storageKey
        }
    }

    suspend fun setOdometerBackgroundStyle(style: OdometerBackgroundStyle) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ODOMETER_BACKGROUND_STYLE] = style.storageKey
        }
    }

    suspend fun resetAllCardsAndLayouts() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.SHOW_PLAYER_CARD] = true
            prefs[Keys.SHOW_MAPS_CARD] = true
            prefs[Keys.SHOW_ANDROID_AUTO_CARD] = true
            prefs[Keys.SHOW_ODOMETER_CARD] = true
            prefs[Keys.SHOW_NOTIFICATIONS_CARD] = false
            prefs[Keys.SHOW_EQUALIZER_CARD] = false
            prefs[Keys.SHOW_CLOCK_CARD] = true
            prefs[Keys.SHOW_PHOTOS_CARD] = true
            prefs[Keys.PLAYER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.MAPS_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.ANDROID_AUTO_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.ODOMETER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.NOTIFICATIONS_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.EQUALIZER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.CLOCK_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.PHOTOS_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.CARD_OPACITY] = LauncherSettingsState.DEFAULT_CARD_OPACITY
        }
    }

    suspend fun addOdometerMeters(deltaMeters: Long) {
        if (deltaMeters <= 0L) return
        context.veloDataStore.edit { prefs ->
            val current = (prefs[Keys.ODOMETER_TOTAL_METERS] ?: 0L).coerceAtLeast(0L)
            prefs[Keys.ODOMETER_TOTAL_METERS] = current + deltaMeters
        }
    }

    suspend fun setCompanionRole(role: CompanionDeviceRole) {
        context.veloDataStore.edit { it[Keys.COMPANION_ROLE] = role.key }
    }

    suspend fun setCompanionWifiHost(host: String) {
        context.veloDataStore.edit { it[Keys.COMPANION_WIFI_HOST] = host.trim() }
    }

    suspend fun setCompanionBtAddress(address: String) {
        context.veloDataStore.edit { it[Keys.COMPANION_BT_ADDRESS] = address.trim() }
    }

    suspend fun setCompanionCloudPin(pin: String) {
        context.veloDataStore.edit { it[Keys.COMPANION_CLOUD_PIN] = CloudLinkValidator.sanitizePinInput(pin) }
    }

    suspend fun setCompanionHotspotSsid(ssid: String) {
        context.veloDataStore.edit { it[Keys.COMPANION_HOTSPOT_SSID] = ssid.trim() }
    }

    suspend fun setGpsSourceMode(mode: GpsSourceMode) {
        context.veloDataStore.edit { it[Keys.GPS_SOURCE_MODE] = mode.key }
    }

    suspend fun setAssistantName(name: String) {
        val clean = WakeWordMatcher.sanitizeName(name)
        context.veloDataStore.edit { it[Keys.ASSISTANT_NAME] = clean }
    }

    suspend fun setAssistantWakeWordEnabled(enabled: Boolean) {
        context.veloDataStore.edit { it[Keys.ASSISTANT_WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setAssistantOfflineOnly(enabled: Boolean) {
        context.veloDataStore.edit { it[Keys.ASSISTANT_OFFLINE_ONLY] = enabled }
    }

    suspend fun setUpdateRepoSlug(slug: String) {
        val normalized = AppUpdateRepository.normalizeRepoSlug(slug)
        context.veloDataStore.edit { it[Keys.UPDATE_REPO_SLUG] = normalized }
    }

    suspend fun applyProfileSnapshot(snapshot: DriverProfileSnapshot) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = snapshot.themeMode.storageKey
            prefs[Keys.ACCENT_STYLE] = snapshot.accentStyle.storageKey
            prefs[Keys.BACKGROUND_STYLE] = snapshot.backgroundStyle.storageKey
            prefs[Keys.CUSTOM_WALLPAPER_PATH] = snapshot.customWallpaperPath
            prefs[Keys.MUSIC_VISUALIZER_STYLE] = snapshot.musicVisualizerStyle.storageKey
            prefs[Keys.SHOW_ICONS] = snapshot.showIcons
            prefs[Keys.AUTO_LAUNCH_SINGLE] = snapshot.autoLaunchSingleMatch
            prefs[Keys.USE_24H_CLOCK] = snapshot.use24HourClock
            prefs[Keys.PINNED_PACKAGES_ORDERED] = snapshot.pinnedPackages.joinToString("|")
            prefs[Keys.HIDDEN_PACKAGES] = snapshot.hiddenPackages

            prefs[Keys.SHOW_PLAYER_CARD] = snapshot.showPlayerCard
            prefs[Keys.SHOW_MAPS_CARD] = snapshot.showMapsCard
            prefs[Keys.SHOW_ANDROID_AUTO_CARD] = snapshot.showAndroidAutoCard
            prefs[Keys.SHOW_ODOMETER_CARD] = snapshot.showOdometerCard
            prefs[Keys.SHOW_NOTIFICATIONS_CARD] = snapshot.showNotificationsCard
            prefs[Keys.SHOW_EQUALIZER_CARD] = snapshot.showEqualizerCard
            prefs[Keys.SHOW_CLOCK_CARD] = snapshot.showClockCard
            prefs[Keys.SHOW_PHOTOS_CARD] = snapshot.showPhotosCard

            prefs[Keys.ANDROID_AUTO_PACKAGE] = snapshot.androidAutoPackage
            prefs[Keys.ANDROID_AUTO_LAUNCH_MODE] = snapshot.androidAutoLaunchMode.key
            prefs[Keys.ODOMETER_DISPLAY_MODE] = snapshot.odometerDisplayMode.storageKey
            prefs[Keys.ODOMETER_BACKGROUND_STYLE] = snapshot.odometerBackgroundStyle.storageKey

            prefs[Keys.PLAYER_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.PLAYER_WIDTH_FRACTION] = snapshot.playerWidthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PLAYER_HEIGHT_FRACTION] = snapshot.playerHeightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PLAYER_POS_X_FRACTION] = snapshot.playerPosXFraction.coerceIn(0f, 1f)
            prefs[Keys.PLAYER_POS_Y_FRACTION] = snapshot.playerPosYFraction.coerceIn(0f, 1f)

            prefs[Keys.MAPS_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.MAPS_WIDTH_FRACTION] = snapshot.mapsWidthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.MAPS_HEIGHT_FRACTION] = snapshot.mapsHeightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.MAPS_POS_X_FRACTION] = snapshot.mapsPosXFraction.coerceIn(0f, 1f)
            prefs[Keys.MAPS_POS_Y_FRACTION] = snapshot.mapsPosYFraction.coerceIn(0f, 1f)

            prefs[Keys.ANDROID_AUTO_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.ANDROID_AUTO_WIDTH_FRACTION] = snapshot.androidAutoWidthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.ANDROID_AUTO_HEIGHT_FRACTION] = snapshot.androidAutoHeightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.ANDROID_AUTO_POS_X_FRACTION] = snapshot.androidAutoPosXFraction.coerceIn(0f, 1f)
            prefs[Keys.ANDROID_AUTO_POS_Y_FRACTION] = snapshot.androidAutoPosYFraction.coerceIn(0f, 1f)

            prefs[Keys.ODOMETER_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.ODOMETER_WIDTH_FRACTION] = snapshot.odometerWidthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.ODOMETER_HEIGHT_FRACTION] = snapshot.odometerHeightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.ODOMETER_POS_X_FRACTION] = snapshot.odometerPosXFraction.coerceIn(0f, 1f)
            prefs[Keys.ODOMETER_POS_Y_FRACTION] = snapshot.odometerPosYFraction.coerceIn(0f, 1f)

            prefs[Keys.NOTIFICATIONS_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.NOTIFICATIONS_WIDTH_FRACTION] = snapshot.notificationsWidthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.NOTIFICATIONS_HEIGHT_FRACTION] = snapshot.notificationsHeightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.NOTIFICATIONS_POS_X_FRACTION] = snapshot.notificationsPosXFraction.coerceIn(0f, 1f)
            prefs[Keys.NOTIFICATIONS_POS_Y_FRACTION] = snapshot.notificationsPosYFraction.coerceIn(0f, 1f)

            prefs[Keys.EQUALIZER_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.EQUALIZER_WIDTH_FRACTION] = snapshot.equalizerWidthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.EQUALIZER_HEIGHT_FRACTION] = snapshot.equalizerHeightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.EQUALIZER_POS_X_FRACTION] = snapshot.equalizerPosXFraction.coerceIn(0f, 1f)
            prefs[Keys.EQUALIZER_POS_Y_FRACTION] = snapshot.equalizerPosYFraction.coerceIn(0f, 1f)

            prefs[Keys.CLOCK_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.CLOCK_WIDTH_FRACTION] = snapshot.clockWidthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.CLOCK_HEIGHT_FRACTION] = snapshot.clockHeightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.CLOCK_POS_X_FRACTION] = snapshot.clockPosXFraction.coerceIn(0f, 1f)
            prefs[Keys.CLOCK_POS_Y_FRACTION] = snapshot.clockPosYFraction.coerceIn(0f, 1f)

            prefs[Keys.PHOTOS_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.PHOTOS_WIDTH_FRACTION] = snapshot.photosWidthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PHOTOS_HEIGHT_FRACTION] = snapshot.photosHeightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PHOTOS_POS_X_FRACTION] = snapshot.photosPosXFraction.coerceIn(0f, 1f)
            prefs[Keys.PHOTOS_POS_Y_FRACTION] = snapshot.photosPosYFraction.coerceIn(0f, 1f)

            prefs[Keys.PHOTO_PATHS_RAW] = snapshot.photoPathsRaw
            prefs[Keys.PHOTO_INTERVAL_SECONDS] = PhotoRepository.clampIntervalSeconds(snapshot.photoIntervalSeconds)
            prefs[Keys.PHOTOS_PAUSED] = snapshot.photosPaused

            prefs[Keys.EQ_ENABLED] = snapshot.eqEnabled
            prefs[Keys.EQ_PRESET_ID] = snapshot.eqPresetId
            prefs[Keys.EQ_BAND_LEVELS_MB] = snapshot.eqBandLevelsRaw
            prefs[Keys.EQ_BASS_BOOST_PERCENT] = snapshot.eqBassBoostPercent.coerceIn(0, 100)

            prefs[Keys.UI_SCALE] = snapshot.uiScale.coerceIn(0.8f, 1.4f)
            prefs[Keys.CARD_OPACITY] = LauncherSettingsState.clampCardOpacity(snapshot.cardOpacity)
            prefs[Keys.GPS_SOURCE_MODE] = snapshot.gpsSourceMode.key
            prefs[Keys.ASSISTANT_NAME] = WakeWordMatcher.sanitizeName(snapshot.assistantName)
            prefs[Keys.ASSISTANT_WAKE_WORD_ENABLED] = snapshot.assistantWakeWordEnabled
            prefs[Keys.ASSISTANT_OFFLINE_ONLY] = snapshot.assistantOfflineOnly
        }
    }
}
