package com.velo.companion

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.companionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "velo_companion_prefs"
)

data class CompanionConfig(
    val serviceEnabled: Boolean = true,
    val wifiHost: String = "",
    val btAddress: String = "",
    val sendMedia: Boolean = true,
    val sendGps: Boolean = true,
    val sendBattery: Boolean = true,
    val sendChat: Boolean = true,
    val startOnBoot: Boolean = false
)

class CompanionPreferences(private val context: Context) {

    private object Keys {
        val SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        val WIFI_HOST = stringPreferencesKey("wifi_host")
        val BT_ADDRESS = stringPreferencesKey("bt_address")
        val SEND_MEDIA = booleanPreferencesKey("send_media")
        val SEND_GPS = booleanPreferencesKey("send_gps")
        val SEND_BATTERY = booleanPreferencesKey("send_battery")
        val SEND_CHAT = booleanPreferencesKey("send_chat")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")

        // Mirrored stereo dashboard settings
        val ST_THEME_MODE = stringPreferencesKey("st_theme_mode")
        val ST_ACCENT_STYLE = stringPreferencesKey("st_accent_style")
        val ST_BACKGROUND_STYLE = stringPreferencesKey("st_background_style")
        val ST_VISUALIZER_STYLE = stringPreferencesKey("st_visualizer_style")
        val ST_CARD_OPACITY = floatPreferencesKey("st_card_opacity")
        val ST_UI_SCALE = floatPreferencesKey("st_ui_scale")
        val ST_ODOMETER_MODE = stringPreferencesKey("st_odometer_mode")
        val ST_ODOMETER_BG = stringPreferencesKey("st_odometer_bg")
        val ST_USE_24H_CLOCK = booleanPreferencesKey("st_use_24h_clock")
        val ST_SHOW_ICONS = booleanPreferencesKey("st_show_icons")
        val ST_AUTO_LAUNCH_SINGLE = booleanPreferencesKey("st_auto_launch_single")
        val ST_START_ON_BOOT = booleanPreferencesKey("st_start_on_boot")
        val ST_GPS_SOURCE_MODE = stringPreferencesKey("st_gps_source_mode")
        val ST_AA_LAUNCH_MODE = stringPreferencesKey("st_aa_launch_mode")
        val ST_AA_PACKAGE = stringPreferencesKey("st_aa_package")
        val ST_SHOW_PLAYER = booleanPreferencesKey("st_show_player")
        val ST_SHOW_MAPS = booleanPreferencesKey("st_show_maps")
        val ST_SHOW_ANDROID_AUTO = booleanPreferencesKey("st_show_android_auto")
        val ST_SHOW_ODOMETER = booleanPreferencesKey("st_show_odometer")
        val ST_SHOW_NOTIFICATIONS = booleanPreferencesKey("st_show_notifications")
        val ST_SHOW_EQUALIZER = booleanPreferencesKey("st_show_equalizer")
        val ST_SHOW_CLOCK = booleanPreferencesKey("st_show_clock")
        val ST_SHOW_PHOTOS = booleanPreferencesKey("st_show_photos")
        val ST_PHOTO_INTERVAL = intPreferencesKey("st_photo_interval")
        val ST_PHOTOS_PAUSED = booleanPreferencesKey("st_photos_paused")
        val ST_EQ_ENABLED = booleanPreferencesKey("st_eq_enabled")
        val ST_EQ_PRESET = stringPreferencesKey("st_eq_preset")
        val ST_EQ_BASS_BOOST = intPreferencesKey("st_eq_bass_boost")
    }

