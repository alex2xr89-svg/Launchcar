package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import com.example.launcher.AppEntry
import com.example.launcher.AppUpdateCheckState
import com.example.launcher.LauncherViewModel
import com.example.launcher.VoiceNavigationEvent
import com.example.launcher.configureAppCheck
import com.example.ui.AppActionSheet
import com.example.ui.AppDrawerScreen
import com.example.ui.AppUpdateDialog
import com.example.ui.BottomTaskbar
import com.example.ui.CarChatBannerCard
import com.example.ui.CarMessagesInboxOverlay
import com.example.ui.CardTransparencyQuickBar
import com.example.ui.HomeScreen
import com.example.ui.SettingsScreen
import com.example.ui.VoiceAssistantOverlay
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.VeloLauncherTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val homeTriggerFlow = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.settings.themeMode) {
                val isLight = uiState.settings.themeMode == LauncherThemeMode.LIGHT
                enableEdgeToEdge(
                    statusBarStyle = if (isLight) {
                        SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    },
                    navigationBarStyle = if (isLight) {
                        SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    }
                )
                hideSystemStatusBar()
            }

            val baseDensity = LocalDensity.current
            val uiScale = uiState.settings.uiScale.coerceIn(0.55f, 1.25f)
            val scaledDensity = remember(baseDensity, uiScale) {
                Density(
                    density = baseDensity.density * uiScale,
                    fontScale = baseDensity.fontScale
                )
            }

            VeloLauncherTheme(
                themeMode = uiState.settings.themeMode,
                accentStyle = uiState.settings.accentStyle
            ) {
                CompositionLocalProvider(LocalDensity provides scaledDensity) {
                    VeloLauncherRoot(
                        viewModel = viewModel,
                        homeTrigger = homeTriggerFlow.intValue
                    )
                }
            }
        }
        hideSystemStatusBar()
    }

    private fun hideSystemStatusBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemStatusBar()
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemStatusBar()
        viewModel.refreshDefaultHomeStatus()
        viewModel.refreshCompanionBridge()
        viewModel.startGpsSpeedTracking()
        viewModel.onVoiceForegroundChanged(true)
    }

    override fun onPause() {
        super.onPause()
        viewModel.stopGpsSpeedTracking()
        viewModel.onVoiceForegroundChanged(false)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        viewModel.onTrimMemory(level)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeTriggerFlow.intValue += 1
        }
    }
}

