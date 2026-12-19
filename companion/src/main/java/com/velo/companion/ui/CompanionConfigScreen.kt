package com.velo.companion.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velo.companion.CompanionUiState
import com.velo.companion.R

@Composable
fun CompanionConfigScreen(
    uiState: CompanionUiState,
    onToggleService: (Boolean) -> Unit,
    onSaveWifiHost: (String) -> Unit,
    onSelectBtDevice: (String) -> Unit,
    onRefreshDevices: () -> Unit,
    onToggleSendMedia: (Boolean) -> Unit,
    onToggleSendGps: (Boolean) -> Unit,
    onToggleSendBattery: (Boolean) -> Unit,
    onToggleSendChat: (Boolean) -> Unit,
    onToggleStartOnBoot: (Boolean) -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onStereoSettingChanged: (String, String) -> Unit = { _, _ -> },
    onPushAllStereoSettings: () -> Unit = {},
    onPullAllStereoSettings: () -> Unit = {},
    onResetStereoCards: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val config = uiState.config
    val status = uiState.status
    val perms = uiState.permissions
    var wifiIpDraft by remember(config.wifiHost) { mutableStateOf(config.wifiHost) }
    var activeTab by remember { mutableStateOf(0) } // 0 = Link & Permissions, 1 = Stereo Live Config

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .testTag("companion_config_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = stringResource(R.string.app_name),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.companion_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Two-tab selector: Link/Permissions vs Live Stereo Dashboard Config
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tab0Selected = activeTab == 0
                        val tab1Selected = activeTab == 1
                        Surface(
                            onClick = { activeTab = 0 },
                            color = if (tab0Selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (tab0Selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tab_link_setup")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Conexión y permisos",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (tab0Selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (tab0Selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            onClick = { activeTab = 1 },
                            color = if (tab1Selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (tab1Selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tab_stereo_settings")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Ajustes del estéreo",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (tab1Selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (tab1Selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (activeTab == 1) {
                    item {
                        StereoDashboardSettingsCards(
                            config = uiState.stereoConfig,
                            isConnected = status.isAnyConnected,
                            onSettingChanged = onStereoSettingChanged,
                            onPushAll = onPushAllStereoSettings,
                            onPullAll = onPullAllStereoSettings,
                            onResetCards = onResetStereoCards
                        )
                    }
                } else {

                // Master Service & Link Status
                item {
                    ConfigCard(title = stringResource(R.string.service_section_title)) {
                        ConfigSwitchRow(
                            icon = Icons.Outlined.PowerSettingsNew,
                            title = stringResource(R.string.service_toggle_label),
                            subtitle = stringResource(R.string.service_toggle_desc),
                            checked = config.serviceEnabled,
                            onCheckedChange = onToggleService,
                            testTag = "switch_service_enabled"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusBadge(
                                icon = if (status.isWifiConnected) Icons.Rounded.Wifi else Icons.Outlined.Wifi,
                                text = stringResource(
                                    if (status.isWifiConnected) R.string.status_wifi_connected
                                    else R.string.status_wifi_waiting
                                ),
                                active = status.isWifiConnected,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadge(
                                icon = if (status.isBluetoothConnected) Icons.Rounded.BluetoothConnected else Icons.Outlined.Bluetooth,
                                text = stringResource(
                                    if (status.isBluetoothConnected) R.string.status_bt_connected
                                    else R.string.status_bt_waiting
                                ),
                                active = status.isBluetoothConnected,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.status_packets_format, status.packetsSent),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("companion_packets_sent")
                        )
                    }
                }

                // Connection Setup (Wi-Fi IP / NSD & Paired Bluetooth)
                item {
                    ConfigCard(
                        title = stringResource(R.string.connection_section_title),
                        headerAction = {
                            IconButton(
                                onClick = onRefreshDevices,
                                modifier = Modifier.testTag("btn_refresh_devices")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.refresh_devices_cd),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    ) {
                        val detectedHost = status.discoveredCarHost
                        if (!detectedHost.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.detected_stereo_format, detectedHost),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = {
                                            wifiIpDraft = detectedHost
                                            onSaveWifiHost(detectedHost)
                                        },
                                        modifier = Modifier.testTag("btn_use_detected_ip")
                                    ) {
                                        Text(text = stringResource(R.string.use_detected_ip))
                                    }
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.wifi_ip_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = wifiIpDraft,
                                onValueChange = { wifiIpDraft = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.wifi_ip_hint),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_wifi_ip")
                            )
                            Button(
                                onClick = { onSaveWifiHost(wifiIpDraft) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("btn_save_wifi_ip")
                            ) {
                                Text(
                                    text = stringResource(R.string.save_connect_btn),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )

                        Text(
                            text = stringResource(R.string.bt_devices_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (status.pairedBtDevices.isEmpty()) {
                            Text(
                                text = stringResource(R.string.bt_devices_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                status.pairedBtDevices.forEach { device ->
                                    val selected = config.btAddress == device.address
                                    Surface(
                                        onClick = {
                                            onSelectBtDevice(if (selected) "" else device.address)
                                        },
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("bt_device_${device.address}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) Icons.Rounded.BluetoothConnected else Icons.Outlined.Bluetooth,
                                                    contentDescription = null,
                                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Column {
                                                    Text(
                                                        text = device.name,
                                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = device.address,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Telemetry Streams Configuration
                item {
                    ConfigCard(title = stringResource(R.string.streams_section_title)) {
                        ConfigSwitchRow(
                            icon = Icons.Outlined.MusicNote,
                            title = stringResource(R.string.stream_media_title),
                            subtitle = stringResource(R.string.stream_media_desc),
                            checked = config.sendMedia,
                            onCheckedChange = onToggleSendMedia,
                            testTag = "switch_send_media"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ConfigSwitchRow(
                            icon = Icons.Outlined.LocationOn,
                            title = stringResource(R.string.stream_gps_title),
                            subtitle = stringResource(R.string.stream_gps_desc),
                            checked = config.sendGps,
                            onCheckedChange = onToggleSendGps,
                            testTag = "switch_send_gps"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ConfigSwitchRow(
                            icon = Icons.Outlined.BatteryChargingFull,
                            title = stringResource(R.string.stream_battery_title),
                            subtitle = stringResource(R.string.stream_battery_desc),
                            checked = config.sendBattery,
                            onCheckedChange = onToggleSendBattery,
                            testTag = "switch_send_battery"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ConfigSwitchRow(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = stringResource(R.string.stream_chat_title),
                            subtitle = stringResource(R.string.stream_chat_desc),
                            checked = config.sendChat,
                            onCheckedChange = onToggleSendChat,
                            testTag = "switch_send_chat"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ConfigSwitchRow(
                            icon = Icons.Outlined.PowerSettingsNew,
                            title = stringResource(R.string.start_on_boot_title),
                            subtitle = stringResource(R.string.start_on_boot_desc),
                            checked = config.startOnBoot,
                            onCheckedChange = onToggleStartOnBoot,
                            testTag = "switch_start_on_boot"
                        )
                    }
                }

                // Required Permissions Checklist
                item {
                    ConfigCard(title = stringResource(R.string.permissions_section_title)) {
                        PermissionItemRow(
                            icon = Icons.Outlined.Notifications,
                            title = stringResource(R.string.perm_notif_access_title),
                            subtitle = stringResource(R.string.perm_notif_access_desc),
                            granted = perms.hasNotificationAccess,
                            onConfigure = onRequestNotificationAccess,
                            testTag = "btn_perm_notif_access"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        PermissionItemRow(
                            icon = Icons.Outlined.LocationOn,
                            title = stringResource(R.string.perm_location_title),
                            subtitle = stringResource(R.string.perm_location_desc),
                            granted = perms.hasLocationPermission,
                            onConfigure = onRequestLocationPermission,
                            testTag = "btn_perm_location"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        PermissionItemRow(
                            icon = Icons.Outlined.Bluetooth,
                            title = stringResource(R.string.perm_bluetooth_title),
                            subtitle = stringResource(R.string.perm_bluetooth_desc),
                            granted = perms.hasBluetoothPermission,
                            onConfigure = onRequestBluetoothPermission,
                            testTag = "btn_perm_bluetooth"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        PermissionItemRow(
                            icon = Icons.Outlined.Security,
                            title = stringResource(R.string.perm_post_notif_title),
                            subtitle = stringResource(R.string.perm_post_notif_desc),
                            granted = perms.hasPostNotificationsPermission,
                            onConfigure = onRequestPostNotificationPermission,
                            testTag = "btn_perm_post_notif"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        PermissionItemRow(
                            icon = Icons.Outlined.BatteryChargingFull,
                            title = stringResource(R.string.perm_battery_title),
                            subtitle = stringResource(R.string.perm_battery_desc),
                            granted = perms.isBatteryOptimizationIgnored,
                            onConfigure = onRequestBatteryOptimization,
                            testTag = "btn_perm_battery"
                        )
                    }
                }
                } // end else (activeTab == 0)
            }
        }
    }
}

@Composable
private fun ConfigCard(
    title: String,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                if (headerAction != null) {
                    headerAction()
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun StatusBadge(
    icon: ImageVector,
    text: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ConfigSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PermissionItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onConfigure: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    color = if (granted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                    },
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(if (granted) R.string.perm_granted else R.string.perm_missing),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (granted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FilledTonalButton(
            onClick = onConfigure,
            modifier = Modifier.testTag(testTag)
        ) {
            Text(text = stringResource(R.string.perm_configure))
        }
    }
}
