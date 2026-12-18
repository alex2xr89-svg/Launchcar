package com.velo.companion

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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
}