@Composable
private fun VeloLauncherRoot(
    viewModel: LauncherViewModel,
    homeTrigger: Int
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val cloudLinkState by viewModel.cloudLinkState.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val driverProfilesState by viewModel.driverProfilesState.collectAsStateWithLifecycle()
    val savedHotspotPassphrase by viewModel.savedHotspotPassphrase.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSettings by remember { mutableStateOf(false) }
    var showMessagesOverlay by remember { mutableStateOf(false) }
    var showTransparencyBar by remember { mutableStateOf(false) }
    var selectedAppForSheet by remember { mutableStateOf<AppEntry?>(null) }
    var focusSearchTrigger by remember { mutableIntStateOf(0) }
    var isCardGesturing by remember { mutableStateOf(false) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultHomeStatus()
    }

    val micPermissionDeniedMsg = stringResource(R.string.voice_ai_permission_denied)
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateVoiceMicPermission(granted)
        if (granted) {
            viewModel.startVoiceListening()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(micPermissionDeniedMsg)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.voiceNavEvents.collect { event ->
            when (event) {
                VoiceNavigationEvent.OpenSettings -> {
                    showMessagesOverlay = false
                    showTransparencyBar = false
                    showSettings = true
                }
                VoiceNavigationEvent.CloseSettings -> showSettings = false
                VoiceNavigationEvent.OpenDrawer -> {
                    showSettings = false
                    showMessagesOverlay = false
                    showTransparencyBar = false
                    if (pagerState.currentPage != 1) {
                        pagerState.animateScrollToPage(1)
                    }
                }
                VoiceNavigationEvent.GoHome -> {
                    showSettings = false
                    showMessagesOverlay = false
                    showTransparencyBar = false
                    if (pagerState.currentPage != 0) {
                        pagerState.animateScrollToPage(0)
                    }
                }
                VoiceNavigationEvent.OpenMessages -> {
                    showSettings = false
                    showTransparencyBar = false
                    if (pagerState.currentPage != 0) {
                        pagerState.animateScrollToPage(0)
                    }
                    showMessagesOverlay = true
                }
            }
        }
    }

    LaunchedEffect(homeTrigger) {
        if (homeTrigger > 0) {
            showSettings = false
            selectedAppForSheet = null
            viewModel.closeVoiceAssistant()
            viewModel.clearSearch()
            if (pagerState.currentPage != 0) {
                pagerState.animateScrollToPage(0)
            }
        }
    }

    val errorTemplate = stringResource(R.string.error_launch_app)
    LaunchedEffect(uiState.statusMessage) {
        val failedAppLabel = uiState.statusMessage
        if (failedAppLabel != null) {
            snackbarHostState.showSnackbar(String.format(errorTemplate, failedAppLabel))
            viewModel.consumeStatusMessage()
        }
    }

    LaunchedEffect(uiState.activeChatBanner?.id) {
        if (uiState.activeChatBanner != null) {
            delay(7000L)
            viewModel.dismissChatBanner()
        }
    }

    // Pressing Back on the Voice Assistant, Messages Overlay, Transparency Bar, or App Drawer returns smoothly
    BackHandler(enabled = voiceState.isOpen) {
        viewModel.closeVoiceAssistant()
    }

    BackHandler(enabled = showMessagesOverlay && !voiceState.isOpen) {
        showMessagesOverlay = false
    }

    BackHandler(enabled = showTransparencyBar && !showMessagesOverlay && !showSettings && !voiceState.isOpen) {
        showTransparencyBar = false
    }

    BackHandler(enabled = !showSettings && !showMessagesOverlay && !showTransparencyBar && !voiceState.isOpen && pagerState.currentPage != 0) {
        viewModel.clearSearch()
        coroutineScope.launch {
            pagerState.animateScrollToPage(0)
        }
    }

    Scaffold(
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isCardGesturing,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) { page ->
                    if (page == 0) {
                        HomeScreen(
                            uiState = uiState,
                            onMediaPrevious = { viewModel.dispatchMediaPrevious() },
                            onMediaPlayPause = { viewModel.dispatchMediaPlayPause() },
                            onMediaNext = { viewModel.dispatchMediaNext() },
                            onVolumeDown = { viewModel.volumeDown() },
                            onVolumeUp = { viewModel.volumeUp() },
                            onToggleMute = { viewModel.toggleMute() },
                            onOpenBluetoothSettings = { viewModel.openBluetoothSettings() },
                            onOpenBluetoothMusicApp = { viewModel.openBluetoothMusicApp() },
                            onGrantNotificationAccess = { viewModel.openNotificationAccessSettings() },
                            onLoadLyrics = { force -> viewModel.loadLyricsForCurrentTrack(force) },
                            onClearLyrics = { viewModel.clearLyrics() },
                            onSavePlayerLayout = viewModel::savePlayerCardLayout,
                            onResetPlayerLayout = viewModel::resetPlayerCardLayout,
                            onSearchOnMaps = viewModel::searchOnMaps,
                            onClearMapRoute = { viewModel.clearMapRoute() },
                            onToggleMapsLayer = viewModel::toggleMapsLayer,
                            onRefreshMapsLocation = {
                                viewModel.refreshMapsLocation()
                                viewModel.startGpsSpeedTracking()
                            },
                            onFollowGpsToggle = viewModel::setMapsFollowGps,
                            onSelectMapRouteOption = viewModel::selectRouteOption,
                            onSelectMapSearchSuggestion = viewModel::selectMapSearchSuggestion,
                            onSetMapTripOrigin = viewModel::setTripOriginFromQuery,
                            onClearMapTripOrigin = viewModel::clearTripOrigin,
                            onSendMapRouteToCar = { viewModel.sendCurrentRouteToCar() },
                            onOpenExternalNavigation = viewModel::openExternalNavigation,
                            onSaveMapsLayout = viewModel::saveMapsCardLayout,
                            onResetMapsLayout = viewModel::resetMapsCardLayout,
                            onResetTripOdometer = viewModel::resetTripOdometer,
                            onSaveOdometerLayout = viewModel::saveOdometerCardLayout,
                            onResetOdometerLayout = viewModel::resetOdometerCardLayout,
                            onChangeOdometerDisplayMode = viewModel::setOdometerDisplayMode,
                            onChangeOdometerBackgroundStyle = viewModel::setOdometerBackgroundStyle,
                            onToggleEqualizerEnabled = viewModel::toggleEqualizerEnabled,
                            onSelectEqualizerPreset = viewModel::selectEqualizerPreset,
                            onCycleEqualizerPreset = viewModel::cycleEqualizerPreset,
                            onEqualizerBandChange = viewModel::setEqualizerBandLevel,
                            onEqualizerBassBoostChange = viewModel::setEqualizerBassBoost,
                            onResetEqualizerFlat = viewModel::resetEqualizerFlat,
                            onSaveClockLayout = viewModel::saveClockCardLayout,
                            onResetClockLayout = viewModel::resetClockCardLayout,
                            onAddPhotos = viewModel::addPhotosFromPicker,
                            onNextPhoto = viewModel::advancePhoto,
                            onTogglePhotosPaused = viewModel::togglePhotosPaused,
                            onSetPhotoIntervalSeconds = viewModel::setPhotoIntervalSeconds,
                            onRemoveCurrentPhoto = viewModel::removeCurrentPhoto,
                            onClearAllPhotos = { viewModel.clearAllPhotos() },
                            onSavePhotosLayout = viewModel::savePhotosCardLayout,
                            onResetPhotosLayout = viewModel::resetPhotosCardLayout,
                            onSaveNotificationsLayout = viewModel::saveNotificationsCardLayout,
                            onResetNotificationsLayout = viewModel::resetNotificationsCardLayout,
                            onOpenChatApp = viewModel::openChatApp,
                            onRefreshNotifications = viewModel::refreshNotificationsNow,
                            onClearChatNotifications = viewModel::clearChatNotifications,
                            onLaunchAndroidAuto = { pkg -> viewModel.launchAndroidAuto(pkg) },
                            onSelectAndroidAutoPackage = viewModel::setAndroidAutoPackage,
                            onSelectAndroidAutoLaunchMode = viewModel::setAndroidAutoLaunchMode,
                            onSaveAndroidAutoLayout = viewModel::saveAndroidAutoCardLayout,
                            onResetAndroidAutoLayout = viewModel::resetAndroidAutoCardLayout,
                            onSaveEqualizerLayout = viewModel::saveEqualizerCardLayout,
                            onResetEqualizerLayout = viewModel::resetEqualizerCardLayout,
                            onRemoveCard = { card -> viewModel.setCardVisible(card, false) },
                            showMessagesOverlay = showMessagesOverlay,
                            onToggleMessagesOverlay = { showMessagesOverlay = it },
                            onOpenSettings = { showSettings = true },
                            onGestureLockChanged = { isCardGesturing = it }
                        )
                    } else {
                        AppDrawerScreen(
                            uiState = uiState,
                            focusSearchTrigger = focusSearchTrigger,
                            loadIcon = viewModel::getAppIcon,
                            onSearchChange = { query ->
                                viewModel.updateSearchQuery(query) {
                                    coroutineScope.launch { pagerState.scrollToPage(0) }
                                }
                            },
                            onClearSearch = { viewModel.clearSearch() },
                            onNavigateBackHome = {
                                viewModel.clearSearch()
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(0)
                                }
                            },
                            onLaunchApp = { app -> viewModel.launchApp(app) },
                            onAppLongClick = { app -> selectedAppForSheet = app }
                        )
                    }
                }

                BottomTaskbar(
                    taskbarApps = uiState.taskbarApps,
                    recentPackages = uiState.recentPackageSet,
                    showIcons = uiState.settings.showIcons,
                    currentPage = pagerState.currentPage,
                    clockText = uiState.clockText,
                    unreadMessageCount = uiState.chatNotifications.size,
                    phoneBattery = uiState.phoneBattery,
                    localBatteryPercent = uiState.batteryPercent,
                    localIsCharging = uiState.isCharging,
                    companionRole = uiState.settings.companionRole,
                    weather = uiState.weather,
                    isTransparencyBarOpen = showTransparencyBar,
                    isTranslucentCardsActive = uiState.settings.cardOpacity < 0.99f,
                    isVoiceAssistantActive = voiceState.isOpen || voiceState.isListening || voiceState.isThinking,
                    isVoiceWakeWordActive = voiceState.isWakeWordActive,
                    loadIcon = viewModel::getAppIcon,
                    onSelectHome = {
                        viewModel.clearSearch()
                        coroutineScope.launch { pagerState.animateScrollToPage(0) }
                    },
                    onSelectDrawer = {
                        showTransparencyBar = false
                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                    },
                    onOpenSearch = {
                        showTransparencyBar = false
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(1)
                            focusSearchTrigger += 1
                        }
                    },
                    onOpenMessages = {
                        showTransparencyBar = false
                        coroutineScope.launch {
                            if (pagerState.currentPage != 0) {
                                pagerState.animateScrollToPage(0)
                            }
                            showMessagesOverlay = !showMessagesOverlay
                        }
                    },
                    onOpenVoiceAssistant = {
                        showTransparencyBar = false
                        if (voiceState.isOpen) {
                            viewModel.closeVoiceAssistant()
                        } else {
                            viewModel.openVoiceAssistant(autoStartListening = voiceState.hasMicPermission)
                            if (!voiceState.hasMicPermission) {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    onRefreshWeather = viewModel::refreshWeather,
                    onOpenTransparency = {
                        showMessagesOverlay = false
                        coroutineScope.launch {
                            if (pagerState.currentPage != 0) {
                                pagerState.animateScrollToPage(0)
                            }
                            showTransparencyBar = !showTransparencyBar
                        }
                    },
                    onOpenSettings = {
                        showTransparencyBar = false
                        showSettings = true
                    },
                    onLaunchApp = { app -> viewModel.launchApp(app) },
                    onAppLongClick = { app -> selectedAppForSheet = app }
                )
            }

            val banner = uiState.activeChatBanner
            AnimatedVisibility(
                visible = banner != null && !showMessagesOverlay && !showSettings,
                enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(20f)
            ) {
                if (banner != null) {
                    CarChatBannerCard(
                        notification = banner,
                        onClick = {
                            viewModel.dismissChatBanner()
                            showMessagesOverlay = true
                        },
                        onDismiss = viewModel::dismissChatBanner
                    )
                }
            }

            AnimatedVisibility(
                visible = showMessagesOverlay && !showSettings,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(25f)
            ) {
                CarMessagesInboxOverlay(
                    notifications = uiState.chatNotifications,
                    hasNotificationAccess = uiState.hasLocalNotificationAccess,
                    onClose = { showMessagesOverlay = false },
                    onClearAll = viewModel::clearChatNotifications,
                    onGrantAccess = { viewModel.openNotificationAccessSettings() },
                    onOpenChatApp = viewModel::openChatApp
                )
            }

            AnimatedVisibility(
                visible = showSettings,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 8 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 8 }),
                modifier = Modifier.zIndex(30f)
            ) {
                SettingsScreen(
                    uiState = uiState,
                    onBack = { showSettings = false },
                    onRequestDefaultLauncher = {
                        runCatching {
                            roleLauncher.launch(viewModel.createDefaultLauncherIntent())
                        }
                    },
                    onSetStartOnBoot = viewModel::setStartOnBoot,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetAccentStyle = viewModel::setAccentStyle,
                    onSetBackgroundStyle = viewModel::setBackgroundStyle,
                    onPickCustomWallpaper = viewModel::setCustomWallpaperFromUri,
                    onClearCustomWallpaper = viewModel::clearCustomWallpaper,
                    onSetMusicVisualizerStyle = viewModel::setMusicVisualizerStyle,
                    onSetUiScale = viewModel::setUiScale,
                    onSetShowIcons = viewModel::setShowIcons,
                    onSetAutoLaunchSingleMatch = viewModel::setAutoLaunchSingleMatch,
                    onSetUse24HourClock = viewModel::setUse24HourClock,
                    onSetCardVisible = viewModel::setCardVisible,
                    onSetOdometerDisplayMode = viewModel::setOdometerDisplayMode,
                    onSetOdometerBackgroundStyle = viewModel::setOdometerBackgroundStyle,
                    onSetCardOpacity = viewModel::setCardOpacity,
                    onResetAllCardsAndLayouts = viewModel::resetAllCardsAndLayouts,
                    onSetCompanionRole = viewModel::setCompanionRole,
                    onSetCompanionWifiHost = viewModel::setCompanionWifiHost,
                    onSetCompanionBtAddress = viewModel::setCompanionBtAddress,
                    onSetGpsSourceMode = viewModel::setGpsSourceMode,
                    onRefreshCompanionBridge = viewModel::refreshCompanionBridge,
                    onRetryCompanionBridge = viewModel::retryCompanionBridge,
                    savedHotspotPassphrase = savedHotspotPassphrase,
                    onConnectPeerHotspot = viewModel::connectToPeerHotspot,
                    onDisconnectPeerHotspot = viewModel::disconnectPeerHotspot,
                    cloudLink = cloudLinkState,
                    onGoogleAuthSuccess = viewModel::onGoogleAuthSuccess,
                    onBeforeGoogleSignOut = viewModel::prepareCloudSignOut,
                    onGoogleSignOutComplete = viewModel::onGoogleSignOutComplete,
                    onRegenerateCloudPin = viewModel::regenerateCloudPin,
                    onJoinCloudPin = viewModel::joinCloudPin,
                    onRetryCloudSession = viewModel::refreshCompanionBridge,
                    onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                    onUnhideApp = viewModel::unhideApp,
                    onSetAssistantName = viewModel::setAssistantName,
                    onSetAssistantWakeWordEnabled = { enabled ->
                        viewModel.setAssistantWakeWordEnabled(enabled)
                        if (enabled && !voiceState.hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSetAssistantOfflineOnly = viewModel::setAssistantOfflineOnly,
                    voicePacks = voiceState.spanishPacks,
                    onCheckSpanishPacks = viewModel::checkSpanishVoicePacks,
                    onDownloadSpanishStt = viewModel::downloadSpanishSttPack,
                    onInstallSpanishTts = viewModel::installSpanishTtsPack,
                    onOpenVoiceSettings = viewModel::openVoiceInputSettings,
                    onToggleEqualizerEnabled = viewModel::toggleEqualizerEnabled,
                    onSelectEqualizerPreset = viewModel::selectEqualizerPreset,
                    onEqualizerBandChange = viewModel::setEqualizerBandLevel,
                    onEqualizerBassBoostChange = viewModel::setEqualizerBassBoost,
                    onResetEqualizerFlat = viewModel::resetEqualizerFlat,
                    onRefreshNotifications = viewModel::refreshNotificationsNow,
                    onClearChatNotifications = viewModel::clearChatNotifications,
                    onOpenChatApp = viewModel::openChatApp,
                    onAddPhotos = viewModel::addPhotosFromPicker,
                    onSendPhotosToCar = viewModel::sendAllPhotosToCar,
                    onClearAllPhotos = { viewModel.clearAllPhotos() },
                    appUpdateState = appUpdateState,
                    onCheckForUpdates = { repo -> viewModel.checkForAppUpdates(silent = false, repoSlugOverride = repo) },
                    onShowUpdateDialog = viewModel::showAvailableUpdateDialog,
                    onOpenUpdateDownload = { ctx, repo -> viewModel.openUpdateDownload(ctx, repoSlugOverride = repo) },
                    onOpenReleasesPage = { ctx, repo -> viewModel.openReleasesPage(ctx, repoSlugOverride = repo) },
                    onSetUpdateRepoSlug = viewModel::setUpdateRepoSlug,
                    driverProfilesState = driverProfilesState,
                    onSwitchDriverProfile = viewModel::switchDriverProfile,
                    onCreateDriverProfile = viewModel::createDriverProfile,
                    onUpdateDriverProfile = viewModel::updateDriverProfile,
                    onDeleteDriverProfile = viewModel::deleteDriverProfile
                )
            }

            AnimatedVisibility(
                visible = showTransparencyBar && !showMessagesOverlay && !showSettings && !voiceState.isOpen,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(bottom = 52.dp)
                    .zIndex(22f)
            ) {
                CardTransparencyQuickBar(
                    cardOpacity = uiState.settings.cardOpacity,
                    onOpacityChanged = viewModel::setCardOpacity,
                    onClose = { showTransparencyBar = false }
                )
            }

            AnimatedVisibility(
                visible = voiceState.isOpen,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 3 }),
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(40f)
            ) {
                VoiceAssistantOverlay(
                    state = voiceState,
                    onDismiss = viewModel::closeVoiceAssistant,
                    onToggleMic = {
                        if (voiceState.isListening) {
                            viewModel.stopVoiceListening()
                        } else if (voiceState.hasMicPermission) {
                            viewModel.startVoiceListening()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSubmitText = viewModel::submitVoiceCommand,
                    onToggleTts = viewModel::toggleVoiceTts,
                    onSetAssistantName = viewModel::setAssistantName,
                    onSetWakeWordEnabled = { enabled ->
                        viewModel.setAssistantWakeWordEnabled(enabled)
                        if (enabled && !voiceState.hasMicPermission) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSetOfflineOnly = viewModel::setAssistantOfflineOnly,
                    onDownloadSpanishPack = viewModel::downloadSpanishSttPack,
                    onInstallSpanishTts = viewModel::installSpanishTtsPack,
                    onClearHistory = viewModel::clearVoiceConversation,
                    onClearError = viewModel::clearVoiceError
                )
            }
        }
    }

    val sheetApp = selectedAppForSheet
    if (sheetApp != null) {
        val isPinned = sheetApp.packageName in uiState.settings.pinnedPackages
        AppActionSheet(
            app = sheetApp,
            isPinned = isPinned,
            showIcons = uiState.settings.showIcons,
            loadIcon = viewModel::getAppIcon,
            onDismiss = { selectedAppForSheet = null },
            onTogglePin = { viewModel.togglePin(sheetApp) },
            onHide = { viewModel.hideApp(sheetApp) },
            onAppInfo = { viewModel.openAppInfo(sheetApp) },
            onUninstall = { viewModel.uninstallApp(sheetApp) }
        )
    }

    val currentUpdateState = appUpdateState
    if (showUpdateDialog && currentUpdateState is AppUpdateCheckState.UpdateAvailable) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        AppUpdateDialog(
            updateInfo = currentUpdateState.info,
            currentVersionName = currentUpdateState.currentVersionName,
            currentVersionCode = currentUpdateState.currentVersionCode,
            onDismiss = viewModel::dismissUpdateDialog,
            onDownload = { viewModel.openUpdateDownload(ctx) }
        )
    }
}
