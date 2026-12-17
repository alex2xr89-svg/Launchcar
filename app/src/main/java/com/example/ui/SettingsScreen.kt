package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.launcher.AppEntry
import com.example.launcher.CompanionDeviceRole
import com.example.launcher.GpsSourceMode
import com.example.launcher.LauncherSettingsState
import com.example.launcher.LauncherUiState
import com.example.launcher.OdometerDisplayMode
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.effectiveCardSurfaceColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: LauncherUiState,
    onBack: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onSetStartOnBoot: (Boolean) -> Unit,
    onSetThemeMode: (LauncherThemeMode) -> Unit,
    onSetAccentStyle: (LauncherAccentStyle) -> Unit,
    onSetUiScale: (Float) -> Unit,
    onSetShowIcons: (Boolean) -> Unit,
    onSetAutoLaunchSingleMatch: (Boolean) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetCardVisible: (DashboardCard, Boolean) -> Unit,
    onSetOdometerDisplayMode: (OdometerDisplayMode) -> Unit,
    onSetCardOpacity: (Float, Boolean) -> Unit,
    onResetAllCardsAndLayouts: () -> Unit,
    onSetCompanionRole: (CompanionDeviceRole) -> Unit,
    onSetCompanionWifiHost: (String) -> Unit,
    onSetCompanionBtAddress: (String) -> Unit,
    onSetGpsSourceMode: (GpsSourceMode) -> Unit,
    onRefreshCompanionBridge: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onUnhideApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showHiddenApps by remember { mutableStateOf(false) }
    var wifiIpDraft by remember(uiState.settings.companionWifiHost) {
        mutableStateOf(uiState.settings.companionWifiHost)
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshCompanionBridge()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back_cd),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp)
                .padding(top = 6.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                SettingsSection(title = stringResource(R.string.settings_section_system)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onRequestDefaultLauncher)
                            .padding(20.dp)
                            .testTag("settings_default_launcher_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_set_default_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(
                                    if (uiState.isDefaultHome) R.string.settings_set_default_desc_on
                                    else R.string.settings_set_default_desc_off
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (uiState.isDefaultHome) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (uiState.isDefaultHome) "Activo" else "Activar",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isDefaultHome) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.PowerSettingsNew,
                        title = stringResource(R.string.settings_boot_title),
                        subtitle = stringResource(R.string.settings_boot_desc),
                        checked = uiState.settings.startOnBoot,
                        testTag = "switch_start_on_boot",
                        onCheckedChange = onSetStartOnBoot
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_link)) {
                    val bridge = uiState.companionBridge
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = stringResource(R.string.link_role_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.link_role_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeChip(
                                label = stringResource(R.string.link_role_receiver),
                                selected = uiState.settings.companionRole == CompanionDeviceRole.CAR_RECEIVER,
                                testTag = "link_role_receiver",
                                onClick = { onSetCompanionRole(CompanionDeviceRole.CAR_RECEIVER) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChip(
                                label = stringResource(R.string.link_role_transmitter),
                                selected = uiState.settings.companionRole == CompanionDeviceRole.PHONE_TRANSMITTER,
                                testTag = "link_role_transmitter",
                                onClick = { onSetCompanionRole(CompanionDeviceRole.PHONE_TRANSMITTER) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChip(
                                label = stringResource(R.string.link_role_off),
                                selected = uiState.settings.companionRole == CompanionDeviceRole.OFF,
                                testTag = "link_role_off",
                                onClick = { onSetCompanionRole(CompanionDeviceRole.OFF) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (uiState.settings.companionRole != CompanionDeviceRole.OFF) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val statusText = buildString {
                                append("Wi-Fi: ")
                                append(
                                    when {
                                        bridge.isWifiConnected -> "Conectado"
                                        bridge.isWifiServerListening -> "Escuchando (${bridge.localIpAddresses.firstOrNull() ?: "47471"})"
                                        !bridge.discoveredCarHost.isNullOrBlank() -> "Auto: ${bridge.discoveredCarHost}"
                                        else -> "Esperando"
                                    }
                                )
                                append(" · BT: ")
                                append(
                                    when {
                                        bridge.isBluetoothConnected -> bridge.connectedPeerName ?: "Conectado"
                                        bridge.isBluetoothServerListening -> "Listo"
                                        !bridge.hasBluetoothPermission -> "Sin permiso"
                                        !bridge.isBluetoothAdapterEnabled -> "BT apagado"
                                        else -> "Esperando"
                                    }
                                )
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (bridge.isAnyLinkConnected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.testTag("link_status_summary")
                            )
                        }
                    }

                    if (uiState.settings.companionRole == CompanionDeviceRole.CAR_RECEIVER) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = stringResource(R.string.link_gps_source_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.link_gps_source_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeChip(
                                    label = stringResource(R.string.link_gps_phone_priority),
                                    selected = uiState.settings.gpsSourceMode == GpsSourceMode.PHONE_PRIORITY,
                                    testTag = "gps_mode_phone_priority",
                                    onClick = { onSetGpsSourceMode(GpsSourceMode.PHONE_PRIORITY) },
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeChip(
                                    label = stringResource(R.string.link_gps_phone_only),
                                    selected = uiState.settings.gpsSourceMode == GpsSourceMode.PHONE_ONLY,
                                    testTag = "gps_mode_phone_only",
                                    onClick = { onSetGpsSourceMode(GpsSourceMode.PHONE_ONLY) },
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeChip(
                                    label = stringResource(R.string.link_gps_car_local),
                                    selected = uiState.settings.gpsSourceMode == GpsSourceMode.CAR_LOCAL,
                                    testTag = "gps_mode_car_local",
                                    onClick = { onSetGpsSourceMode(GpsSourceMode.CAR_LOCAL) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (uiState.settings.companionRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Wifi,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.link_wifi_ip_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        if (wifiIpDraft.isEmpty()) {
                                            Text(
                                                text = bridge.discoveredCarHost ?: stringResource(R.string.link_wifi_ip_hint),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = wifiIpDraft,
                                            onValueChange = { wifiIpDraft = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("link_wifi_ip_input")
                                        )
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { onSetCompanionWifiHost(wifiIpDraft) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("link_wifi_ip_save")
                                ) {
                                    Text(text = "Conectar")
                                }
                            }

                            if (bridge.pairedBluetoothDevices.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = stringResource(R.string.link_bt_device_title),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    bridge.pairedBluetoothDevices.take(5).forEach { device ->
                                        val selected = uiState.settings.companionBtAddress == device.address
                                        ThemeChip(
                                            label = "${device.name} (${device.address.takeLast(5)})",
                                            selected = selected,
                                            testTag = "bt_peer_${device.address}",
                                            onClick = {
                                                onSetCompanionBtAddress(if (selected) "" else device.address)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !bridge.hasBluetoothPermission) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    btPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.BLUETOOTH_CONNECT,
                                            Manifest.permission.BLUETOOTH_SCAN,
                                            Manifest.permission.BLUETOOTH_ADVERTISE
                                        )
                                    )
                                }
                                .padding(20.dp)
                                .testTag("settings_grant_bt_permission"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bluetooth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.link_grant_bt_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(R.string.link_grant_bt_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenNotificationAccess)
                            .padding(20.dp)
                            .testTag("settings_grant_notif_access"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.link_grant_notif_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.link_grant_notif_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (uiState.hasLocalNotificationAccess) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (uiState.hasLocalNotificationAccess) "Activo" else "Activar",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.hasLocalNotificationAccess) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                SettingsSection(title = stringResource(R.string.settings_section_cards)) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.MusicNote,
                        title = stringResource(R.string.settings_card_player_title),
                        subtitle = stringResource(R.string.settings_card_player_desc),
                        checked = uiState.settings.showPlayerCard,
                        testTag = "switch_card_player",
                        onCheckedChange = { onSetCardVisible(DashboardCard.PLAYER, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.Map,
                        title = stringResource(R.string.settings_card_maps_title),
                        subtitle = stringResource(R.string.settings_card_maps_desc),
                        checked = uiState.settings.showMapsCard,
                        testTag = "switch_card_maps",
                        onCheckedChange = { onSetCardVisible(DashboardCard.MAPS, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.Speed,
                        title = stringResource(R.string.settings_card_odometer_title),
                        subtitle = stringResource(R.string.settings_card_odometer_desc),
                        checked = uiState.settings.showOdometerCard,
                        testTag = "switch_card_odometer",
                        onCheckedChange = { onSetCardVisible(DashboardCard.ODOMETER, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = stringResource(R.string.odometer_mode_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.odometer_mode_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThemeChip(
                                label = stringResource(R.string.odometer_mode_analog),
                                selected = uiState.settings.odometerDisplayMode == OdometerDisplayMode.ANALOG,
                                testTag = "odometer_mode_chip_analog",
                                onClick = { onSetOdometerDisplayMode(OdometerDisplayMode.ANALOG) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChip(
                                label = stringResource(R.string.odometer_mode_digital),
                                selected = uiState.settings.odometerDisplayMode == OdometerDisplayMode.DIGITAL,
                                testTag = "odometer_mode_chip_digital",
                                onClick = { onSetOdometerDisplayMode(OdometerDisplayMode.DIGITAL) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = stringResource(R.string.settings_card_equalizer_title),
                        subtitle = stringResource(R.string.settings_card_equalizer_desc),
                        checked = uiState.settings.showEqualizerCard,
                        testTag = "switch_card_equalizer",
                        onCheckedChange = { onSetCardVisible(DashboardCard.EQUALIZER, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = androidx.compose.material.icons.Icons.Outlined.AccessTime,
                        title = stringResource(R.string.settings_card_clock_title),
                        subtitle = stringResource(R.string.settings_card_clock_desc),
                        checked = uiState.settings.showClockCard,
                        testTag = "switch_card_clock",
                        onCheckedChange = { onSetCardVisible(DashboardCard.CLOCK, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.WbSunny,
                        title = stringResource(R.string.settings_card_weather_title),
                        subtitle = stringResource(R.string.settings_card_weather_desc),
                        checked = uiState.settings.showWeatherCard,
                        testTag = "switch_card_weather",
                        onCheckedChange = { onSetCardVisible(DashboardCard.WEATHER, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = stringResource(R.string.settings_card_photos_title),
                        subtitle = stringResource(R.string.settings_card_photos_desc),
                        checked = uiState.settings.showPhotosCard,
                        testTag = "switch_card_photos",
                        onCheckedChange = { onSetCardVisible(DashboardCard.PHOTOS, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = stringResource(R.string.settings_card_notifications_title),
                        subtitle = stringResource(R.string.settings_card_notifications_desc),
                        checked = uiState.settings.showNotificationsCard,
                        testTag = "switch_card_notifications",
                        onCheckedChange = { onSetCardVisible(DashboardCard.NOTIFICATIONS, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.BatteryChargingFull,
                        title = stringResource(R.string.settings_card_phone_battery_title),
                        subtitle = stringResource(R.string.settings_card_phone_battery_desc),
                        checked = uiState.settings.showPhoneBatteryCard,
                        testTag = "switch_card_phone_battery",
                        onCheckedChange = { onSetCardVisible(DashboardCard.PHONE_BATTERY, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    CardTransparencySelectorRow(
                        currentOpacity = uiState.settings.cardOpacity,
                        onOpacityChanged = onSetCardOpacity
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onResetAllCardsAndLayouts)
                            .padding(20.dp)
                            .testTag("reset_cards_layout_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = stringResource(R.string.settings_reset_cards_layout),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                SettingsSection(title = stringResource(R.string.settings_section_power)) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = stringResource(R.string.settings_theme_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ThemeChip(
                                label = stringResource(R.string.theme_oled),
                                selected = uiState.settings.themeMode == LauncherThemeMode.OLED,
                                testTag = "theme_chip_oled",
                                onClick = { onSetThemeMode(LauncherThemeMode.OLED) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChip(
                                label = stringResource(R.string.theme_dark),
                                selected = uiState.settings.themeMode == LauncherThemeMode.DARK,
                                testTag = "theme_chip_dark",
                                onClick = { onSetThemeMode(LauncherThemeMode.DARK) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeChip(
                                label = stringResource(R.string.theme_light),
                                selected = uiState.settings.themeMode == LauncherThemeMode.LIGHT,
                                testTag = "theme_chip_light",
                                onClick = { onSetThemeMode(LauncherThemeMode.LIGHT) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Normal & Neon Color Accent Selector
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = stringResource(R.string.settings_colors_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = stringResource(R.string.settings_colors_normal).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AccentColorGroup(
                            items = listOf(
                                LauncherAccentStyle.NORMAL_TEAL to stringResource(R.string.color_normal_teal),
                                LauncherAccentStyle.NORMAL_BLUE to stringResource(R.string.color_normal_blue),
                                LauncherAccentStyle.NORMAL_AMBER to stringResource(R.string.color_normal_amber),
                                LauncherAccentStyle.NORMAL_EMERALD to stringResource(R.string.color_normal_emerald)
                            ),
                            selectedStyle = uiState.settings.accentStyle,
                            onSelect = onSetAccentStyle
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = stringResource(R.string.settings_colors_neon).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AccentColorGroup(
                            items = listOf(
                                LauncherAccentStyle.NEON_CYAN to stringResource(R.string.color_neon_cyan),
                                LauncherAccentStyle.NEON_LIME to stringResource(R.string.color_neon_lime),
                                LauncherAccentStyle.NEON_MAGENTA to stringResource(R.string.color_neon_magenta),
                                LauncherAccentStyle.NEON_ORANGE to stringResource(R.string.color_neon_orange)
                            ),
                            selectedStyle = uiState.settings.accentStyle,
                            onSelect = onSetAccentStyle
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // UI Scale Selector (emulator / wide display preview scaling)
                    UiScaleSelectorRow(
                        currentScale = uiState.settings.uiScale,
                        onScaleCommitted = onSetUiScale
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_show_icons_title),
                        subtitle = stringResource(R.string.settings_show_icons_desc),
                        checked = uiState.settings.showIcons,
                        testTag = "switch_show_icons",
                        onCheckedChange = onSetShowIcons
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_auto_launch_title),
                        subtitle = stringResource(R.string.settings_auto_launch_desc),
                        checked = uiState.settings.autoLaunchSingleMatch,
                        testTag = "switch_auto_launch",
                        onCheckedChange = onSetAutoLaunchSingleMatch
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_clock_24h_title),
                        subtitle = stringResource(R.string.settings_clock_24h_desc),
                        checked = uiState.settings.use24HourClock,
                        testTag = "switch_24h_clock",
                        onCheckedChange = onSetUse24HourClock
                    )
                }

                SettingsSection(title = stringResource(R.string.settings_section_apps)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = uiState.hiddenApps.isNotEmpty()) {
                                showHiddenApps = !showHiddenApps
                            }
                            .padding(20.dp)
                            .testTag("settings_hidden_apps_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_hidden_apps_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (uiState.hiddenApps.isEmpty()) {
                                    stringResource(R.string.settings_hidden_apps_empty)
                                } else {
                                    stringResource(
                                        R.string.settings_hidden_apps_count,
                                        uiState.hiddenApps.size
                                    )
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (showHiddenApps && uiState.hiddenApps.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            uiState.hiddenApps.forEach { hiddenApp ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = hiddenApp.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onUnhideApp(hiddenApp) }) {
                                        Text(stringResource(R.string.action_unhide))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.settings_perf_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_perf_mem_format,
                                    uiState.memoryUsageMb,
                                    uiState.allVisibleApps.size
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val bootText = if (uiState.settings.lastBootTimestamp > 0L) {
                                val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                                stringResource(
                                    R.string.settings_perf_boot_format,
                                    fmt.format(Date(uiState.settings.lastBootTimestamp))
                                )
                            } else {
                                stringResource(R.string.settings_perf_boot_none)
                            }
                            Text(
                                text = bootText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.settings_perf_zero_services),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentColorGroup(
    items: List<Pair<LauncherAccentStyle, String>>,
    selectedStyle: LauncherAccentStyle,
    onSelect: (LauncherAccentStyle) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val singleRow = maxWidth >= 460.dp
        if (singleRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEach { (style, label) ->
                    AccentColorChip(
                        style = style,
                        label = label,
                        selected = selectedStyle == style,
                        onClick = { onSelect(style) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (style, label) ->
                            AccentColorChip(
                                style = style,
                                label = label,
                                selected = selectedStyle == style,
                                onClick = { onSelect(style) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentColorChip(
    style: LauncherAccentStyle,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) style.previewColor
            else if (style.isNeon) style.previewColor.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("color_chip_${style.storageKey}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(style.previewColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ThemeChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun UiScaleSelectorRow(
    currentScale: Float,
    onScaleCommitted: (Float) -> Unit
) {
    var draftScale by remember(currentScale) { mutableFloatStateOf(currentScale) }
    val pct = (draftScale * 100f).roundToInt()
    val presets = listOf(0.60f, 0.70f, 0.80f, 1.00f, 1.15f)

    Column(modifier = Modifier.padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_ui_scale_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.settings_ui_scale_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("ui_scale_value_badge")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Slider(
            value = draftScale,
            onValueChange = { draftScale = it },
            onValueChangeFinished = {
                val snapped = (draftScale * 20f).roundToInt() / 20f
                draftScale = snapped
                onScaleCommitted(snapped)
            },
            valueRange = 0.55f..1.25f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ui_scale_slider")
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                val presetPct = (preset * 100f).roundToInt()
                val selected = abs(currentScale - preset) < 0.025f
                Surface(
                    onClick = {
                        draftScale = preset
                        onScaleCommitted(preset)
                    },
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("ui_scale_chip_$presetPct")
                ) {
                    Text(
                        text = "$presetPct%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CardTransparencySelectorRow(
    currentOpacity: Float,
    onOpacityChanged: (Float, Boolean) -> Unit
) {
    val transparencyFraction = LauncherSettingsState.transparencyFraction(currentOpacity)
    val transparencyPct = LauncherSettingsState.transparencyPercent(currentOpacity)
    val presets = listOf(0.0f, 0.25f, 0.50f, 0.75f, 0.90f)
    val glowPrimary = MaterialTheme.colorScheme.primary
    val glowSecondary = MaterialTheme.colorScheme.secondary

    Column(modifier = Modifier.padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Opacity,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_card_transparency_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.settings_card_transparency_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "$transparencyPct%",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("card_transparency_value_badge")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.background)
                .drawBehind {
                    val radius = size.maxDimension * 0.7f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowPrimary.copy(alpha = 0.35f), Color.Transparent),
                            center = Offset(size.width * 0.2f, size.height * 0.35f),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(size.width * 0.2f, size.height * 0.35f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowSecondary.copy(alpha = 0.30f), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.7f),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(size.width * 0.85f, size.height * 0.7f)
                    )
                }
                .padding(12.dp)
        ) {
            Surface(
                color = effectiveCardSurfaceColor(
                    baseColor = MaterialTheme.colorScheme.surface,
                    cardOpacity = currentOpacity
                ),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.card_transparency_preview_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.card_transparency_preview_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "$transparencyPct%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Slider(
            value = transparencyFraction,
            onValueChange = { frac ->
                onOpacityChanged(LauncherSettingsState.opacityFromTransparency(frac), false)
            },
            onValueChangeFinished = {
                val snapped = (transparencyFraction * 20f).roundToInt() / 20f
                onOpacityChanged(LauncherSettingsState.opacityFromTransparency(snapped), true)
            },
            valueRange = 0f..1f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_transparency_slider")
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { presetFrac ->
                val presetPct = (presetFrac * 100f).roundToInt()
                val selected = abs(transparencyFraction - presetFrac) < 0.03f
                Surface(
                    onClick = {
                        onOpacityChanged(LauncherSettingsState.opacityFromTransparency(presetFrac), true)
                    },
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("card_transparency_chip_$presetPct")
                ) {
                    Text(
                        text = "$presetPct%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
