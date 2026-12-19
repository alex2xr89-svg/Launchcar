package com.velo.companion

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CompanionPermissionsState(
    val hasNotificationAccess: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasBluetoothPermission: Boolean = false,
    val hasPostNotificationsPermission: Boolean = true,
    val isBatteryOptimizationIgnored: Boolean = false,
    val localPairedDevices: List<PairedBtDevice> = emptyList(),
    val isBluetoothEnabled: Boolean = false
)

data class CompanionUiState(
    val config: CompanionConfig = CompanionConfig(),
    val stereoConfig: StereoDashboardConfig = StereoDashboardConfig(),
    val status: CompanionBridgeStatus = CompanionBridgeStatus(),
    val permissions: CompanionPermissionsState = CompanionPermissionsState()
)

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = CompanionPreferences(appContext)
    private val permissionsFlow = MutableStateFlow(readPermissionsAndDevices())

    val uiState: StateFlow<CompanionUiState> = combine(
        preferences.configFlow,
        preferences.stereoConfigFlow,
        VeloLinkService.liveStatus,
        permissionsFlow
    ) { config, stereoConfig, status, perms ->
        val mergedDevices = status.pairedBtDevices.ifEmpty { perms.localPairedDevices }
        val mergedStatus = status.copy(
            hasBluetoothPermission = perms.hasBluetoothPermission,
            isBluetoothEnabled = perms.isBluetoothEnabled,
            pairedBtDevices = mergedDevices
        )
        CompanionUiState(
            config = config,
            stereoConfig = stereoConfig,
            status = mergedStatus,
            permissions = perms
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CompanionUiState(permissions = permissionsFlow.value)
    )

    init {
        viewModelScope.launch {
            preferences.configFlow.collect { cfg ->
                if (cfg.serviceEnabled) {
                    VeloLinkService.startOrSync(appContext)
                }
            }
        }
    }

    fun refreshPermissionsAndDevices() {
        permissionsFlow.value = readPermissionsAndDevices()
        VeloLinkService.refreshDevices()
    }

    fun setServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setServiceEnabled(enabled)
            if (enabled) {
                VeloLinkService.startOrSync(appContext)
            } else {
                VeloLinkService.stopServiceIntent(appContext)
            }
        }
    }

    fun setWifiHost(host: String) {
        viewModelScope.launch { preferences.setWifiHost(host) }
    }

    fun setBtAddress(address: String) {
        viewModelScope.launch { preferences.setBtAddress(address) }
    }

    fun setSendMedia(enabled: Boolean) {
        viewModelScope.launch { preferences.setSendMedia(enabled) }
    }

    fun setSendGps(enabled: Boolean) {
        viewModelScope.launch { preferences.setSendGps(enabled) }
    }

    fun setSendBattery(enabled: Boolean) {
        viewModelScope.launch { preferences.setSendBattery(enabled) }
    }

    fun setSendChat(enabled: Boolean) {
        viewModelScope.launch { preferences.setSendChat(enabled) }
    }

    fun setStartOnBoot(enabled: Boolean) {
        viewModelScope.launch { preferences.setStartOnBoot(enabled) }
    }

    fun updateStereoSetting(key: String, value: String) {
        // Send immediately over the active Wi-Fi/BT link for real-time stereo updates
        VeloLinkService.sendStereoSetting(key, value)
        viewModelScope.launch {
            preferences.setStereoSetting(key, value)
        }
    }

    fun pushAllStereoSettings() {
        VeloLinkService.pushAllStereoSettings(uiState.value.stereoConfig)
    }

    fun pullStereoSettings() {
        VeloLinkService.requestStereoSettings()
    }

    fun resetStereoCards() {
        VeloLinkService.sendStereoCommand(VeloLinkProtocol.ACTION_RESET_CARDS)
        viewModelScope.launch {
            preferences.setStereoSetting(VeloLinkProtocol.KEY_SHOW_PLAYER, "true")
            preferences.setStereoSetting(VeloLinkProtocol.KEY_SHOW_MAPS, "true")
            preferences.setStereoSetting(VeloLinkProtocol.KEY_SHOW_ANDROID_AUTO, "true")
            preferences.setStereoSetting(VeloLinkProtocol.KEY_SHOW_ODOMETER, "true")
            preferences.setStereoSetting(VeloLinkProtocol.KEY_SHOW_NOTIFICATIONS, "true")
            preferences.setStereoSetting(VeloLinkProtocol.KEY_SHOW_EQUALIZER, "true")
            preferences.setStereoSetting(VeloLinkProtocol.KEY_SHOW_CLOCK, "true")
            preferences.setStereoSetting(VeloLinkProtocol.KEY_SHOW_PHOTOS, "true")
            preferences.setStereoSetting(VeloLinkProtocol.KEY_CARD_OPACITY, "1.00")
        }
    }

    @SuppressLint("MissingPermission")
    private fun readPermissionsAndDevices(): CompanionPermissionsState {
        val enabledListeners = runCatching {
            Settings.Secure.getString(
                appContext.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
        }.getOrDefault("")
        val hasNotifAccess = enabledListeners.contains(appContext.packageName)

        val hasFine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasBt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val hasPostNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val powerMgr = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryIgnored = powerMgr?.isIgnoringBatteryOptimizations(appContext.packageName) ?: false

        val btMgr = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btMgr?.adapter
        val btEnabled = runCatching { adapter?.isEnabled == true }.getOrDefault(false)
        val paired = if (hasBt && btEnabled) {
            runCatching {
                adapter?.bondedDevices.orEmpty()
                    .map { d ->
                        PairedBtDevice(
                            name = d.name?.takeIf { it.isNotBlank() } ?: d.address,
                            address = d.address
                        )
                    }
                    .sortedBy { it.name.lowercase() }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        return CompanionPermissionsState(
            hasNotificationAccess = hasNotifAccess,
            hasLocationPermission = hasFine || hasCoarse,
            hasBluetoothPermission = hasBt,
            hasPostNotificationsPermission = hasPostNotif,
            isBatteryOptimizationIgnored = batteryIgnored,
            localPairedDevices = paired,
            isBluetoothEnabled = btEnabled
        )
    }
}