    val configFlow: Flow<CompanionConfig> = context.companionDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            CompanionConfig(
                serviceEnabled = prefs[Keys.SERVICE_ENABLED] ?: true,
                wifiHost = prefs[Keys.WIFI_HOST] ?: "",
                btAddress = prefs[Keys.BT_ADDRESS] ?: "",
                sendMedia = prefs[Keys.SEND_MEDIA] ?: true,
                sendGps = prefs[Keys.SEND_GPS] ?: true,
                sendBattery = prefs[Keys.SEND_BATTERY] ?: true,
                sendChat = prefs[Keys.SEND_CHAT] ?: true,
                startOnBoot = prefs[Keys.START_ON_BOOT] ?: false
            )
        }

    val stereoConfigFlow: Flow<StereoDashboardConfig> = context.companionDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            StereoDashboardConfig(
                themeMode = StereoThemeOption.fromKey(prefs[Keys.ST_THEME_MODE]).key,
                accentStyle = StereoAccentOption.fromKey(prefs[Keys.ST_ACCENT_STYLE]).key,
                backgroundStyle = StereoBackgroundOption.fromKey(prefs[Keys.ST_BACKGROUND_STYLE]).key,
                visualizerStyle = StereoVisualizerOption.fromKey(prefs[Keys.ST_VISUALIZER_STYLE]).key,
                cardOpacity = (prefs[Keys.ST_CARD_OPACITY] ?: 1.0f).coerceIn(0f, 1f),
                uiScale = (prefs[Keys.ST_UI_SCALE] ?: 1.0f).coerceIn(0.55f, 1.25f),
                odometerMode = StereoOdometerModeOption.fromKey(prefs[Keys.ST_ODOMETER_MODE]).key,
                odometerBg = StereoOdometerBgOption.fromKey(prefs[Keys.ST_ODOMETER_BG]).key,
                use24HourClock = prefs[Keys.ST_USE_24H_CLOCK] ?: true,
                showIcons = prefs[Keys.ST_SHOW_ICONS] ?: true,
                autoLaunchSingle = prefs[Keys.ST_AUTO_LAUNCH_SINGLE] ?: false,
                startOnBoot = prefs[Keys.ST_START_ON_BOOT] ?: true,
                gpsSourceMode = StereoGpsSourceOption.fromKey(prefs[Keys.ST_GPS_SOURCE_MODE]).key,
                aaLaunchMode = StereoAaLaunchOption.fromKey(prefs[Keys.ST_AA_LAUNCH_MODE]).key,
                aaPackage = prefs[Keys.ST_AA_PACKAGE].orEmpty(),
                showPlayer = prefs[Keys.ST_SHOW_PLAYER] ?: true,
                showMaps = prefs[Keys.ST_SHOW_MAPS] ?: true,
                showAndroidAuto = prefs[Keys.ST_SHOW_ANDROID_AUTO] ?: true,
                showOdometer = prefs[Keys.ST_SHOW_ODOMETER] ?: true,
                showNotifications = prefs[Keys.ST_SHOW_NOTIFICATIONS] ?: true,
                showEqualizer = prefs[Keys.ST_SHOW_EQUALIZER] ?: true,
                showClock = prefs[Keys.ST_SHOW_CLOCK] ?: true,
                showPhotos = prefs[Keys.ST_SHOW_PHOTOS] ?: true,
                photoIntervalSeconds = (prefs[Keys.ST_PHOTO_INTERVAL] ?: 10).coerceIn(3, 120),
                photosPaused = prefs[Keys.ST_PHOTOS_PAUSED] ?: false,
                eqEnabled = prefs[Keys.ST_EQ_ENABLED] ?: true,
                eqPreset = prefs[Keys.ST_EQ_PRESET] ?: StereoEqPresetOption.FLAT.key,
                eqBassBoost = (prefs[Keys.ST_EQ_BASS_BOOST] ?: 0).coerceIn(0, 100)
            )
        }

    suspend fun setServiceEnabled(enabled: Boolean) {
        context.companionDataStore.edit { it[Keys.SERVICE_ENABLED] = enabled }
    }

    suspend fun setWifiHost(host: String) {
        context.companionDataStore.edit { it[Keys.WIFI_HOST] = host.trim() }
    }

    suspend fun setBtAddress(address: String) {
        context.companionDataStore.edit { it[Keys.BT_ADDRESS] = address.trim() }
    }

    suspend fun setSendMedia(enabled: Boolean) {
        context.companionDataStore.edit { it[Keys.SEND_MEDIA] = enabled }
    }

    suspend fun setSendGps(enabled: Boolean) {
        context.companionDataStore.edit { it[Keys.SEND_GPS] = enabled }
    }

    suspend fun setSendBattery(enabled: Boolean) {
        context.companionDataStore.edit { it[Keys.SEND_BATTERY] = enabled }
    }

    suspend fun setSendChat(enabled: Boolean) {
        context.companionDataStore.edit { it[Keys.SEND_CHAT] = enabled }
    }

    suspend fun setStartOnBoot(enabled: Boolean) {
        context.companionDataStore.edit { it[Keys.START_ON_BOOT] = enabled }
    }

    suspend fun setStereoSetting(key: String, value: String) {
        val boolVal = value.equals("true", ignoreCase = true) || value == "1"
        context.companionDataStore.edit { prefs ->
            when (key) {
                VeloLinkProtocol.KEY_THEME_MODE -> prefs[Keys.ST_THEME_MODE] = StereoThemeOption.fromKey(value).key
                VeloLinkProtocol.KEY_ACCENT_STYLE -> prefs[Keys.ST_ACCENT_STYLE] = StereoAccentOption.fromKey(value).key
                VeloLinkProtocol.KEY_BACKGROUND_STYLE -> prefs[Keys.ST_BACKGROUND_STYLE] = StereoBackgroundOption.fromKey(value).key
                VeloLinkProtocol.KEY_VISUALIZER_STYLE -> prefs[Keys.ST_VISUALIZER_STYLE] = StereoVisualizerOption.fromKey(value).key
                VeloLinkProtocol.KEY_CARD_OPACITY -> value.toFloatOrNull()?.let { prefs[Keys.ST_CARD_OPACITY] = it.coerceIn(0f, 1f) }
                VeloLinkProtocol.KEY_UI_SCALE -> value.toFloatOrNull()?.let { prefs[Keys.ST_UI_SCALE] = it.coerceIn(0.55f, 1.25f) }
                VeloLinkProtocol.KEY_ODOMETER_MODE -> prefs[Keys.ST_ODOMETER_MODE] = StereoOdometerModeOption.fromKey(value).key
                VeloLinkProtocol.KEY_ODOMETER_BG -> prefs[Keys.ST_ODOMETER_BG] = StereoOdometerBgOption.fromKey(value).key
                VeloLinkProtocol.KEY_USE_24H_CLOCK -> prefs[Keys.ST_USE_24H_CLOCK] = boolVal
                VeloLinkProtocol.KEY_SHOW_ICONS -> prefs[Keys.ST_SHOW_ICONS] = boolVal
                VeloLinkProtocol.KEY_AUTO_LAUNCH_SINGLE -> prefs[Keys.ST_AUTO_LAUNCH_SINGLE] = boolVal
                VeloLinkProtocol.KEY_START_ON_BOOT -> prefs[Keys.ST_START_ON_BOOT] = boolVal
                VeloLinkProtocol.KEY_GPS_SOURCE_MODE -> prefs[Keys.ST_GPS_SOURCE_MODE] = StereoGpsSourceOption.fromKey(value).key
                VeloLinkProtocol.KEY_AA_LAUNCH_MODE -> prefs[Keys.ST_AA_LAUNCH_MODE] = StereoAaLaunchOption.fromKey(value).key
                VeloLinkProtocol.KEY_AA_PACKAGE -> prefs[Keys.ST_AA_PACKAGE] = value.trim()
                VeloLinkProtocol.KEY_SHOW_PLAYER -> prefs[Keys.ST_SHOW_PLAYER] = boolVal
                VeloLinkProtocol.KEY_SHOW_MAPS -> prefs[Keys.ST_SHOW_MAPS] = boolVal
                VeloLinkProtocol.KEY_SHOW_ANDROID_AUTO -> prefs[Keys.ST_SHOW_ANDROID_AUTO] = boolVal
                VeloLinkProtocol.KEY_SHOW_ODOMETER -> prefs[Keys.ST_SHOW_ODOMETER] = boolVal
                VeloLinkProtocol.KEY_SHOW_NOTIFICATIONS -> prefs[Keys.ST_SHOW_NOTIFICATIONS] = boolVal
                VeloLinkProtocol.KEY_SHOW_EQUALIZER -> prefs[Keys.ST_SHOW_EQUALIZER] = boolVal
                VeloLinkProtocol.KEY_SHOW_CLOCK -> prefs[Keys.ST_SHOW_CLOCK] = boolVal
                VeloLinkProtocol.KEY_SHOW_PHOTOS -> prefs[Keys.ST_SHOW_PHOTOS] = boolVal
                VeloLinkProtocol.KEY_PHOTO_INTERVAL -> value.toIntOrNull()?.let { prefs[Keys.ST_PHOTO_INTERVAL] = it.coerceIn(3, 120) }
                VeloLinkProtocol.KEY_PHOTOS_PAUSED -> prefs[Keys.ST_PHOTOS_PAUSED] = boolVal
                VeloLinkProtocol.KEY_EQ_ENABLED -> prefs[Keys.ST_EQ_ENABLED] = boolVal
                VeloLinkProtocol.KEY_EQ_PRESET -> prefs[Keys.ST_EQ_PRESET] = value.ifBlank { StereoEqPresetOption.FLAT.key }
                VeloLinkProtocol.KEY_EQ_BASS_BOOST -> value.toIntOrNull()?.let { prefs[Keys.ST_EQ_BASS_BOOST] = it.coerceIn(0, 100) }
            }
        }
    }
}
