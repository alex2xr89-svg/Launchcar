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
import com.example.ui.DashboardCard
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.veloDataStore by preferencesDataStore(name = "velo_launcher_prefs")

data class LauncherSettingsState(
    val themeMode: LauncherThemeMode = LauncherThemeMode.OLED,
    val accentStyle: LauncherAccentStyle = LauncherAccentStyle.NORMAL_TEAL,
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
    val showOdometerCard: Boolean = true,
    val showNotificationsCard: Boolean = true,
    val showPhoneBatteryCard: Boolean = true,
    val showEqualizerCard: Boolean = true,
    val showClockCard: Boolean = true,
    val showWeatherCard: Boolean = true,
    val showPhotosCard: Boolean = true,
    val odometerDisplayMode: OdometerDisplayMode = OdometerDisplayMode.ANALOG,
    val playerWidthFraction: Float = 0.31f,
    val playerHeightFraction: Float = 0.31f,
    val playerPosXFraction: Float = 0.0f,
    val playerPosYFraction: Float = 0.0f,
    val mapsWidthFraction: Float = 0.31f,
    val mapsHeightFraction: Float = 0.31f,
    val mapsPosXFraction: Float = 1.0f,
    val mapsPosYFraction: Float = 0.0f,
    val odometerWidthFraction: Float = 0.31f,
    val odometerHeightFraction: Float = 0.31f,
    val odometerPosXFraction: Float = 0.5f,
    val odometerPosYFraction: Float = 0.0f,
    val notificationsWidthFraction: Float = 0.31f,
    val notificationsHeightFraction: Float = 0.31f,
    val notificationsPosXFraction: Float = 0.0f,
    val notificationsPosYFraction: Float = 0.5f,
    val phoneBatteryWidthFraction: Float = 0.31f,
    val phoneBatteryHeightFraction: Float = 0.31f,
    val phoneBatteryPosXFraction: Float = 0.5f,
    val phoneBatteryPosYFraction: Float = 0.5f,
    val equalizerWidthFraction: Float = 0.31f,
    val equalizerHeightFraction: Float = 0.31f,
    val equalizerPosXFraction: Float = 1.0f,
    val equalizerPosYFraction: Float = 0.5f,
    val weatherWidthFraction: Float = 0.31f,
    val weatherHeightFraction: Float = 0.31f,
    val weatherPosXFraction: Float = 0.0f,
    val weatherPosYFraction: Float = 1.0f,
    val clockWidthFraction: Float = 0.31f,
    val clockHeightFraction: Float = 0.31f,
    val clockPosXFraction: Float = 0.5f,
    val clockPosYFraction: Float = 1.0f,
    val photosWidthFraction: Float = 0.31f,
    val photosHeightFraction: Float = 0.31f,
    val photosPosXFraction: Float = 1.0f,
    val photosPosYFraction: Float = 1.0f,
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
    val gpsSourceMode: GpsSourceMode = GpsSourceMode.PHONE_PRIORITY
) {
    fun isCardVisible(card: DashboardCard): Boolean = when (card) {
        DashboardCard.PLAYER -> showPlayerCard
        DashboardCard.MAPS -> showMapsCard
        DashboardCard.ODOMETER -> showOdometerCard
        DashboardCard.NOTIFICATIONS -> showNotificationsCard
        DashboardCard.PHONE_BATTERY -> showPhoneBatteryCard
        DashboardCard.EQUALIZER -> showEqualizerCard
        DashboardCard.CLOCK -> showClockCard
        DashboardCard.WEATHER -> showWeatherCard
        DashboardCard.PHOTOS -> showPhotosCard
    }

    fun visibleCards(): List<DashboardCard> =
        DashboardCard.entries.filter { isCardVisible(it) }

    companion object {
        const val MIN_CARD_OPACITY = 0.0f
        const val MAX_CARD_OPACITY = 1.0f
        const val DEFAULT_CARD_OPACITY = 1.0f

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
        val SHOW_PHONE_BATTERY_CARD = booleanPreferencesKey("show_phone_battery_card")
        val PHONE_BATTERY_WIDTH_FRACTION = floatPreferencesKey("phone_battery_width_fraction")
        val PHONE_BATTERY_HEIGHT_FRACTION = floatPreferencesKey("phone_battery_height_fraction")
        val PHONE_BATTERY_POS_X_FRACTION = floatPreferencesKey("phone_battery_pos_x_fraction")
        val PHONE_BATTERY_POS_Y_FRACTION = floatPreferencesKey("phone_battery_pos_y_fraction")
        val PHONE_BATTERY_LAYOUT_CUSTOMIZED = booleanPreferencesKey("phone_battery_layout_customized")
        val SHOW_EQUALIZER_CARD = booleanPreferencesKey("show_equalizer_card")
        val SHOW_CLOCK_CARD = booleanPreferencesKey("show_clock_card")
        val CLOCK_WIDTH_FRACTION = floatPreferencesKey("clock_width_fraction")
        val CLOCK_HEIGHT_FRACTION = floatPreferencesKey("clock_height_fraction")
        val CLOCK_POS_X_FRACTION = floatPreferencesKey("clock_pos_x_fraction")
        val CLOCK_POS_Y_FRACTION = floatPreferencesKey("clock_pos_y_fraction")
        val CLOCK_LAYOUT_CUSTOMIZED = booleanPreferencesKey("clock_layout_customized")
        val SHOW_WEATHER_CARD = booleanPreferencesKey("show_weather_card")
        val WEATHER_WIDTH_FRACTION = floatPreferencesKey("weather_width_fraction")
        val WEATHER_HEIGHT_FRACTION = floatPreferencesKey("weather_height_fraction")
        val WEATHER_POS_X_FRACTION = floatPreferencesKey("weather_pos_x_fraction")
        val WEATHER_POS_Y_FRACTION = floatPreferencesKey("weather_pos_y_fraction")
        val WEATHER_LAYOUT_CUSTOMIZED = booleanPreferencesKey("weather_layout_customized")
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
        val ODOMETER_TOTAL_METERS = longPreferencesKey("odometer_total_meters")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val CARD_OPACITY = floatPreferencesKey("card_opacity")
        val COMPANION_ROLE = stringPreferencesKey("companion_role")
        val COMPANION_WIFI_HOST = stringPreferencesKey("companion_wifi_host")
        val COMPANION_BT_ADDRESS = stringPreferencesKey("companion_bt_address")
        val GPS_SOURCE_MODE = stringPreferencesKey("gps_source_mode")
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
            (prefs[Keys.PLAYER_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val playerH = if (playerCustomized) {
            (prefs[Keys.PLAYER_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val playerX = if (playerCustomized) {
            (prefs[Keys.PLAYER_POS_X_FRACTION] ?: 0.0f).coerceIn(0f, 1f)
        } else {
            0.0f
        }
        val playerY = if (playerCustomized) {
            (prefs[Keys.PLAYER_POS_Y_FRACTION] ?: 0.0f).coerceIn(0f, 1f)
        } else {
            0.0f
        }

        val mapsCustomized = prefs[Keys.MAPS_LAYOUT_CUSTOMIZED] ?: false
        val mapsW = if (mapsCustomized) {
            (prefs[Keys.MAPS_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val mapsH = if (mapsCustomized) {
            (prefs[Keys.MAPS_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val mapsX = if (mapsCustomized) {
            (prefs[Keys.MAPS_POS_X_FRACTION] ?: 1.0f).coerceIn(0f, 1f)
        } else {
            1.0f
        }
        val mapsY = if (mapsCustomized) {
            (prefs[Keys.MAPS_POS_Y_FRACTION] ?: 0.0f).coerceIn(0f, 1f)
        } else {
            0.0f
        }

        val odoCustomized = prefs[Keys.ODOMETER_LAYOUT_CUSTOMIZED] ?: false
        val odoW = if (odoCustomized) {
            (prefs[Keys.ODOMETER_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val odoH = if (odoCustomized) {
            (prefs[Keys.ODOMETER_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val odoX = if (odoCustomized) {
            (prefs[Keys.ODOMETER_POS_X_FRACTION] ?: 0.5f).coerceIn(0f, 1f)
        } else {
            0.5f
        }
        val odoY = if (odoCustomized) {
            (prefs[Keys.ODOMETER_POS_Y_FRACTION] ?: 0.0f).coerceIn(0f, 1f)
        } else {
            0.0f
        }

        val notifCustomized = prefs[Keys.NOTIFICATIONS_LAYOUT_CUSTOMIZED] ?: false
        val notifW = if (notifCustomized) {
            (prefs[Keys.NOTIFICATIONS_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val notifH = if (notifCustomized) {
            (prefs[Keys.NOTIFICATIONS_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val notifX = if (notifCustomized) {
            (prefs[Keys.NOTIFICATIONS_POS_X_FRACTION] ?: 0.0f).coerceIn(0f, 1f)
        } else {
            0.0f
        }
        val notifY = if (notifCustomized) {
            (prefs[Keys.NOTIFICATIONS_POS_Y_FRACTION] ?: 0.5f).coerceIn(0f, 1f)
        } else {
            0.5f
        }

        val phoneBatCustomized = prefs[Keys.PHONE_BATTERY_LAYOUT_CUSTOMIZED] ?: false
        val phoneBatW = if (phoneBatCustomized) {
            (prefs[Keys.PHONE_BATTERY_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val phoneBatH = if (phoneBatCustomized) {
            (prefs[Keys.PHONE_BATTERY_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val phoneBatX = if (phoneBatCustomized) {
            (prefs[Keys.PHONE_BATTERY_POS_X_FRACTION] ?: 0.5f).coerceIn(0f, 1f)
        } else {
            0.5f
        }
        val phoneBatY = if (phoneBatCustomized) {
            (prefs[Keys.PHONE_BATTERY_POS_Y_FRACTION] ?: 0.5f).coerceIn(0f, 1f)
        } else {
            0.5f
        }

        val eqCustomized = prefs[Keys.EQUALIZER_LAYOUT_CUSTOMIZED] ?: false
        val eqW = if (eqCustomized) {
            (prefs[Keys.EQUALIZER_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val eqH = if (eqCustomized) {
            (prefs[Keys.EQUALIZER_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val eqX = if (eqCustomized) {
            (prefs[Keys.EQUALIZER_POS_X_FRACTION] ?: 1.0f).coerceIn(0f, 1f)
        } else {
            1.0f
        }
        val eqY = if (eqCustomized) {
            (prefs[Keys.EQUALIZER_POS_Y_FRACTION] ?: 0.5f).coerceIn(0f, 1f)
        } else {
            0.5f
        }

        val clockCustomized = prefs[Keys.CLOCK_LAYOUT_CUSTOMIZED] ?: false
        val clockW = if (clockCustomized) {
            (prefs[Keys.CLOCK_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val clockH = if (clockCustomized) {
            (prefs[Keys.CLOCK_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val clockX = if (clockCustomized) {
            (prefs[Keys.CLOCK_POS_X_FRACTION] ?: 0.5f).coerceIn(0f, 1f)
        } else {
            0.5f
        }
        val clockY = if (clockCustomized) {
            (prefs[Keys.CLOCK_POS_Y_FRACTION] ?: 1.0f).coerceIn(0f, 1f)
        } else {
            1.0f
        }

        val weatherCustomized = prefs[Keys.WEATHER_LAYOUT_CUSTOMIZED] ?: false
        val weatherW = if (weatherCustomized) {
            (prefs[Keys.WEATHER_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val weatherH = if (weatherCustomized) {
            (prefs[Keys.WEATHER_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val weatherX = if (weatherCustomized) {
            (prefs[Keys.WEATHER_POS_X_FRACTION] ?: 0.0f).coerceIn(0f, 1f)
        } else {
            0.0f
        }
        val weatherY = if (weatherCustomized) {
            (prefs[Keys.WEATHER_POS_Y_FRACTION] ?: 1.0f).coerceIn(0f, 1f)
        } else {
            1.0f
        }

        val photosCustomized = prefs[Keys.PHOTOS_LAYOUT_CUSTOMIZED] ?: false
        val photosW = if (photosCustomized) {
            (prefs[Keys.PHOTOS_WIDTH_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val photosH = if (photosCustomized) {
            (prefs[Keys.PHOTOS_HEIGHT_FRACTION] ?: 0.31f).coerceIn(0.18f, 1.0f)
        } else {
            0.31f
        }
        val photosX = if (photosCustomized) {
            (prefs[Keys.PHOTOS_POS_X_FRACTION] ?: 1.0f).coerceIn(0f, 1f)
        } else {
            1.0f
        }
        val photosY = if (photosCustomized) {
            (prefs[Keys.PHOTOS_POS_Y_FRACTION] ?: 1.0f).coerceIn(0f, 1f)
        } else {
            1.0f
        }

        val totalMeters = (prefs[Keys.ODOMETER_TOTAL_METERS] ?: 0L).coerceAtLeast(0L)

        LauncherSettingsState(
            themeMode = LauncherThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            accentStyle = LauncherAccentStyle.fromKey(prefs[Keys.ACCENT_STYLE]),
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
            showOdometerCard = prefs[Keys.SHOW_ODOMETER_CARD] ?: true,
            showNotificationsCard = prefs[Keys.SHOW_NOTIFICATIONS_CARD] ?: true,
            showPhoneBatteryCard = prefs[Keys.SHOW_PHONE_BATTERY_CARD] ?: true,
            showEqualizerCard = prefs[Keys.SHOW_EQUALIZER_CARD] ?: true,
            showClockCard = prefs[Keys.SHOW_CLOCK_CARD] ?: true,
            showWeatherCard = prefs[Keys.SHOW_WEATHER_CARD] ?: true,
            showPhotosCard = prefs[Keys.SHOW_PHOTOS_CARD] ?: true,
            odometerDisplayMode = OdometerDisplayMode.fromKey(prefs[Keys.ODOMETER_DISPLAY_MODE]),
            playerWidthFraction = playerW,
            playerHeightFraction = playerH,
            playerPosXFraction = playerX,
            playerPosYFraction = playerY,
            mapsWidthFraction = mapsW,
            mapsHeightFraction = mapsH,
            mapsPosXFraction = mapsX,
            mapsPosYFraction = mapsY,
            odometerWidthFraction = odoW,
            odometerHeightFraction = odoH,
            odometerPosXFraction = odoX,
            odometerPosYFraction = odoY,
            notificationsWidthFraction = notifW,
            notificationsHeightFraction = notifH,
            notificationsPosXFraction = notifX,
            notificationsPosYFraction = notifY,
            phoneBatteryWidthFraction = phoneBatW,
            phoneBatteryHeightFraction = phoneBatH,
            phoneBatteryPosXFraction = phoneBatX,
            phoneBatteryPosYFraction = phoneBatY,
            equalizerWidthFraction = eqW,
            equalizerHeightFraction = eqH,
            equalizerPosXFraction = eqX,
            equalizerPosYFraction = eqY,
            weatherWidthFraction = weatherW,
            weatherHeightFraction = weatherH,
            weatherPosXFraction = weatherX,
            weatherPosYFraction = weatherY,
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
            gpsSourceMode = GpsSourceMode.fromKey(prefs[Keys.GPS_SOURCE_MODE])
        )
    }

    suspend fun getSnapshot(): LauncherSettingsState = settingsFlow.first()

    suspend fun setThemeMode(mode: LauncherThemeMode) {
        context.veloDataStore.edit { it[Keys.THEME_MODE] = mode.storageKey }
    }

    suspend fun setAccentStyle(style: LauncherAccentStyle) {
        context.veloDataStore.edit { it[Keys.ACCENT_STYLE] = style.storageKey }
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
            prefs[Keys.PLAYER_WIDTH_FRACTION] = 0.31f
            prefs[Keys.PLAYER_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.PLAYER_POS_X_FRACTION] = 0.0f
            prefs[Keys.PLAYER_POS_Y_FRACTION] = 0.0f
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
            prefs[Keys.MAPS_WIDTH_FRACTION] = 0.31f
            prefs[Keys.MAPS_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.MAPS_POS_X_FRACTION] = 1.0f
            prefs[Keys.MAPS_POS_Y_FRACTION] = 0.0f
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
            prefs[Keys.ODOMETER_WIDTH_FRACTION] = 0.31f
            prefs[Keys.ODOMETER_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.ODOMETER_POS_X_FRACTION] = 0.5f
            prefs[Keys.ODOMETER_POS_Y_FRACTION] = 0.0f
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
            prefs[Keys.NOTIFICATIONS_WIDTH_FRACTION] = 0.31f
            prefs[Keys.NOTIFICATIONS_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.NOTIFICATIONS_POS_X_FRACTION] = 0.0f
            prefs[Keys.NOTIFICATIONS_POS_Y_FRACTION] = 0.5f
        }
    }

    suspend fun setPhoneBatteryCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PHONE_BATTERY_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.PHONE_BATTERY_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PHONE_BATTERY_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.PHONE_BATTERY_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.PHONE_BATTERY_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetPhoneBatteryCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.PHONE_BATTERY_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.PHONE_BATTERY_WIDTH_FRACTION] = 0.31f
            prefs[Keys.PHONE_BATTERY_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.PHONE_BATTERY_POS_X_FRACTION] = 0.5f
            prefs[Keys.PHONE_BATTERY_POS_Y_FRACTION] = 0.5f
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
            prefs[Keys.EQUALIZER_WIDTH_FRACTION] = 0.31f
            prefs[Keys.EQUALIZER_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.EQUALIZER_POS_X_FRACTION] = 1.0f
            prefs[Keys.EQUALIZER_POS_Y_FRACTION] = 0.5f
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
            prefs[Keys.CLOCK_WIDTH_FRACTION] = 0.31f
            prefs[Keys.CLOCK_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.CLOCK_POS_X_FRACTION] = 0.5f
            prefs[Keys.CLOCK_POS_Y_FRACTION] = 1.0f
        }
    }

    suspend fun setWeatherCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.WEATHER_LAYOUT_CUSTOMIZED] = true
            prefs[Keys.WEATHER_WIDTH_FRACTION] = widthFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.WEATHER_HEIGHT_FRACTION] = heightFraction.coerceIn(0.18f, 1.0f)
            prefs[Keys.WEATHER_POS_X_FRACTION] = posXFraction.coerceIn(0f, 1f)
            prefs[Keys.WEATHER_POS_Y_FRACTION] = posYFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun resetWeatherCardLayout() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.WEATHER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.WEATHER_WIDTH_FRACTION] = 0.31f
            prefs[Keys.WEATHER_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.WEATHER_POS_X_FRACTION] = 0.0f
            prefs[Keys.WEATHER_POS_Y_FRACTION] = 1.0f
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
            prefs[Keys.PHOTOS_WIDTH_FRACTION] = 0.31f
            prefs[Keys.PHOTOS_HEIGHT_FRACTION] = 0.31f
            prefs[Keys.PHOTOS_POS_X_FRACTION] = 1.0f
            prefs[Keys.PHOTOS_POS_Y_FRACTION] = 1.0f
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
                DashboardCard.ODOMETER -> prefs[Keys.SHOW_ODOMETER_CARD] = visible
                DashboardCard.NOTIFICATIONS -> prefs[Keys.SHOW_NOTIFICATIONS_CARD] = visible
                DashboardCard.PHONE_BATTERY -> prefs[Keys.SHOW_PHONE_BATTERY_CARD] = visible
                DashboardCard.EQUALIZER -> prefs[Keys.SHOW_EQUALIZER_CARD] = visible
                DashboardCard.CLOCK -> prefs[Keys.SHOW_CLOCK_CARD] = visible
                DashboardCard.WEATHER -> prefs[Keys.SHOW_WEATHER_CARD] = visible
                DashboardCard.PHOTOS -> prefs[Keys.SHOW_PHOTOS_CARD] = visible
            }
        }
    }

    suspend fun setOdometerDisplayMode(mode: OdometerDisplayMode) {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.ODOMETER_DISPLAY_MODE] = mode.storageKey
        }
    }

    suspend fun resetAllCardsAndLayouts() {
        context.veloDataStore.edit { prefs ->
            prefs[Keys.SHOW_PLAYER_CARD] = true
            prefs[Keys.SHOW_MAPS_CARD] = true
            prefs[Keys.SHOW_ODOMETER_CARD] = true
            prefs[Keys.SHOW_NOTIFICATIONS_CARD] = true
            prefs[Keys.SHOW_PHONE_BATTERY_CARD] = true
            prefs[Keys.SHOW_EQUALIZER_CARD] = true
            prefs[Keys.SHOW_CLOCK_CARD] = true
            prefs[Keys.SHOW_WEATHER_CARD] = true
            prefs[Keys.SHOW_PHOTOS_CARD] = true
            prefs[Keys.PLAYER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.MAPS_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.ODOMETER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.NOTIFICATIONS_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.PHONE_BATTERY_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.EQUALIZER_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.CLOCK_LAYOUT_CUSTOMIZED] = false
            prefs[Keys.WEATHER_LAYOUT_CUSTOMIZED] = false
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

    suspend fun setGpsSourceMode(mode: GpsSourceMode) {
        context.veloDataStore.edit { it[Keys.GPS_SOURCE_MODE] = mode.key }
    }
}
