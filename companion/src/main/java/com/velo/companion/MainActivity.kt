package com.velo.companion

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velo.companion.ui.CompanionConfigScreen
import com.velo.companion.ui.CompanionTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CompanionViewModel by viewModels()

    @SuppressLint("BatteryLife")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color(0xFF080E17).toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color(0xFF080E17).toArgb())
        )

        setContent {
            CompanionTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    viewModel.refreshPermissionsAndDevices()
                    if (uiState.config.serviceEnabled) {
                        VeloLinkService.startOrSync(applicationContext)
                    }
                }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshPermissionsAndDevices()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                CompanionConfigScreen(
                    uiState = uiState,
                    onToggleService = viewModel::setServiceEnabled,
                    onSaveWifiHost = viewModel::setWifiHost,
                    onSelectBtDevice = viewModel::setBtAddress,
                    onRefreshDevices = viewModel::refreshPermissionsAndDevices,
                    onToggleSendMedia = viewModel::setSendMedia,
                    onToggleSendGps = viewModel::setSendGps,
                    onToggleSendBattery = viewModel::setSendBattery,
                    onToggleSendChat = viewModel::setSendChat,
                    onToggleStartOnBoot = viewModel::setStartOnBoot,
                    onRequestNotificationAccess = {
                        runCatching {
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    },
                    onRequestLocationPermission = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onRequestBluetoothPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_CONNECT,
                                    Manifest.permission.BLUETOOTH_SCAN
                                )
                            )
                        } else {
                            runCatching { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                        }
                    },
                    onRequestPostNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                        } else {
                            openAppNotificationSettings()
                        }
                    },
                    onRequestBatteryOptimization = {
                        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:$packageName")
                        }
                        if (runCatching { startActivity(direct) }.isFailure) {
                            runCatching {
                                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        }
                    },
                    onStereoSettingChanged = viewModel::updateStereoSetting,
                    onPushAllStereoSettings = viewModel::pushAllStereoSettings,
                    onPullAllStereoSettings = viewModel::pullStereoSettings,
                    onResetStereoCards = viewModel::resetStereoCards
                )
            }
        }
    }

    private fun openAppNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
        }
        runCatching { startActivity(intent) }
    }
}
