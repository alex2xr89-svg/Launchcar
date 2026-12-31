package com.example.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.delay
import com.example.R
import com.example.launcher.AppEntry
import com.example.launcher.AppUpdateCheckState
import com.example.launcher.CarEqualizerRepository
import com.example.launcher.ChatAppType
import com.example.launcher.CompanionBridgeRepository
import com.example.launcher.CompanionDeviceRole
import com.example.launcher.EqualizerPreset
import com.example.launcher.GpsSourceMode
import com.example.launcher.PeerWifiState
import com.example.launcher.LauncherSettingsState
import com.example.launcher.LauncherUiState
import com.example.launcher.OdometerBackgroundStyle
import com.example.launcher.OdometerDisplayMode
import com.example.launcher.OfflinePackStatus
import com.example.launcher.PhotoRepository
import com.example.launcher.SpanishVoicePacksState
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.MusicVisualizerStyle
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
    onSetBackgroundStyle: (LauncherBackgroundStyle) -> Unit,
    onPickCustomWallpaper: (Uri) -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onSetMusicVisualizerStyle: (MusicVisualizerStyle) -> Unit,
    onSetUiScale: (Float) -> Unit,
    onSetShowIcons: (Boolean) -> Unit,
    onSetAutoLaunchSingleMatch: (Boolean) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetCardVisible: (DashboardCard, Boolean) -> Unit,
    onSetOdometerDisplayMode: (OdometerDisplayMode) -> Unit,
    onSetOdometerBackgroundStyle: (OdometerBackgroundStyle) -> Unit = {},
    onSetCardOpacity: (Float, Boolean) -> Unit,
    onResetAllCardsAndLayouts: () -> Unit,
    onSetCompanionRole: (CompanionDeviceRole) -> Unit,
    onSetCompanionWifiHost: (String) -> Unit,
    onSetCompanionBtAddress: (String) -> Unit,
    onSetGpsSourceMode: (GpsSourceMode) -> Unit,
    onRefreshCompanionBridge: () -> Unit,
    onRetryCompanionBridge: () -> Unit = onRefreshCompanionBridge,
    savedHotspotPassphrase: String = "",
    onConnectPeerHotspot: (ssid: String, passphrase: String) -> Unit = { _, _ -> },
    onDisconnectPeerHotspot: () -> Unit = {},
    cloudLink: com.example.launcher.CloudLinkUiState = com.example.launcher.CloudLinkUiState(),
    onGoogleAuthSuccess: () -> Unit = {},
    onBeforeGoogleSignOut: suspend () -> Unit = {},
    onGoogleSignOutComplete: () -> Unit = {},
    onRegenerateCloudPin: () -> Unit = {},
    onJoinCloudPin: (String) -> Unit = {},
    onRetryCloudSession: () -> Unit = {},
    onOpenNotificationAccess: () -> Unit,
    onUnhideApp: (AppEntry) -> Unit,
    onSetAssistantName: (String) -> Unit = {},
    onSetAssistantWakeWordEnabled: (Boolean) -> Unit = {},
    onSetAssistantOfflineOnly: (Boolean) -> Unit = {},
    voicePacks: SpanishVoicePacksState = SpanishVoicePacksState(),
    onCheckSpanishPacks: () -> Unit = {},
    onDownloadSpanishStt: () -> Unit = {},
    onInstallSpanishTts: () -> Unit = {},
    onOpenVoiceSettings: () -> Unit = {},
    onToggleEqualizerEnabled: () -> Unit = {},
    onSelectEqualizerPreset: (EqualizerPreset) -> Unit = {},
    onEqualizerBandChange: (Int, Int, Boolean) -> Unit = { _, _, _ -> },
    onEqualizerBassBoostChange: (Int, Boolean) -> Unit = { _, _ -> },
    onResetEqualizerFlat: () -> Unit = {},
    onRefreshNotifications: () -> Unit = {},
    onClearChatNotifications: () -> Unit = {},
    onOpenChatApp: (ChatAppType) -> Boolean = { false },
    onAddPhotos: (List<Uri>) -> Unit = {},
    onSendPhotosToCar: () -> Unit = {},
    onClearAllPhotos: () -> Unit = {},
    appUpdateState: AppUpdateCheckState = AppUpdateCheckState.Idle,
    onCheckForUpdates: (String?) -> Unit = {},
    onShowUpdateDialog: () -> Unit = {},
    onOpenUpdateDownload: (Context, String?) -> Unit = { _, _ -> },
    onOpenReleasesPage: (Context, String?) -> Unit = { _, _ -> },
    onSetUpdateRepoSlug: (String) -> Unit = {},
    driverProfilesState: com.example.launcher.DriverProfilesState = com.example.launcher.DriverProfilesState(),
    onSwitchDriverProfile: (String) -> Unit = {},
    onCreateDriverProfile: (name: String, avatarColorHex: Long, copyCurrentSettings: Boolean) -> Unit = { _, _, _ -> },
    onUpdateDriverProfile: (profileId: String, newName: String, avatarColorHex: Long) -> Unit = { _, _, _ -> },
    onDeleteDriverProfile: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeSubScreen by remember { mutableStateOf<SettingsSubScreen?>(null) }

    BackHandler(enabled = activeSubScreen != null) {
        activeSubScreen = null
    }
    BackHandler(enabled = activeSubScreen == null, onBack = onBack)

    var showHiddenApps by remember { mutableStateOf(false) }
    var wifiIpDraft by remember(uiState.settings.companionWifiHost) {
        mutableStateOf(uiState.settings.companionWifiHost)
    }
    var peerSsidDraft by remember(uiState.settings.companionHotspotSsid) {
        mutableStateOf(uiState.settings.companionHotspotSsid)
    }
    var peerPassDraft by remember(savedHotspotPassphrase) {
        mutableStateOf(savedHotspotPassphrase)
    }
    var showPeerPassword by remember { mutableStateOf(false) }
    var assistantNameDraft by remember(uiState.settings.assistantName) {
        mutableStateOf(uiState.settings.assistantName)
    }

    LaunchedEffect(uiState.settings.companionRole, uiState.companionBridge.isWifiConnected) {
        onRefreshCompanionBridge()
        if (uiState.settings.companionRole != CompanionDeviceRole.OFF &&
            !uiState.companionBridge.isWifiConnected
        ) {
            while (true) {
                delay(4000L)
                onRefreshCompanionBridge()
            }
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshCompanionBridge()
    }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickCustomWallpaper(uri)
        }
    }

    val linkPhotosPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(PhotoRepository.MAX_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddPhotos(uris)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        val currentSub = activeSubScreen
        VeloSubScreenHeader(
            title = if (currentSub != null) {
                stringResource(currentSub.titleRes)
            } else {
                stringResource(R.string.settings_title)
            },
            subtitle = currentSub?.let { stringResource(it.subtitleRes) },
            onBack = {
                if (currentSub != null) {
                    activeSubScreen = null
                } else {
                    onBack()
                }
            },
            backTestTag = if (currentSub != null) "settings_submenu_back_button" else "settings_back_button"
        )

        Crossfade(
            targetState = currentSub,
            label = "settings_submenu_crossfade",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { targetSub ->
            val scrollState = remember(targetSub) { androidx.compose.foundation.ScrollState(0) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp)
                    .padding(top = 6.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (targetSub == null) 860.dp else 680.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    when (targetSub) {
                        null -> {
                            SettingsMenuHub(
                                uiState = uiState,
                                appUpdateState = appUpdateState,
                                driverProfilesState = driverProfilesState,
                                onSelectSubScreen = { activeSubScreen = it }
                            )
                        }
                        SettingsSubScreen.PROFILES -> {
                            DriverProfilesSubScreenContent(
                                profilesState = driverProfilesState,
                                onSwitchProfile = onSwitchDriverProfile,
                                onCreateProfile = onCreateDriverProfile,
                                onUpdateProfile = onUpdateDriverProfile,
                                onDeleteProfile = onDeleteDriverProfile
                            )
                        }
                        SettingsSubScreen.SYSTEM -> {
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
                        }
                        SettingsSubScreen.VOICE_AI -> {

                SettingsSection(title = stringResource(R.string.settings_section_voice_ai)) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.voice_ai_name_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.voice_ai_name_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = assistantNameDraft,
                                onValueChange = { if (it.length <= 24) assistantNameDraft = it },
                                singleLine = true,
                                placeholder = { Text(stringResource(R.string.voice_ai_name_hint)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_voice_ai_name_input")
                            )
                            androidx.compose.material3.Button(
                                onClick = { onSetAssistantName(assistantNameDraft) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_voice_ai_name_save")
                            ) {
                                Text(stringResource(R.string.voice_ai_name_save))
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.Mic,
                        title = stringResource(R.string.voice_ai_wake_title),
                        subtitle = stringResource(
                            R.string.voice_ai_wake_desc,
                            uiState.settings.assistantName
                        ),
                        checked = uiState.settings.assistantWakeWordEnabled,
                        testTag = "switch_voice_ai_wake_word",
                        onCheckedChange = onSetAssistantWakeWordEnabled
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.WifiOff,
                        title = stringResource(R.string.voice_ai_offline_title),
                        subtitle = stringResource(R.string.voice_ai_offline_desc),
                        checked = uiState.settings.assistantOfflineOnly,
                        testTag = "switch_voice_ai_offline_only",
                        onCheckedChange = onSetAssistantOfflineOnly
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Spanish offline STT pack status + download action
                    val sttSubtitle = when (voicePacks.sttStatus) {
                        OfflinePackStatus.INSTALLED ->
                            voicePacks.statusMessage ?: stringResource(R.string.voice_ai_pack_installed)
                        OfflinePackStatus.DOWNLOADING -> {
                            val pct = voicePacks.sttDownloadPercent
                            if (pct != null) {
                                stringResource(R.string.voice_ai_pack_downloading_pct, pct)
                            } else {
                                stringResource(R.string.voice_ai_pack_downloading)
                            }
                        }
                        else -> voicePacks.statusMessage ?: stringResource(R.string.voice_ai_pack_missing)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (voicePacks.sttStatus == OfflinePackStatus.INSTALLED) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Outlined.Translate
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.voice_ai_pack_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = sttSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (voicePacks.sttStatus == OfflinePackStatus.CHECKING ||
                                voicePacks.sttStatus == OfflinePackStatus.DOWNLOADING
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp)
                                        .size(20.dp)
                                )
                            } else {
                                IconButton(
                                    onClick = onCheckSpanishPacks,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("btn_refresh_spanish_pack")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.voice_ai_pack_refresh_cd),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        if (voicePacks.sttStatus != OfflinePackStatus.DOWNLOADING &&
                            voicePacks.sttStatus != OfflinePackStatus.CHECKING
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (voicePacks.sttStatus != OfflinePackStatus.INSTALLED &&
                                    voicePacks.sttStatus != OfflinePackStatus.UNSUPPORTED
                                ) {
                                    FilledTonalButton(
                                        onClick = onDownloadSpanishStt,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("btn_download_spanish_pack")
                                    ) {
                                        Text(stringResource(R.string.voice_ai_pack_download_button))
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenVoiceSettings,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_open_voice_settings")
                                ) {
                                    Text(stringResource(R.string.voice_ai_pack_open_settings))
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Spanish TTS voice data row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (voicePacks.ttsInstalled) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RecordVoiceOver
                            },
                            contentDescription = null,
                            tint = if (voicePacks.ttsInstalled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.voice_ai_tts_pack_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(
                                    if (voicePacks.ttsInstalled) R.string.voice_ai_tts_pack_installed
                                    else R.string.voice_ai_tts_pack_missing
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (voicePacks.ttsInstalled) {
                            OutlinedButton(
                                onClick = onOpenVoiceSettings,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_open_tts_settings")
                            ) {
                                Text(stringResource(R.string.voice_ai_pack_open_settings))
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onInstallSpanishTts,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_install_spanish_tts")
                            ) {
                                Text(stringResource(R.string.voice_ai_tts_pack_button))
                            }
                        }
                    }
                }
                        }
                        SettingsSubScreen.LINK -> {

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
                                        bridge.isWifiServerListening -> "Escuchando (${bridge.localIpAddresses.firstOrNull() ?: "sin IP"}:${CompanionBridgeRepository.WIFI_PORT})"
                                        uiState.settings.companionRole == CompanionDeviceRole.PHONE_TRANSMITTER && !bridge.discoveredCarHost.isNullOrBlank() -> "Auto: ${bridge.discoveredCarHost}:${CompanionBridgeRepository.WIFI_PORT}"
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
                                if (cloudLink.isSignedIn || bridge.isCloudConnected) {
                                    append(" · Nube: ")
                                    append(
                                        when {
                                            bridge.isCloudConnected -> "Conectado"
                                            cloudLink.isSessionActive -> "Lista"
                                            else -> "Esperando"
                                        }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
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
                                    if (uiState.settings.companionRole == CompanionDeviceRole.CAR_RECEIVER) {
                                        val detailParts = buildList {
                                            if (bridge.localIpAddresses.isNotEmpty()) {
                                                add("IP: " + bridge.localIpAddresses.joinToString(" · ") { "$it:${CompanionBridgeRepository.WIFI_PORT}" })
                                            }
                                            if (!bridge.localBluetoothName.isNullOrBlank()) {
                                                add("BT: ${bridge.localBluetoothName}")
                                            }
                                            if (bridge.isNsdRegistered) {
                                                add("Auto-detección activa")
                                            }
                                        }
                                        if (detailParts.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = detailParts.joinToString("  |  "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.testTag("link_receiver_details")
                                            )
                                        }
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    OutlinedButton(
                                        onClick = onRetryCompanionBridge,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("link_retry_button")
                                    ) {
                                        Text(text = stringResource(R.string.link_retry_button))
                                    }
                                    if (bridge.hasBluetoothPermission && !bridge.isBluetoothAdapterEnabled) {
                                        OutlinedButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                                }
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("link_open_bt_settings")
                                        ) {
                                            Text(text = stringResource(R.string.link_open_bt_button))
                                        }
                                    }
                                }
                            }
                            val activeError = buildList {
                                if (!bridge.isWifiConnected && !bridge.lastWifiError.isNullOrBlank()) {
                                    add(bridge.lastWifiError)
                                }
                                if (!bridge.isBluetoothConnected && !bridge.lastBtError.isNullOrBlank()) {
                                    add(bridge.lastBtError)
                                }
                            }.joinToString(" · ")
                            if (activeError.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = activeError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("link_error_summary")
                                )
                            }
                        }
                    }

                    if (uiState.settings.companionRole != CompanionDeviceRole.OFF) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        val isCarRole = uiState.settings.companionRole == CompanionDeviceRole.CAR_RECEIVER
                        val hotspotBadgeText = when {
                            bridge.isWifiConnected -> stringResource(R.string.link_hotspot_badge_connected)
                            !isCarRole && bridge.peerWifiState == PeerWifiState.CONNECTED -> stringResource(R.string.link_peer_wifi_badge_connected)
                            !isCarRole && bridge.peerWifiState == PeerWifiState.CONNECTING -> stringResource(R.string.link_peer_wifi_badge_connecting)
                            bridge.isLocalHotspotActive -> stringResource(R.string.link_hotspot_badge_active)
                            !isCarRole && !bridge.wifiGatewayIp.isNullOrBlank() -> stringResource(R.string.link_hotspot_badge_wifi_ready)
                            else -> stringResource(R.string.link_hotspot_badge_idle)
                        }
                        val hotspotBadgeHighlighted = bridge.isWifiConnected || bridge.isLocalHotspotActive ||
                            (!isCarRole && (bridge.peerWifiState == PeerWifiState.CONNECTED ||
                                bridge.peerWifiState == PeerWifiState.CONNECTING ||
                                !bridge.wifiGatewayIp.isNullOrBlank()))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                                .testTag("link_hotspot_card"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WifiTethering,
                                    contentDescription = null,
                                    tint = if (hotspotBadgeHighlighted) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.link_hotspot_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = if (hotspotBadgeHighlighted) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("link_hotspot_status_badge")
                                ) {
                                    Text(
                                        text = hotspotBadgeText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (hotspotBadgeHighlighted) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(
                                    if (isCarRole) R.string.link_hotspot_car_desc
                                    else R.string.link_hotspot_phone_desc
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val hotspotIpDetail = when {
                                isCarRole -> {
                                    val ip = bridge.localHotspotIp ?: bridge.localIpAddresses.firstOrNull()
                                    val serverState = when {
                                        bridge.isWifiConnected -> "Conectado"
                                        bridge.isWifiServerListening -> "TCP ${CompanionBridgeRepository.WIFI_PORT}: Escuchando"
                                        else -> "TCP ${CompanionBridgeRepository.WIFI_PORT}: Esperando"
                                    }
                                    if (!ip.isNullOrBlank()) {
                                        "${stringResource(R.string.link_hotspot_ip_format, ip, CompanionBridgeRepository.WIFI_PORT)} · $serverState"
                                    } else {
                                        serverState
                                    }
                                }
                                !isCarRole && !bridge.wifiGatewayIp.isNullOrBlank() ->
                                    stringResource(R.string.link_hotspot_gateway_format, bridge.wifiGatewayIp)
                                else -> null
                            }
                            if (hotspotIpDetail != null) {
                                Text(
                                    text = hotspotIpDetail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCarRole && !bridge.isWifiServerListening && !bridge.isWifiConnected) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.testTag("link_hotspot_ip_detail")
                                )
                            }
                            if (isCarRole && !bridge.hotspotDiagStatus.isNullOrBlank()) {
                                Text(
                                    text = bridge.hotspotDiagStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (bridge.isWifiConnected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.testTag("link_hotspot_diag_status")
                                )
                            }
                            if (isCarRole) {
                                SimpleFlowRow(
                                    horizontalSpacing = 8.dp,
                                    verticalSpacing = 8.dp
                                ) {
                                    FilledTonalButton(
                                        onClick = { openHotspotSettings(context) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("link_open_hotspot_settings")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WifiTethering,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.link_hotspot_open_button))
                                    }
                                    OutlinedButton(
                                        onClick = { openWifiSettings(context) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("link_open_wifi_settings")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Wifi,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.link_wifi_open_button))
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = peerSsidDraft,
                                        onValueChange = { peerSsidDraft = it },
                                        label = { Text(text = stringResource(R.string.link_peer_wifi_ssid_label)) },
                                        placeholder = { Text(text = stringResource(R.string.link_peer_wifi_ssid_hint)) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("link_peer_wifi_ssid_input")
                                    )
                                    OutlinedTextField(
                                        value = peerPassDraft,
                                        onValueChange = { peerPassDraft = it },
                                        label = { Text(text = stringResource(R.string.link_peer_wifi_pass_label)) },
                                        singleLine = true,
                                        visualTransformation = if (showPeerPassword) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showPeerPassword = !showPeerPassword },
                                                modifier = Modifier.testTag("link_peer_wifi_toggle_pass")
                                            ) {
                                                Icon(
                                                    imageVector = if (showPeerPassword) {
                                                        Icons.Outlined.VisibilityOff
                                                    } else {
                                                        Icons.Outlined.Visibility
                                                    },
                                                    contentDescription = stringResource(
                                                        if (showPeerPassword) R.string.link_peer_wifi_hide_pass_cd
                                                        else R.string.link_peer_wifi_show_pass_cd
                                                    )
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("link_peer_wifi_pass_input")
                                    )
                                    if (!bridge.peerWifiMessage.isNullOrBlank()) {
                                        Text(
                                            text = bridge.peerWifiMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = when (bridge.peerWifiState) {
                                                PeerWifiState.UNAVAILABLE, PeerWifiState.UNSUPPORTED ->
                                                    MaterialTheme.colorScheme.error
                                                PeerWifiState.CONNECTED ->
                                                    MaterialTheme.colorScheme.primary
                                                else ->
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.testTag("link_peer_wifi_status")
                                        )
                                    }
                                    SimpleFlowRow(
                                        horizontalSpacing = 8.dp,
                                        verticalSpacing = 8.dp
                                    ) {
                                        if (bridge.peerWifiState == PeerWifiState.CONNECTING ||
                                            bridge.peerWifiState == PeerWifiState.CONNECTED
                                        ) {
                                            OutlinedButton(
                                                onClick = onDisconnectPeerHotspot,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("link_peer_wifi_disconnect_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.WifiOff,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(
                                                        if (bridge.peerWifiState == PeerWifiState.CONNECTING) {
                                                            R.string.link_peer_wifi_connecting_button
                                                        } else {
                                                            R.string.link_peer_wifi_disconnect_button
                                                        }
                                                    )
                                                )
                                            }
                                        } else {
                                            FilledTonalButton(
                                                onClick = { onConnectPeerHotspot(peerSsidDraft, peerPassDraft) },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("link_peer_wifi_connect_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.WifiTethering,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = stringResource(R.string.link_peer_wifi_connect_button))
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { openWifiSettings(context) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("link_open_wifi_settings")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Wifi,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(text = stringResource(R.string.link_wifi_connect_button))
                                        }
                                        OutlinedButton(
                                            onClick = { openHotspotSettings(context) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("link_open_hotspot_settings")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.WifiTethering,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(text = stringResource(R.string.link_hotspot_open_button))
                                        }
                                    }
                                }
                            }
                            Text(
                                text = stringResource(R.string.link_hotspot_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        CloudLinkPanel(
                            role = uiState.settings.companionRole,
                            bridge = bridge,
                            cloudLink = cloudLink,
                            onGoogleAuthSuccess = onGoogleAuthSuccess,
                            onBeforeGoogleSignOut = onBeforeGoogleSignOut,
                            onGoogleSignOutComplete = onGoogleSignOutComplete,
                            onRegeneratePin = onRegenerateCloudPin,
                            onJoinPin = onJoinCloudPin,
                            onRetryCloudSession = onRetryCloudSession
                        )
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val activeThumb = uiState.photos.activeBitmap
                            if (activeThumb != null) {
                                Image(
                                    bitmap = activeThumb,
                                    contentDescription = stringResource(R.string.link_photos_title),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoLibrary,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.link_photos_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = stringResource(
                                        R.string.link_photos_count_format,
                                        uiState.photos.photoPaths.size,
                                        PhotoRepository.MAX_PHOTOS
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.link_photos_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        SimpleFlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 8.dp
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    linkPhotosPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_link_pick_photos_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.link_photos_pick_button))
                            }

                            if (uiState.photos.photoPaths.isNotEmpty() && uiState.companionBridge.isAnyLinkConnected) {
                                OutlinedButton(
                                    onClick = onSendPhotosToCar,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_link_send_photos_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.link_photos_send_button))
                                }
                            }

                            if (uiState.photos.photoPaths.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onClearAllPhotos,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_link_clear_photos_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.link_photos_clear_button))
                                }
                            }
                        }
                    }
                }
                        }
                        SettingsSubScreen.CARDS -> {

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

                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = stringResource(R.string.settings_visualizer_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.settings_visualizer_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MusicSpectrumVisualizer(
                                isPlaying = true,
                                equalizer = uiState.equalizer,
                                style = uiState.settings.musicVisualizerStyle,
                                playbackSpeed = 1f,
                                barCount = 26,
                                accentPrimary = MaterialTheme.colorScheme.primary,
                                accentSecondary = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .height(34.dp)
                                    .testTag("visualizer_live_preview")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        SimpleFlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 8.dp
                        ) {
                            val visLabels = listOf(
                                MusicVisualizerStyle.BARS to stringResource(R.string.visualizer_bars),
                                MusicVisualizerStyle.WAVE to stringResource(R.string.visualizer_wave),
                                MusicVisualizerStyle.MIRROR to stringResource(R.string.visualizer_mirror),
                                MusicVisualizerStyle.LED_DOTS to stringResource(R.string.visualizer_led_dots),
                                MusicVisualizerStyle.PULSE_RING to stringResource(R.string.visualizer_pulse_ring)
                            )
                            visLabels.forEach { (style, label) ->
                                ThemeChip(
                                    label = label,
                                    selected = uiState.settings.musicVisualizerStyle == style,
                                    testTag = "visualizer_chip_${style.storageKey}",
                                    onClick = { onSetMusicVisualizerStyle(style) }
                                )
                            }
                        }
                    }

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
                        SimpleFlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 8.dp
                        ) {
                            val odoModes = listOf(
                                OdometerDisplayMode.TECH_GLOW to stringResource(R.string.odometer_mode_tech_glow),
                                OdometerDisplayMode.ANALOG to stringResource(R.string.odometer_mode_analog),
                                OdometerDisplayMode.DIGITAL to stringResource(R.string.odometer_mode_digital),
                                OdometerDisplayMode.HUD_ARC to stringResource(R.string.odometer_mode_hud_arc),
                                OdometerDisplayMode.MINIMAL_SPLIT to stringResource(R.string.odometer_mode_minimal_split),
                                OdometerDisplayMode.RALLY_TWIN to stringResource(R.string.odometer_mode_rally_twin)
                            )
                            odoModes.forEach { (mode, label) ->
                                ThemeChip(
                                    label = label,
                                    selected = uiState.settings.odometerDisplayMode == mode,
                                    testTag = "odometer_mode_chip_${mode.storageKey}",
                                    onClick = { onSetOdometerDisplayMode(mode) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.odometer_bg_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.odometer_bg_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SimpleFlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 8.dp
                        ) {
                            OdometerBackgroundStyle.entries.forEach { bgStyle ->
                                val selected = uiState.settings.odometerBackgroundStyle == bgStyle
                                val swatchColor = odometerBackgroundBaseColor(bgStyle)
                                    ?: MaterialTheme.colorScheme.surface
                                Surface(
                                    onClick = { onSetOdometerBackgroundStyle(bgStyle) },
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_odometer_bg_${bgStyle.storageKey}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                drawCircle(
                                                    color = if (bgStyle == OdometerBackgroundStyle.WHITE) {
                                                        Color(0xFF475569)
                                                    } else {
                                                        Color.White.copy(alpha = 0.5f)
                                                    },
                                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                                )
                                            }
                                        }
                                        Text(
                                            text = odometerBackgroundLabel(bgStyle),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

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
                        icon = Icons.Outlined.PhotoLibrary,
                        title = stringResource(R.string.settings_card_photos_title),
                        subtitle = stringResource(R.string.settings_card_photos_desc),
                        checked = uiState.settings.showPhotosCard,
                        testTag = "switch_card_photos",
                        onCheckedChange = { onSetCardVisible(DashboardCard.PHOTOS, it) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    SettingsSwitchRow(
                        icon = Icons.Outlined.DirectionsCar,
                        title = stringResource(R.string.settings_card_android_auto_title),
                        subtitle = stringResource(R.string.settings_card_android_auto_desc),
                        checked = uiState.settings.showAndroidAutoCard,
                        testTag = "switch_card_android_auto",
                        onCheckedChange = { onSetCardVisible(DashboardCard.ANDROID_AUTO, it) }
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
                        }
                        SettingsSubScreen.EQUALIZER -> {

                // Dedicated Equalizer section (moved out of dashboard cards into Settings)
                SettingsSection(title = stringResource(R.string.settings_card_equalizer_title)) {
                    val eq = uiState.equalizer
                    SettingsSwitchRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = stringResource(R.string.settings_eq_enabled_title),
                        subtitle = stringResource(R.string.settings_eq_enabled_desc),
                        checked = eq.isEnabled,
                        testTag = "settings_eq_enabled_switch",
                        onCheckedChange = { onToggleEqualizerEnabled() }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SimpleFlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 8.dp
                        ) {
                            EqualizerPreset.SELECTABLE_PRESETS.forEach { preset ->
                                val selected = eq.presetId == preset.id
                                val labelRes = when (preset) {
                                    EqualizerPreset.FLAT -> R.string.eq_preset_flat
                                    EqualizerPreset.BASS -> R.string.eq_preset_bass
                                    EqualizerPreset.VOCAL -> R.string.eq_preset_vocal
                                    EqualizerPreset.ROCK -> R.string.eq_preset_rock
                                    EqualizerPreset.POP -> R.string.eq_preset_pop
                                    EqualizerPreset.JAZZ -> R.string.eq_preset_jazz
                                    EqualizerPreset.ELECTRONIC -> R.string.eq_preset_electronic
                                    EqualizerPreset.CUSTOM -> R.string.eq_preset_custom
                                }
                                Surface(
                                    onClick = { onSelectEqualizerPreset(preset) },
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_eq_preset_${preset.id}")
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        var bassDraft by remember(eq.bassBoostPercent) {
                            mutableFloatStateOf(eq.bassBoostPercent.toFloat())
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.eq_bass_boost_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${bassDraft.roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = bassDraft,
                            onValueChange = {
                                bassDraft = it
                                onEqualizerBassBoostChange(it.roundToInt(), false)
                            },
                            onValueChangeFinished = {
                                onEqualizerBassBoostChange(bassDraft.roundToInt(), true)
                            },
                            enabled = eq.isEnabled,
                            valueRange = 0f..100f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_eq_bass_slider")
                        )

                        eq.bandCenterFreqsHz.forEachIndexed { index, hz ->
                            val currentMb = eq.bandLevelsMb.getOrElse(index) { 0 }
                            var bandDraft by remember(index, currentMb) {
                                mutableFloatStateOf(currentMb.toFloat())
                            }
                            val dbValue = bandDraft / 100f
                            val dbText = if (dbValue > 0f) {
                                String.format(Locale.getDefault(), "+%.1f dB", dbValue)
                            } else {
                                String.format(Locale.getDefault(), "%.1f dB", dbValue)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = CarEqualizerRepository.formatFrequencyLabel(hz),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(54.dp)
                                )
                                Slider(
                                    value = bandDraft,
                                    onValueChange = {
                                        bandDraft = it
                                        onEqualizerBandChange(index, it.roundToInt(), false)
                                    },
                                    onValueChangeFinished = {
                                        onEqualizerBandChange(index, bandDraft.roundToInt(), true)
                                    },
                                    enabled = eq.isEnabled,
                                    valueRange = eq.minLevelMb.toFloat()..eq.maxLevelMb.toFloat(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_eq_band_slider_$index")
                                )
                                Text(
                                    text = dbText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(58.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = onResetEqualizerFlat,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_eq_reset_flat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.settings_eq_reset_flat))
                            }
                        }
                    }
                }
                        }
                        SettingsSubScreen.NOTIFICATIONS -> {

                // Dedicated Notifications section (moved out of dashboard cards into Settings)
                SettingsSection(title = stringResource(R.string.notifications_card_title)) {
                    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.hasLocalNotificationAccess) {
                                        stringResource(R.string.notifications_count_format, uiState.chatNotifications.size)
                                    } else {
                                        stringResource(R.string.notifications_grant_title)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.notifications_grant_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        SimpleFlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 8.dp,
                            verticalSpacing = 8.dp
                        ) {
                            FilledTonalButton(
                                onClick = onOpenNotificationAccess,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_notif_access_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.hasLocalNotificationAccess) "Activo"
                                    else stringResource(R.string.notifications_grant_button)
                                )
                            }

                            OutlinedButton(
                                onClick = onRefreshNotifications,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_notif_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.settings_notif_refresh))
                            }

                            if (uiState.chatNotifications.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onClearChatNotifications,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_notif_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.chat_clear_all))
                                }
                            }
                        }

                        if (uiState.chatNotifications.isEmpty()) {
                            Text(
                                text = stringResource(R.string.notifications_empty_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.chatNotifications.take(8).forEach { item ->
                                    val badgeColor = chatAppBadgeColor(item.app)
                                    Surface(
                                        onClick = { onOpenChatApp(item.app) },
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("settings_notif_item_${item.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 5.dp)
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(badgeColor)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${item.app.displayName} · ${item.sender}",
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = timeFmt.format(Date(item.timestampMs)),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = item.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                        }
                        SettingsSubScreen.APPEARANCE -> {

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

                    // Dashboard Backgrounds (Wallpapers)
                    BackgroundSelectorSection(
                        selectedStyle = uiState.settings.backgroundStyle,
                        customWallpaperBitmap = uiState.customWallpaperBitmap,
                        onSelectStyle = { style ->
                            if (style == LauncherBackgroundStyle.CUSTOM_PHOTO && uiState.customWallpaperBitmap == null) {
                                wallpaperPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } else {
                                onSetBackgroundStyle(style)
                            }
                        },
                        onPickCustomPhoto = {
                            wallpaperPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearCustomPhoto = onClearCustomWallpaper
                    )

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
                                LauncherAccentStyle.NORMAL_EMERALD to stringResource(R.string.color_normal_emerald),
                                LauncherAccentStyle.NORMAL_CRIMSON to stringResource(R.string.color_normal_crimson),
                                LauncherAccentStyle.NORMAL_VIOLET to stringResource(R.string.color_normal_violet),
                                LauncherAccentStyle.NORMAL_GOLD to stringResource(R.string.color_normal_gold),
                                LauncherAccentStyle.NORMAL_ICE to stringResource(R.string.color_normal_ice),
                                LauncherAccentStyle.NORMAL_CORAL to stringResource(R.string.color_normal_coral),
                                LauncherAccentStyle.NORMAL_INDIGO to stringResource(R.string.color_normal_indigo),
                                LauncherAccentStyle.NORMAL_ROSE to stringResource(R.string.color_normal_rose),
                                LauncherAccentStyle.NORMAL_LIME to stringResource(R.string.color_normal_lime),
                                LauncherAccentStyle.NORMAL_COPPER to stringResource(R.string.color_normal_copper),
                                LauncherAccentStyle.NORMAL_SKY to stringResource(R.string.color_normal_sky),
                                LauncherAccentStyle.NORMAL_SLATE to stringResource(R.string.color_normal_slate),
                                LauncherAccentStyle.NORMAL_MINT to stringResource(R.string.color_normal_mint)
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
                                LauncherAccentStyle.NEON_ORANGE to stringResource(R.string.color_neon_orange),
                                LauncherAccentStyle.NEON_PURPLE to stringResource(R.string.color_neon_purple),
                                LauncherAccentStyle.NEON_RED to stringResource(R.string.color_neon_red),
                                LauncherAccentStyle.NEON_BLUE to stringResource(R.string.color_neon_blue),
                                LauncherAccentStyle.NEON_GOLD to stringResource(R.string.color_neon_gold),
                                LauncherAccentStyle.NEON_GREEN to stringResource(R.string.color_neon_green),
                                LauncherAccentStyle.NEON_PINK to stringResource(R.string.color_neon_pink),
                                LauncherAccentStyle.NEON_TEAL to stringResource(R.string.color_neon_teal),
                                LauncherAccentStyle.NEON_ICE to stringResource(R.string.color_neon_ice),
                                LauncherAccentStyle.NEON_VIOLET to stringResource(R.string.color_neon_violet),
                                LauncherAccentStyle.NEON_CORAL to stringResource(R.string.color_neon_coral),
                                LauncherAccentStyle.NEON_AMBER to stringResource(R.string.color_neon_amber),
                                LauncherAccentStyle.NEON_WHITE to stringResource(R.string.color_neon_white)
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
                        }
                        SettingsSubScreen.APPS_DIAGNOSTICS -> {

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
                        SettingsSubScreen.UPDATES -> {
                            UpdatesSubScreenContent(
                                context = context,
                                configuredRepoSlug = uiState.settings.updateRepoSlug,
                                appUpdateState = appUpdateState,
                                onCheckForUpdates = onCheckForUpdates,
                                onShowUpdateDialog = onShowUpdateDialog,
                                onOpenUpdateDownload = onOpenUpdateDownload,
                                onOpenReleasesPage = onOpenReleasesPage,
                                onSetUpdateRepoSlug = onSetUpdateRepoSlug
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundSelectorSection(
    selectedStyle: LauncherBackgroundStyle,
    customWallpaperBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    onSelectStyle: (LauncherBackgroundStyle) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onClearCustomPhoto: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val bgBase = MaterialTheme.colorScheme.background

    val items = listOf(
        LauncherBackgroundStyle.THEME_GLOW to stringResource(R.string.bg_theme_glow),
        LauncherBackgroundStyle.MIDNIGHT_CIRCUIT to stringResource(R.string.bg_midnight_circuit),
        LauncherBackgroundStyle.CARBON_AMBER to stringResource(R.string.bg_carbon_amber),
        LauncherBackgroundStyle.AURORA_DRIVE to stringResource(R.string.bg_aurora_drive),
        LauncherBackgroundStyle.MINIMAL_HORIZON to stringResource(R.string.bg_minimal_horizon),
        LauncherBackgroundStyle.CYBER_GRID to stringResource(R.string.bg_cyber_grid),
        LauncherBackgroundStyle.CARBON_MESH to stringResource(R.string.bg_carbon_mesh),
        LauncherBackgroundStyle.CUSTOM_PHOTO to stringResource(R.string.bg_custom_photo)
    )

    Column(modifier = Modifier.padding(20.dp)) {
        Text(
            text = stringResource(R.string.settings_backgrounds_title),
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = stringResource(R.string.settings_backgrounds_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cols = if (maxWidth >= 460.dp) 4 else 2
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (style, label) ->
                            val isSelected = selectedStyle == style
                            Surface(
                                onClick = { onSelectStyle(style) },
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("bg_chip_${style.storageKey}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bgBase),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (style) {
                                            LauncherBackgroundStyle.MIDNIGHT_CIRCUIT -> Image(
                                                painter = painterResource(R.drawable.img_bg_midnight_circuit_1797624956714),
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            LauncherBackgroundStyle.CARBON_AMBER -> Image(
                                                painter = painterResource(R.drawable.img_bg_carbon_amber_1797624956599),
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            LauncherBackgroundStyle.AURORA_DRIVE -> Image(
                                                painter = painterResource(R.drawable.img_bg_aurora_drive_1797624957049),
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            LauncherBackgroundStyle.MINIMAL_HORIZON -> Image(
                                                painter = painterResource(R.drawable.img_bg_minimal_horizon_1797624957407),
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            LauncherBackgroundStyle.THEME_GLOW -> Canvas(modifier = Modifier.fillMaxSize()) {
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(primaryColor.copy(alpha = 0.55f), Color.Transparent),
                                                        center = Offset(size.width * 0.25f, size.height * 0.3f),
                                                        radius = size.maxDimension * 0.8f
                                                    ),
                                                    radius = size.maxDimension * 0.8f,
                                                    center = Offset(size.width * 0.25f, size.height * 0.3f)
                                                )
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(secondaryColor.copy(alpha = 0.45f), Color.Transparent),
                                                        center = Offset(size.width * 0.8f, size.height * 0.75f),
                                                        radius = size.maxDimension * 0.75f
                                                    ),
                                                    radius = size.maxDimension * 0.75f,
                                                    center = Offset(size.width * 0.8f, size.height * 0.75f)
                                                )
                                            }
                                            LauncherBackgroundStyle.CYBER_GRID -> Canvas(modifier = Modifier.fillMaxSize()) {
                                                val hy = size.height * 0.38f
                                                drawLine(primaryColor, Offset(0f, hy), Offset(size.width, hy), 2f)
                                                for (i in 0..6) {
                                                    val bx = (i / 6f) * size.width
                                                    val tx = size.width * 0.5f + (bx - size.width * 0.5f) * 0.2f
                                                    drawLine(primaryColor.copy(alpha = 0.6f), Offset(tx, hy), Offset(bx, size.height), 1.5f)
                                                }
                                            }
                                            LauncherBackgroundStyle.CARBON_MESH -> Canvas(modifier = Modifier.fillMaxSize()) {
                                                val c = 8.dp.toPx()
                                                val colsC = (size.width / c).toInt() + 1
                                                val rowsC = (size.height / c).toInt() + 1
                                                for (r in 0..rowsC) {
                                                    for (col in 0..colsC) {
                                                        drawRect(
                                                            color = if ((r + col) % 2 == 0) Color(0xFF10151B) else Color(0xFF202934),
                                                            topLeft = Offset(col * c, r * c),
                                                            size = Size(c, c)
                                                        )
                                                    }
                                                }
                                            }
                                            LauncherBackgroundStyle.CUSTOM_PHOTO -> {
                                                if (customWallpaperBitmap != null) {
                                                    Image(
                                                        bitmap = customWallpaperBitmap,
                                                        contentDescription = label,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Wallpaper,
                                                        contentDescription = label,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onPickCustomPhoto,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("bg_pick_custom_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wallpaper,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.bg_pick_custom_photo))
            }

            if (customWallpaperBitmap != null) {
                OutlinedButton(
                    onClick = onClearCustomPhoto,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bg_clear_custom_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.bg_clear_custom_photo))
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
        val columns = if (maxWidth >= 460.dp) 4 else 2
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.chunked(columns).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (style, label) ->
                        AccentColorChip(
                            style = style,
                            label = label,
                            selected = selectedStyle == style,
                            onClick = { onSelect(style) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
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
            val previewShape = RoundedCornerShape(14.dp)
            Surface(
                color = Color.Transparent,
                shape = previewShape,
                border = veloGlassBorderStroke(cardOpacity = currentOpacity),
                modifier = Modifier
                    .fillMaxWidth()
                    .veloGlassBackdrop(
                        baseColor = MaterialTheme.colorScheme.surface,
                        cardOpacity = currentOpacity,
                        accentColor = MaterialTheme.colorScheme.primary,
                        shape = previewShape,
                        cornerRadiusDp = 14.dp
                    )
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

@Composable
internal fun SimpleFlowRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val hGap = horizontalSpacing.roundToPx()
        val vGap = verticalSpacing.roundToPx()
        val maxWidth = constraints.maxWidth
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        val rows = mutableListOf<List<Placeable>>()
        var currentRow = mutableListOf<Placeable>()
        var currentRowWidth = 0

        measurables.forEach { measurable ->
            val placeable = measurable.measure(childConstraints)
            val neededWidth = if (currentRow.isEmpty()) placeable.width else currentRowWidth + hGap + placeable.width
            if (currentRow.isNotEmpty() && maxWidth != Constraints.Infinity && neededWidth > maxWidth) {
                rows.add(currentRow)
                currentRow = mutableListOf(placeable)
                currentRowWidth = placeable.width
            } else {
                currentRow.add(placeable)
                currentRowWidth = neededWidth
            }
        }
        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
        }

        val totalHeight = rows.foldIndexed(0) { index, acc, row ->
            val rowHeight = row.maxOfOrNull { it.height } ?: 0
            acc + rowHeight + if (index < rows.lastIndex) vGap else 0
        }.coerceIn(constraints.minHeight, constraints.maxHeight)

        val layoutWidth = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            rows.maxOfOrNull { row ->
                row.sumOf { it.width } + ((row.size - 1).coerceAtLeast(0) * hGap)
            }?.coerceIn(constraints.minWidth, constraints.maxWidth) ?: constraints.minWidth
        }

        layout(layoutWidth, totalHeight) {
            var y = 0
            rows.forEach { row ->
                val rowHeight = row.maxOfOrNull { it.height } ?: 0
                var x = 0
                row.forEach { placeable ->
                    val yOffset = (rowHeight - placeable.height) / 2
                    placeable.placeRelative(x, y + yOffset)
                    x += placeable.width + hGap
                }
                y += rowHeight + vGap
            }
        }
    }
}

private fun openHotspotSettings(context: Context) {
    val candidates = listOf(
        Intent().setComponent(
            ComponentName("com.android.settings", "com.android.settings.TetherSettings")
        ),
        Intent("android.settings.TETHER_SETTINGS"),
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent(Settings.ACTION_WIFI_SETTINGS),
        Intent(Settings.ACTION_SETTINGS)
    )
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(intent)
        }.isSuccess
        if (launched) return
    }
}

private fun openWifiSettings(context: Context) {
    val candidates = listOf(
        Intent(Settings.ACTION_WIFI_SETTINGS),
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS)
    )
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(intent)
        }.isSuccess
        if (launched) return
    }
}
