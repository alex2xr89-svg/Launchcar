package com.example.launcher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ui.theme.LauncherAccentStyle
import com.example.ui.theme.LauncherBackgroundStyle
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.MusicVisualizerStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LauncherUiState(
    val isLoading: Boolean = true,
    val hasLoadedSettings: Boolean = false,
    val allVisibleApps: List<AppEntry> = emptyList(),
    val pinnedApps: List<AppEntry> = emptyList(),
    val taskbarApps: List<AppEntry> = emptyList(),
    val recentPackageSet: Set<String> = emptySet(),
    val hiddenApps: List<AppEntry> = emptyList(),
    val filteredApps: List<AppEntry> = emptyList(),
    val availableSections: List<Char> = emptyList(),
    val searchQuery: String = "",
    val isDefaultHome: Boolean = false,
    val settings: LauncherSettingsState = LauncherSettingsState(),
    val clockText: String = "",
    val dateText: String = "",
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val memoryUsageMb: Long = 0L,
    val cachedIconCount: Int = 0,
    val audio: CarAudioSnapshot = CarAudioSnapshot(),
    val media: MediaPlayerUiState = MediaPlayerUiState(),
    val lyrics: LyricsUiState = LyricsUiState.Idle,
    val maps: CarMapsUiState = CarMapsUiState(),
    val odometer: OdometerUiState = OdometerUiState(),
    val equalizer: CarEqualizerUiState = CarEqualizerUiState(),
    val weather: WeatherData = WeatherData(),
    val photos: PhotoGalleryUiState = PhotoGalleryUiState(),
    val phoneBattery: RemoteBatterySnapshot? = null,
    val androidAuto: AndroidAutoUiState = AndroidAutoUiState(),
    val chatNotifications: List<CarChatNotification> = emptyList(),
    val activeChatBanner: CarChatNotification? = null,
    val hasLocalNotificationAccess: Boolean = false,
    val companionBridge: CompanionBridgeUiState = CompanionBridgeUiState(),
    val customWallpaperBitmap: ImageBitmap? = null,
    val statusMessage: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = AppRepository(appContext)
    private val mediaRepository = CarMediaRepository(appContext)
    private val lyricsRepository = LyricsRepository()
    private val lyricsTranslationRepository = LyricsTranslationRepository()
    private val locationRepository = LocationRepository(appContext)
    private val mapTileRepository = MapTileRepository()
    private val equalizerRepository = CarEqualizerRepository()
    private val photoRepository = PhotoRepository(appContext)
    private val driverProfileRepository = DriverProfileRepository(appContext)
    private val companionBridgeRepository = CompanionBridgeRepository(appContext)
    private val localCredentialVault = LocalCredentialVault(appContext)
    private val _savedHotspotPassphrase = MutableStateFlow("")
    val savedHotspotPassphrase: StateFlow<String> = _savedHotspotPassphrase.asStateFlow()
    private val preferences = LauncherPreferences(appContext)
    private val _driverProfilesState = MutableStateFlow(DriverProfilesState())
    val driverProfilesState: StateFlow<DriverProfilesState> = _driverProfilesState.asStateFlow()
    @Volatile
    private var profilesInitialized = false
    @Volatile
    private var isSwitchingProfile = false
    private var profileSaveJob: Job? = null
    private val cloudLinkController = CloudLinkController(
        context = appContext,
        scope = viewModelScope,
        preferences = preferences,
        bridgeRepository = companionBridgeRepository
    )
    val cloudLinkState: StateFlow<CloudLinkUiState> = cloudLinkController.state
    private val _appUpdateState = MutableStateFlow<AppUpdateCheckState>(AppUpdateCheckState.Idle)
    val appUpdateState: StateFlow<AppUpdateCheckState> = _appUpdateState.asStateFlow()
    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()
    private var appUpdateJob: Job? = null
    private val voiceAssistantRepository = VeloVoiceAssistantRepository()
    private val offlineSpanishPackManager = OfflineSpanishPackManager(appContext)
    private val voiceSpeechManager = VoiceSpeechManager(
        context = appContext,
        onFinalTranscript = { spokenText ->
            submitVoiceCommand(spokenText)
        },
        onWakeWordDetected = { command ->
            handleWakeWordTriggered(command)
        },
        onTtsReady = { ttsEngine ->
            offlineSpanishPackManager.checkSpanishPacks(ttsEngine)
        }
    )
    private val _voiceState = MutableStateFlow(
        VoiceAssistantUiState(
            hasMicPermission = VoicePermissionHelper.hasMicPermission(appContext),
            isSpeechAvailable = voiceSpeechManager.state.value.isAvailable
        )
    )
    val voiceState: StateFlow<VoiceAssistantUiState> = _voiceState.asStateFlow()
    private val _voiceNavEvents = MutableSharedFlow<VoiceNavigationEvent>(extraBufferCapacity = 4)
    val voiceNavEvents: SharedFlow<VoiceNavigationEvent> = _voiceNavEvents.asSharedFlow()
    private var voiceJob: Job? = null
    private var voiceEntrySeq = 0L

    private val installedAppsFlow = MutableStateFlow<List<AppEntry>>(emptyList())
    private val recentPackagesFlow = MutableStateFlow<List<String>>(emptyList())
    private val searchQueryFlow = MutableStateFlow("")
    private val isLoadingFlow = MutableStateFlow(true)
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val systemTelemetryFlow = MutableStateFlow(readInitialTelemetry())
    private val lyricsStateFlow = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
    private val mapsStateFlow = MutableStateFlow(readInitialMapsState())
    private val odometerStateFlow = MutableStateFlow(
        OdometerUiState(hasLocationPermission = locationRepository.hasLocationPermission())
    )
    private val weatherStateFlow = MutableStateFlow(WeatherData())
    private val photoActiveIndexFlow = MutableStateFlow(0)
    private val photosStateFlow = MutableStateFlow(PhotoGalleryUiState())
    private val customWallpaperBitmapFlow = MutableStateFlow<ImageBitmap?>(null)
    private val liveCardOpacityOverrideFlow = MutableStateFlow<Float?>(null)
    private var pendingOdometerMeters = 0.0
    private var lyricsFetchJob: Job? = null
    private var lyricsTranslationJob: Job? = null
    private var mapSearchJob: Job? = null
    private var routeFetchJob: Job? = null
    private var lastRouteOriginLat: Double? = null
    private var lastRouteOriginLon: Double? = null
    private var lastRemoteGpsLat: Double? = null
    private var lastRemoteGpsLon: Double? = null
    private var lastRemoteGpsElapsedMs: Long = 0L

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> {
                    refreshClockAndMemory()
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    updateBatteryFromIntent(intent)
                }
                Intent.ACTION_SCREEN_ON,
                "android.media.VOLUME_CHANGED_ACTION" -> {
                    refreshSystemTelemetry()
                }
            }
        }
    }

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    init {
        registerReceivers()
        cloudLinkController.start()
        systemTelemetryFlow.value.let { snap ->
            companionBridgeRepository.updateLocalBatteryStatus(
                percent = snap.batteryPercent,
                isCharging = snap.isCharging,
                pluggedSource = snap.batteryPluggedSource,
                temperatureC = snap.batteryTempC
            )
        }
        refreshApps()
        refreshWeather()
        viewModelScope.launch {
            voiceSpeechManager.state.collect { speech ->
                _voiceState.update { current ->
                    current.copy(
                        isListening = speech.isListening,
                        isWakeWordActive = speech.isWakeWordActive,
                        isSpeaking = speech.isSpeaking,
                        isSpeechAvailable = speech.isAvailable,
                        partialTranscript = speech.partialTranscript,
                        rmsDb = speech.rmsDb,
                        errorMessage = speech.lastError ?: current.errorMessage
                    )
                }
            }
        }
        viewModelScope.launch {
            offlineSpanishPackManager.state.collect { packs ->
                _voiceState.update { current ->
                    current.copy(spanishPacks = packs)
                }
            }
        }
        viewModelScope.launch {
            preferences.settingsFlow
                .map { Triple(it.assistantName, it.assistantWakeWordEnabled, it.assistantOfflineOnly) }
                .distinctUntilChanged()
                .collect { (name, wakeEnabled, offlineOnly) ->
                    val hasMic = VoicePermissionHelper.hasMicPermission(appContext)
                    _voiceState.update {
                        it.copy(
                            assistantName = name,
                            wakeWordEnabled = wakeEnabled,
                            offlineOnly = offlineOnly,
                            hasMicPermission = hasMic
                        )
                    }
                    voiceSpeechManager.setPreferOffline(offlineOnly)
                    voiceSpeechManager.configureWakeWord(
                        name = name,
                        enabled = wakeEnabled,
                        hasMicPermission = hasMic
                    )
                }
        }
        viewModelScope.launch {
            val snapshot = preferences.getSnapshot()
            val currentEq = equalizerRepository.eqState.value
            val restoredBands = if (snapshot.eqBandLevelsRaw.isNotBlank()) {
                CarEqualizerRepository.deserializeBandLevels(
                    raw = snapshot.eqBandLevelsRaw,
                    expectedCount = currentEq.bandCenterFreqsHz.size,
                    minMb = currentEq.minLevelMb,
                    maxMb = currentEq.maxLevelMb
                )
            } else {
                CarEqualizerRepository.computePresetBands(
                    preset = EqualizerPreset.fromId(snapshot.eqPresetId),
                    bandFreqsHz = currentEq.bandCenterFreqsHz,
                    minMb = currentEq.minLevelMb,
                    maxMb = currentEq.maxLevelMb
                )
            }
            equalizerRepository.applyConfig(
                enabled = snapshot.eqEnabled,
                presetId = snapshot.eqPresetId,
                bandLevelsMb = restoredBands,
                bassBoostPercent = snapshot.eqBassBoostPercent
            )
            val loadedProfiles = driverProfileRepository.loadOrCreate(snapshot)
            _driverProfilesState.value = loadedProfiles
            profilesInitialized = true
        }

        // Auto-save every live change on the stereo or pushed from Velo Link into the active user profile
        viewModelScope.launch {
            preferences.settingsFlow.collect { settings ->
                if (!profilesInitialized || isSwitchingProfile) return@collect
                scheduleSaveActiveProfile(settings)
            }
        }

        // Load encrypted peer hotspot passphrase once off the main thread
        viewModelScope.launch(Dispatchers.IO) {
            _savedHotspotPassphrase.value = localCredentialVault.loadHotspotPassphrase()
        }

        // Configure & react to companion bridge settings (Car Receiver vs Phone Transmitter)
        viewModelScope.launch {
            preferences.settingsFlow.collect { settings ->
                companionBridgeRepository.configure(
                    role = settings.companionRole,
                    wifiHost = settings.companionWifiHost,
                    bluetoothAddress = settings.companionBtAddress
                )
                cloudLinkController.onRoleAndPinChanged(
                    role = settings.companionRole,
                    storedPin = settings.companionCloudPin
                )
                if (settings.companionRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                    val snap = systemTelemetryFlow.value
                    companionBridgeRepository.updateLocalBatteryStatus(
                        percent = snap.batteryPercent,
                        isCharging = snap.isCharging,
                        pluggedSource = snap.batteryPluggedSource,
                        temperatureC = snap.batteryTempC
                    )
                }
            }
        }

        // Keep custom wallpaper decoded in low-RAM RGB_565 only when selected
        viewModelScope.launch {
            preferences.settingsFlow
                .map { it.backgroundStyle to it.customWallpaperPath }
                .distinctUntilChanged()
                .collect { (bgStyle, path) ->
                    if (bgStyle == LauncherBackgroundStyle.CUSTOM_PHOTO && path.isNotBlank()) {
                        customWallpaperBitmapFlow.value = photoRepository.loadWallpaperBitmap(path)
                    } else {
                        customWallpaperBitmapFlow.value = null
                    }
                }
        }

        // Keep only the currently visible photo decoded in low-RAM RGB_565
        viewModelScope.launch {
            combine(
                preferences.settingsFlow
                    .map {
                        Triple(it.photoPathsRaw, it.photoIntervalSeconds, it.photosPaused)
                    }
                    .distinctUntilChanged(),
                photoActiveIndexFlow
            ) { prefSlice, idx ->
                prefSlice to idx
            }.collect { (prefSlice, idx) ->
                val rawPaths = PhotoRepository.parseStoredPhotoList(prefSlice.first)
                val validPaths = photoRepository.pruneMissingFiles(rawPaths)
                if (validPaths != rawPaths) {
                    preferences.setPhotoPaths(validPaths)
                }
                val safeIdx = if (validPaths.isEmpty()) 0 else idx.coerceIn(0, validPaths.size - 1)
                if (safeIdx != idx) {
                    photoActiveIndexFlow.value = safeIdx
                }
                val activeBmp = if (validPaths.isNotEmpty()) {
                    photoRepository.loadActivePhotoBitmap(validPaths[safeIdx])
                } else {
                    null
                }
                photosStateFlow.update { current ->
                    current.copy(
                        photoPaths = validPaths,
                        activeIndex = safeIdx,
                        intervalSeconds = prefSlice.second,
                        isPaused = prefSlice.third,
                        activeBitmap = activeBmp
                    )
                }
            }
        }

        // Stream media metadata/time/art from Phone -> Car when in Phone Transmitter mode
        viewModelScope.launch {
            mediaRepository.mediaState.collect { localMedia ->
                companionBridgeRepository.sendMediaSnapshot(localMedia) {
                    mediaRepository.extractCompactArtJpegBytes()
                }
                cloudLinkController.publishMediaIfNeeded(localMedia)
            }
        }

        // Periodic lightweight track position + phone battery sync while Phone Transmitter is connected
        viewModelScope.launch {
            var tickCount = 0
            while (isActive) {
                delay(3000L)
                tickCount++
                val settings = _uiState.value.settings
                val media = mediaRepository.mediaState.value
                if (settings.companionRole == CompanionDeviceRole.PHONE_TRANSMITTER &&
                    companionBridgeRepository.bridgeState.value.isAnyLinkConnected
                ) {
                    if (media.isPlaying) {
                        companionBridgeRepository.sendMediaSnapshot(media) {
                            mediaRepository.extractCompactArtJpegBytes()
                        }
                        cloudLinkController.publishMediaIfNeeded(media)
                    }
                    if (tickCount % 5 == 0) {
                        val batIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                        val bat = extractBatteryInfo(batIntent)
                        systemTelemetryFlow.update {
                            it.copy(
                                batteryPercent = bat.percent,
                                isCharging = bat.isCharging,
                                batteryPluggedSource = bat.pluggedSource,
                                batteryTempC = bat.temperatureC
                            )
                        }
                        companionBridgeRepository.updateLocalBatteryStatus(
                            percent = bat.percent,
                            isCharging = bat.isCharging,
                            pluggedSource = bat.pluggedSource,
                            temperatureC = bat.temperatureC,
                            force = true
                        )
                        cloudLinkController.publishBatteryIfNeeded(
                            percent = bat.percent,
                            isCharging = bat.isCharging,
                            pluggedSource = bat.pluggedSource,
                            temperatureC = bat.temperatureC
                        )
                    }
                }
            }
        }

        // Stream captured WhatsApp/Messenger notifications from Phone -> Car
        viewModelScope.launch {
            VeloNotificationBridge.localCapturedEvents.collect { chatEvent ->
                companionBridgeRepository.sendChatNotification(chatEvent)
            }
        }

        // Execute remote playback & config commands received from Car Stereo or Velo Link phone app
        viewModelScope.launch {
            companionBridgeRepository.incomingCommands.collect { cmd ->
                when (cmd.action) {
                    VeloLinkProtocol.ACTION_PLAY_PAUSE -> mediaRepository.playPause()
                    VeloLinkProtocol.ACTION_NEXT -> {
                        companionBridgeRepository.invalidateLastSentArtKey()
                        mediaRepository.skipNext()
                    }
                    VeloLinkProtocol.ACTION_PREV -> {
                        companionBridgeRepository.invalidateLastSentArtKey()
                        mediaRepository.skipPrevious()
                    }
                    VeloLinkProtocol.ACTION_REWIND_10 -> mediaRepository.seekRelative(-10_000L)
                    VeloLinkProtocol.ACTION_FORWARD_10 -> mediaRepository.seekRelative(10_000L)
                    VeloLinkProtocol.ACTION_SEEK -> mediaRepository.seekTo(cmd.valueMs)
                    VeloLinkProtocol.ACTION_GET_CONFIG -> sendCurrentSettingsToPhone()
                    VeloLinkProtocol.ACTION_RESET_CARDS -> resetAllCardsAndLayouts()
                    VeloLinkProtocol.ACTION_CLEAR_PHOTOS -> clearAllPhotos(syncRemote = false)
                    VeloLinkProtocol.ACTION_CLEAR_ROUTE -> clearMapRoute(syncRemote = false)
                }
            }
        }

        // Persist and display photos uploaded from the phone over Velo Link
        viewModelScope.launch {
            companionBridgeRepository.incomingPhotos.collect { upload ->
                val bytes = runCatching {
                    Base64.decode(upload.jpegBase64, Base64.DEFAULT)
                }.getOrNull() ?: return@collect
                val existing = photosStateFlow.value.photoPaths
                val updated = photoRepository.saveSyncedPhotoBytes(
                    id = upload.id,
                    jpegBytes = bytes,
                    existingPaths = existing,
                    clearFirst = upload.clearFirst,
                    protectedPaths = protectedPathsForActiveProfile(),
                    ownerTag = _driverProfilesState.value.activeProfileId
                )
                if (updated.isNotEmpty()) {
                    photoActiveIndexFlow.value = (updated.size - 1).coerceAtLeast(0)
                }
                preferences.setPhotoPaths(updated)
            }
        }

        // Apply trip routes pushed from the Velo Link phone app
        viewModelScope.launch {
            companionBridgeRepository.incomingRoutes.collect { route ->
                applyIncomingRoute(route)
            }
        }

        // Apply live dashboard settings received in real time from Velo Link phone app
        viewModelScope.launch {
            companionBridgeRepository.incomingSettings.collect { update ->
                applyIncomingSetting(update.key, update.value)
            }
        }

        // Apply remote Phone GPS onto Maps & Odometer when in Car Receiver mode
        viewModelScope.launch {
            companionBridgeRepository.remoteGps.collect { remote ->
                if (remote == null) return@collect
                val gpsMode = _uiState.value.settings.gpsSourceMode
                if (gpsMode == GpsSourceMode.CAR_LOCAL) return@collect

                val sourceTag = when {
                    remote.viaBluetooth && remote.viaWifi -> GpsActiveSource.PHONE_BT_WIFI
                    remote.viaWifi -> GpsActiveSource.PHONE_WIFI
                    else -> GpsActiveSource.PHONE_BLUETOOTH
                }

                val prevLat = lastRemoteGpsLat
                val prevLon = lastRemoteGpsLon
                val prevElapsed = lastRemoteGpsElapsedMs
                val rawDistance = if (prevLat != null && prevLon != null) {
                    val out = FloatArray(1)
                    Location.distanceBetween(prevLat, prevLon, remote.latitude, remote.longitude, out)
                    out[0]
                } else {
                    0f
                }
                val elapsedDelta = if (prevElapsed > 0L) (remote.receivedElapsedMs - prevElapsed).coerceAtLeast(0L) else 0L
                val deltaMeters = LocationRepository.filterOdometerDeltaMeters(
                    rawDistanceMeters = rawDistance,
                    accuracyMeters = remote.accuracyMeters.toFloat(),
                    elapsedMs = elapsedDelta
                )
                lastRemoteGpsLat = remote.latitude
                lastRemoteGpsLon = remote.longitude
                lastRemoteGpsElapsedMs = remote.receivedElapsedMs

                if (deltaMeters > 0f) {
                    pendingOdometerMeters += deltaMeters
                    if (pendingOdometerMeters >= 25.0) {
                        val wholeMeters = pendingOdometerMeters.toLong()
                        pendingOdometerMeters -= wholeMeters
                        preferences.addOdometerMeters(wholeMeters)
                    }
                }

                odometerStateFlow.update { current ->
                    current.copy(
                        hasLocationPermission = true,
                        hasGpsFix = true,
                        gpsSource = sourceTag,
                        speedKmh = remote.speedKmh,
                        maxSpeedKmh = maxOf(current.maxSpeedKmh, remote.speedKmh),
                        tripDistanceKm = current.tripDistanceKm + (deltaMeters / 1000.0),
                        accuracyMeters = remote.accuracyMeters
                    )
                }

                mapsStateFlow.update { current ->
                    current.copy(
                        hasLocationPermission = true,
                        latitude = remote.latitude,
                        longitude = remote.longitude,
                        gpsSource = sourceTag,
                        speedKmh = remote.speedKmh,
                        accuracyMeters = remote.accuracyMeters
                    )
                }
                maybeAutoRefreshActiveRoute(remote.latitude, remote.longitude)
            }
        }

        viewModelScope.launch {
            combine(
                combine(
                    installedAppsFlow,
                    preferences.settingsFlow,
                    searchQueryFlow,
                    isLoadingFlow,
                    systemTelemetryFlow
                ) { installed, settings, query, loading, telemetry ->
                    CoreCombineState(installed, settings, query, loading, telemetry)
                },
                recentPackagesFlow,
                combine(
                    mediaRepository.mediaState,
                    companionBridgeRepository.remoteMedia,
                    companionBridgeRepository.bridgeState,
                    companionBridgeRepository.remoteBattery
                ) { localMedia, remoteMedia, bridge, remoteBattery ->
                    mergeMediaStates(localMedia, remoteMedia, bridge) to remoteBattery
                },
                combine(
                    lyricsStateFlow,
                    mapsStateFlow,
                    odometerStateFlow,
                    equalizerRepository.eqState,
                    weatherStateFlow
                ) { lyrics, maps, odo, eq, weather ->
                    SecondaryCombineState(lyrics, maps, odo, eq, weather)
                },
                combine(
                    VeloNotificationBridge.notifications,
                    VeloNotificationBridge.activeBanner,
                    companionBridgeRepository.bridgeState,
                    combine(photosStateFlow, customWallpaperBitmapFlow) { photos, customWallpaper ->
                        photos to customWallpaper
                    },
                    liveCardOpacityOverrideFlow
                ) { chats, banner, bridge, photosAndWallpaper, liveCardOpacity ->
                    TertiaryCombineState(
                        chats = chats,
                        banner = banner,
                        bridge = bridge,
                        photos = photosAndWallpaper.first,
                        customWallpaperBitmap = photosAndWallpaper.second,
                        liveCardOpacity = liveCardOpacity
                    )
                }
            ) { core, recentPkgs, mediaAndBattery, secondary, tertiary ->
                val mergedMedia = mediaAndBattery.first
                val remoteBattery = mediaAndBattery.second
                val installed = core.installed
                val settings = core.settings.let { base ->
                    val override = tertiary.liveCardOpacity
                    if (override != null) base.copy(cardOpacity = override) else base
                }
                val query = core.query
                val loading = core.loading
                val telemetry = core.telemetry

                val hiddenSet = settings.hiddenPackages
                val visibleApps = installed.filterNot { it.packageName in hiddenSet }
                val hiddenAppsList = installed.filter { it.packageName in hiddenSet }

                val appByPackage = visibleApps.associateBy { it.packageName }
                val pinnedList = settings.pinnedPackages.mapNotNull { pkg -> appByPackage[pkg] }
                val recentList = recentPkgs.mapNotNull { pkg -> appByPackage[pkg] }
                val taskbarList = (pinnedList + recentList)
                    .distinctBy { it.packageName }
                    .ifEmpty { visibleApps.take(6) }

                val normalizedQuery = AppEntry.normalizeText(query)
                val filtered = if (normalizedQuery.isEmpty()) {
                    visibleApps
                } else {
                    visibleApps.filter { app ->
                        app.normalizedLabel.contains(normalizedQuery)
                    }
                }

                val sections = filtered.map { it.sectionLetter }.distinct()
                val formattedClock = formatClock(telemetry.nowMillis, settings.use24HourClock)
                val formattedDate = formatDate(telemetry.nowMillis)
                val (detectedReceivers, activeReceiver) = AndroidAutoRepository.resolveReceivers(
                    installedApps = installed,
                    preferredPackage = settings.androidAutoPackage
                )
                val androidAutoUi = AndroidAutoUiState(
                    preferredPackage = settings.androidAutoPackage,
                    launchMode = settings.androidAutoLaunchMode,
                    detectedReceivers = detectedReceivers,
                    activeReceiver = activeReceiver
                )

                LauncherUiState(
                    isLoading = loading,
                    hasLoadedSettings = true,
                    allVisibleApps = visibleApps,
                    pinnedApps = pinnedList,
                    taskbarApps = taskbarList,
                    recentPackageSet = recentPkgs.toSet(),
                    hiddenApps = hiddenAppsList,
                    filteredApps = filtered,
                    availableSections = sections,
                    searchQuery = query,
                    isDefaultHome = telemetry.isDefaultHome,
                    settings = settings,
                    clockText = formattedClock,
                    dateText = formattedDate,
                    batteryPercent = telemetry.batteryPercent,
                    isCharging = telemetry.isCharging,
                    memoryUsageMb = telemetry.memoryUsageMb,
                    cachedIconCount = repository.getCachedIconCount(),
                    audio = telemetry.audio,
                    media = mergedMedia,
                    lyrics = secondary.lyrics,
                    maps = secondary.maps,
                    odometer = secondary.odometer.copy(
                        totalDistanceKm = settings.odometerTotalKm + (pendingOdometerMeters / 1000.0)
                    ),
                    equalizer = secondary.equalizer,
                    weather = secondary.weather,
                    photos = tertiary.photos,
                    phoneBattery = remoteBattery,
                    androidAuto = androidAutoUi,
                    chatNotifications = tertiary.chats,
                    activeChatBanner = tertiary.banner,
                    hasLocalNotificationAccess = mediaRepository.isNotificationAccessEnabled(),
                    companionBridge = tertiary.bridge,
                    customWallpaperBitmap = tertiary.customWallpaperBitmap,
                    statusMessage = statusMessageFlow.value
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            val apps = repository.loadInstalledApps()
            val snapshot = preferences.getSnapshot()
            if (!snapshot.pinsInitialized && apps.isNotEmpty()) {
                val suggested = repository.suggestDefaultPins(apps)
                preferences.initializeDefaultPins(suggested)
            }
            installedAppsFlow.value = apps
            isLoadingFlow.value = false
            refreshDefaultHomeStatus()
        }
    }

    fun refreshDefaultHomeStatus() {
        val isDefault = repository.isDefaultLauncher()
        val memMb = computeUsedMemoryMb()
        val audio = repository.getAudioSnapshot()
        mediaRepository.refreshAll()
        VeloMediaNotificationListener.syncActiveNotificationsNow()
        companionBridgeRepository.refreshAdapterAndDevices()
        systemTelemetryFlow.update {
            it.copy(
                isDefaultHome = isDefault,
                nowMillis = System.currentTimeMillis(),
                memoryUsageMb = memMb,
                audio = audio
            )
        }
    }

    fun refreshNotificationsNow() {
        mediaRepository.refreshAll()
        VeloMediaNotificationListener.syncActiveNotificationsNow()
    }

    private fun refreshSystemTelemetry() {
        systemTelemetryFlow.update {
            it.copy(
                nowMillis = System.currentTimeMillis(),
                memoryUsageMb = computeUsedMemoryMb(),
                audio = repository.getAudioSnapshot()
            )
        }
    }

    fun updateSearchQuery(query: String, onAutoLaunch: ((AppEntry) -> Unit)? = null) {
        searchQueryFlow.value = query
        if (query.isNotBlank() && _uiState.value.settings.autoLaunchSingleMatch) {
            val normalized = AppEntry.normalizeText(query)
            val matches = _uiState.value.allVisibleApps.filter {
                it.normalizedLabel.contains(normalized)
            }
            if (matches.size == 1) {
                val single = matches.first()
                onAutoLaunch?.invoke(single)
                launchApp(single)
            }
        }
    }

    fun clearSearch() {
        searchQueryFlow.value = ""
    }

    suspend fun getAppIcon(app: AppEntry): ImageBitmap? {
        if (!_uiState.value.settings.showIcons) return null
        return repository.loadAppIcon(app)
    }

    fun launchApp(app: AppEntry): Boolean {
        val launched = repository.launchApp(app)
        if (launched) {
            searchQueryFlow.value = ""
            recentPackagesFlow.update { current ->
                (listOf(app.packageName) + current.filterNot { it == app.packageName }).take(6)
            }
        } else {
            statusMessageFlow.value = app.label
        }
        return launched
    }

    fun consumeStatusMessage() {
        statusMessageFlow.value = null
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun openAppInfo(app: AppEntry) = repository.openAppInfo(app.packageName)

    fun uninstallApp(app: AppEntry) = repository.requestUninstall(app.packageName)

    fun launchDialer() = repository.launchDialer()

    fun launchCamera() = repository.launchCamera()

    fun launchDeviceSettings() = repository.launchDeviceSettings()

    fun launchNavigation() {
        if (!repository.launchNavigation(installedAppsFlow.value)) {
            statusMessageFlow.value = "Mapas"
        }
    }

    fun launchMusicApp() {
        if (!repository.launchMusicApp(installedAppsFlow.value)) {
            statusMessageFlow.value = "Música"
        }
    }

    fun openBluetoothSettings() = repository.openBluetoothSettings()

    fun openBluetoothMusicApp() {
        if (!mediaRepository.openBluetoothMusicApp()) {
            statusMessageFlow.value = "Música Bluetooth"
        }
    }

    fun openNotificationAccessSettings() {
        mediaRepository.openNotificationAccessSettings()
    }

    fun loadLyricsForCurrentTrack(forceRefresh: Boolean = false) {
        val media = _uiState.value.media
        val trackKey = LyricsRepository.buildTrackKey(media.trackTitle, media.trackArtist)
        if (trackKey.isEmpty()) {
            lyricsFetchJob?.cancel()
            lyricsTranslationJob?.cancel()
            lyricsStateFlow.value = LyricsUiState.Idle
            return
        }

        val current = lyricsStateFlow.value
        if (!forceRefresh && current is LyricsUiState.Available && current.trackKey == trackKey) {
            return
        }
        if (!forceRefresh && current is LyricsUiState.Loading && current.trackKey == trackKey) {
            return
        }

        lyricsFetchJob?.cancel()
        lyricsTranslationJob?.cancel()
        if (forceRefresh) {
            lyricsTranslationRepository.evict(trackKey)
        }
        lyricsStateFlow.value = LyricsUiState.Loading(trackKey)
        lyricsFetchJob = viewModelScope.launch {
            val result = lyricsRepository.fetchLyrics(
                rawTitle = media.trackTitle,
                rawArtist = media.trackArtist,
                rawAlbum = media.trackAlbum,
                durationMs = media.durationMs,
                forceRefresh = forceRefresh
            )
            if (result is LyricsUiState.Available && result.lines.isNotEmpty()) {
                val cachedTranslation = if (!forceRefresh) {
                    lyricsTranslationRepository.getCached(result.trackKey)
                } else {
                    null
                }
                if (cachedTranslation != null &&
                    (cachedTranslation.isAlreadySpanish || cachedTranslation.translatedLines.size == result.lines.size)
                ) {
                    lyricsStateFlow.value = result.copy(
                        translatedLines = cachedTranslation.translatedLines,
                        isAlreadySpanish = cachedTranslation.isAlreadySpanish,
                        isTranslating = false,
                        translationError = null
                    )
                } else {
                    lyricsStateFlow.value = result.copy(isTranslating = true, translationError = null)
                    launchLyricsTranslation(result, forceRefresh = forceRefresh)
                }
            } else {
                lyricsStateFlow.value = result
            }
        }
    }

    private fun launchLyricsTranslation(
        available: LyricsUiState.Available,
        forceRefresh: Boolean
    ) {
        lyricsTranslationJob?.cancel()
        val trackKey = available.trackKey
        val originalTexts = available.lines.map { it.text }
        lyricsTranslationJob = viewModelScope.launch {
            try {
                if (ensureFirebaseInitialized(appContext) == null) {
                    val latest = lyricsStateFlow.value
                    if (latest is LyricsUiState.Available && latest.trackKey == trackKey) {
                        lyricsStateFlow.value = latest.copy(
                            isTranslating = false,
                            translationError = "Firebase no está inicializado en esta instalación."
                        )
                    }
                    return@launch
                }
                val translated = lyricsTranslationRepository.translateLyricsToSpanish(
                    trackKey = trackKey,
                    originalLines = originalTexts,
                    forceRefresh = forceRefresh
                )
                val latest = lyricsStateFlow.value
                if (latest is LyricsUiState.Available && latest.trackKey == trackKey) {
                    lyricsStateFlow.value = latest.copy(
                        translatedLines = translated.translatedLines,
                        isAlreadySpanish = translated.isAlreadySpanish,
                        isTranslating = false,
                        translationError = null
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("LyricsTranslateAI", "Translation timed out for $trackKey", e)
                val latest = lyricsStateFlow.value
                if (latest is LyricsUiState.Available && latest.trackKey == trackKey) {
                    lyricsStateFlow.value = latest.copy(
                        isTranslating = false,
                        translationError = "Tiempo de espera agotado al traducir."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("LyricsTranslateAI", "Translation failed for $trackKey", e)
                val latest = lyricsStateFlow.value
                if (latest is LyricsUiState.Available && latest.trackKey == trackKey) {
                    lyricsStateFlow.value = latest.copy(
                        isTranslating = false,
                        translationError = e.localizedMessage ?: "No se pudo traducir la letra."
                    )
                }
            }
        }
    }

    fun clearLyrics() {
        lyricsFetchJob?.cancel()
        lyricsTranslationJob?.cancel()
        lyricsStateFlow.value = LyricsUiState.Idle
    }

    fun dispatchMediaPrevious() {
        companionBridgeRepository.invalidateLastSentArtKey()
        if (!sendRemoteControlIfActive(VeloLinkProtocol.ACTION_PREV)) {
            mediaRepository.skipPrevious()
        }
        refreshSystemTelemetry()
    }

    fun dispatchMediaPlayPause() {
        if (!sendRemoteControlIfActive(VeloLinkProtocol.ACTION_PLAY_PAUSE)) {
            mediaRepository.playPause()
        }
        systemTelemetryFlow.update {
            it.copy(audio = it.audio.copy(isMusicActive = !it.audio.isMusicActive))
        }
    }

    fun dispatchMediaNext() {
        companionBridgeRepository.invalidateLastSentArtKey()
        if (!sendRemoteControlIfActive(VeloLinkProtocol.ACTION_NEXT)) {
            mediaRepository.skipNext()
        }
        refreshSystemTelemetry()
    }

    fun mediaRewind10() {
        if (!sendRemoteControlIfActive(VeloLinkProtocol.ACTION_REWIND_10)) {
            mediaRepository.seekRelative(-10_000L)
        }
    }

    fun mediaForward10() {
        if (!sendRemoteControlIfActive(VeloLinkProtocol.ACTION_FORWARD_10)) {
            mediaRepository.seekRelative(10_000L)
        }
    }

    private fun sendRemoteControlIfActive(action: String): Boolean {
        val settings = _uiState.value.settings
        val bridge = companionBridgeRepository.bridgeState.value
        if (settings.companionRole == CompanionDeviceRole.CAR_RECEIVER && bridge.isAnyLinkConnected) {
            if (bridge.isWifiConnected || bridge.isBluetoothConnected) {
                return companionBridgeRepository.sendRemoteCommand(action)
            }
            return cloudLinkController.publishCommandIfNeeded(action)
        }
        return false
    }

    fun volumeUp() {
        val updated = repository.adjustMusicVolume(AudioManager.ADJUST_RAISE)
        systemTelemetryFlow.update { it.copy(audio = updated) }
    }

    fun volumeDown() {
        val updated = repository.adjustMusicVolume(AudioManager.ADJUST_LOWER)
        systemTelemetryFlow.update { it.copy(audio = updated) }
    }

    fun toggleMute() {
        val updated = repository.toggleMusicMute()
        systemTelemetryFlow.update { it.copy(audio = updated) }
    }

    fun createDefaultLauncherIntent(): Intent = repository.createDefaultLauncherIntent()

    fun togglePin(app: AppEntry) {
        viewModelScope.launch {
            preferences.togglePinnedPackage(app.packageName)
        }
    }

    fun hideApp(app: AppEntry) {
        viewModelScope.launch {
            preferences.hidePackage(app.packageName)
        }
    }

    fun unhideApp(app: AppEntry) {
        viewModelScope.launch {
            preferences.unhidePackage(app.packageName)
        }
    }

    fun setThemeMode(mode: LauncherThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
        }
    }

    fun setAccentStyle(style: LauncherAccentStyle) {
        viewModelScope.launch {
            preferences.setAccentStyle(style)
        }
    }

    fun setBackgroundStyle(style: LauncherBackgroundStyle) {
        viewModelScope.launch {
            preferences.setBackgroundStyle(style)
        }
    }

    fun setCustomWallpaperFromUri(uri: Uri) {
        viewModelScope.launch {
            val prevPath = _uiState.value.settings.customWallpaperPath
            val savedPath = photoRepository.importWallpaperFromUri(
                uri = uri,
                previousPath = prevPath,
                protectedPaths = protectedPathsForActiveProfile()
            )
            if (!savedPath.isNullOrBlank()) {
                preferences.setCustomWallpaperPath(savedPath)
                preferences.setBackgroundStyle(LauncherBackgroundStyle.CUSTOM_PHOTO)
                customWallpaperBitmapFlow.value = photoRepository.loadWallpaperBitmap(savedPath)
            }
        }
    }

    fun clearCustomWallpaper() {
        viewModelScope.launch {
            val prevPath = _uiState.value.settings.customWallpaperPath
            photoRepository.clearWallpaper(
                currentPath = prevPath,
                protectedPaths = protectedPathsForActiveProfile()
            )
            preferences.setCustomWallpaperPath("")
            if (_uiState.value.settings.backgroundStyle == LauncherBackgroundStyle.CUSTOM_PHOTO) {
                preferences.setBackgroundStyle(LauncherBackgroundStyle.THEME_GLOW)
            }
            customWallpaperBitmapFlow.value = null
        }
    }

    fun setMusicVisualizerStyle(style: MusicVisualizerStyle) {
        viewModelScope.launch {
            preferences.setMusicVisualizerStyle(style)
        }
    }

    fun setUiScale(scale: Float) {
        viewModelScope.launch {
            preferences.setUiScale(scale)
        }
    }

    fun setCardOpacity(opacity: Float, persist: Boolean = true) {
        val clamped = LauncherSettingsState.clampCardOpacity(opacity)
        liveCardOpacityOverrideFlow.value = clamped
        if (persist) {
            viewModelScope.launch {
                preferences.setCardOpacity(clamped)
                liveCardOpacityOverrideFlow.value = null
            }
        }
    }

    fun setShowIcons(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled) {
                repository.clearIconCache()
            }
            preferences.setShowIcons(enabled)
        }
    }

    fun setAutoLaunchSingleMatch(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoLaunchSingleMatch(enabled)
        }
    }

    fun setUse24HourClock(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setUse24HourClock(enabled)
        }
    }

    fun savePlayerCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        viewModelScope.launch(NonCancellable) {
            preferences.setPlayerCardLayout(widthFraction, heightFraction, posXFraction, posYFraction)
        }
    }

    fun resetPlayerCardLayout() {
        viewModelScope.launch(NonCancellable) {
            preferences.resetPlayerCardLayout()
        }
    }

    fun saveMapsCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        viewModelScope.launch(NonCancellable) {
            preferences.setMapsCardLayout(widthFraction, heightFraction, posXFraction, posYFraction)
        }
    }

    fun resetMapsCardLayout() {
        viewModelScope.launch(NonCancellable) {
            preferences.resetMapsCardLayout()
        }
    }

    fun searchOnMaps(query: String) {
        val trimmed = query.trim()
        mapSearchJob?.cancel()
        routeFetchJob?.cancel()
        if (trimmed.isEmpty()) {
            clearMapRoute(syncRemote = false)
            return
        }

        mapsStateFlow.update {
            it.copy(
                searchQuery = trimmed,
                isSearching = true,
                searchNotFound = false,
                searchSuggestions = emptyList(),
                routePoints = emptyList(),
                routeDistanceMeters = null,
                routeDurationSeconds = null,
                routeOptions = emptyList(),
                selectedRouteIndex = 0,
                routeReceivedFromPhone = false,
                isLoadingRoute = false,
                routeFailed = false
            )
        }

        mapSearchJob = viewModelScope.launch {
            val originSnap = mapsStateFlow.value
            val refLat = originSnap.tripOriginLat ?: originSnap.latitude
            val refLon = originSnap.tripOriginLon ?: originSnap.longitude
            val results = mapTileRepository.searchPlaces(
                query = trimmed,
                nearLat = refLat,
                nearLon = refLon,
                limit = 5
            )
            if (results.isEmpty()) {
                mapsStateFlow.update { it.copy(isSearching = false, searchNotFound = true, searchSuggestions = emptyList()) }
                return@launch
            }
            val best = results.first()
            mapsStateFlow.update { current ->
                current.copy(
                    destinationLabel = best.displayName,
                    destinationLat = best.latitude,
                    destinationLng = best.longitude,
                    searchSuggestions = if (results.size > 1) results else emptyList(),
                    isSearching = false,
                    searchNotFound = false,
                    routeReceivedFromPhone = false,
                    refreshNonce = current.refreshNonce + 1
                )
            }
            val snap = mapsStateFlow.value
            fetchDrivingRouteIfPossible(
                originLat = snap.tripOriginLat ?: snap.latitude,
                originLon = snap.tripOriginLon ?: snap.longitude,
                destLat = best.latitude,
                destLon = best.longitude
            )
        }
    }

    fun selectMapSearchSuggestion(place: MapSearchResult) {
        mapSearchJob?.cancel()
        routeFetchJob?.cancel()
        mapsStateFlow.update { current ->
            current.copy(
                searchQuery = place.displayName,
                destinationLabel = place.displayName,
                destinationLat = place.latitude,
                destinationLng = place.longitude,
                searchSuggestions = emptyList(),
                isSearching = false,
                searchNotFound = false,
                routeReceivedFromPhone = false,
                routePoints = emptyList(),
                routeDistanceMeters = null,
                routeDurationSeconds = null,
                routeOptions = emptyList(),
                selectedRouteIndex = 0,
                refreshNonce = current.refreshNonce + 1
            )
        }
        val snap = mapsStateFlow.value
        fetchDrivingRouteIfPossible(
            originLat = snap.tripOriginLat ?: snap.latitude,
            originLon = snap.tripOriginLon ?: snap.longitude,
            destLat = place.latitude,
            destLon = place.longitude
        )
    }

    fun clearMapSuggestions() {
        mapsStateFlow.update { it.copy(searchSuggestions = emptyList()) }
    }

    fun setTripOriginFromQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            clearTripOrigin()
            return
        }
        viewModelScope.launch {
            val snap = mapsStateFlow.value
            val found = mapTileRepository.searchPlace(
                query = trimmed,
                nearLat = snap.latitude,
                nearLon = snap.longitude
            )
            if (found != null) {
                mapsStateFlow.update { current ->
                    current.copy(
                        tripOriginLabel = found.displayName,
                        tripOriginLat = found.latitude,
                        tripOriginLon = found.longitude,
                        isFollowingGps = false,
                        routeReceivedFromPhone = false
                    )
                }
                val updated = mapsStateFlow.value
                fetchDrivingRouteIfPossible(
                    originLat = found.latitude,
                    originLon = found.longitude,
                    destLat = updated.destinationLat,
                    destLon = updated.destinationLng
                )
            }
        }
    }

    fun clearTripOrigin() {
        mapsStateFlow.update {
            it.copy(
                tripOriginLabel = null,
                tripOriginLat = null,
                tripOriginLon = null,
                isFollowingGps = true
            )
        }
        val snap = mapsStateFlow.value
        if (snap.destinationLat != null && snap.destinationLng != null) {
            fetchDrivingRouteIfPossible(
                originLat = snap.latitude,
                originLon = snap.longitude,
                destLat = snap.destinationLat,
                destLon = snap.destinationLng
            )
        }
    }

    fun selectRouteOption(index: Int) {
        mapsStateFlow.update { current ->
            val option = current.routeOptions.firstOrNull { it.index == index }
                ?: current.routeOptions.getOrNull(index)
                ?: return@update current
            current.copy(
                selectedRouteIndex = option.index,
                routePoints = option.points,
                routeDistanceMeters = option.distanceMeters,
                routeDurationSeconds = option.durationSeconds,
                refreshNonce = current.refreshNonce + 1
            )
        }
    }

    fun sendCurrentRouteToCar(): Boolean {
        val snap = mapsStateFlow.value
        val destLat = snap.destinationLat ?: return false
        val destLon = snap.destinationLng ?: return false
        val destName = snap.destinationLabel ?: return false
        val activeOption = snap.routeOptions.firstOrNull { it.index == snap.selectedRouteIndex }
            ?: snap.routeOptions.firstOrNull()
        val points = activeOption?.points ?: snap.routePoints
        val encodedPoly = MapTileRepository.encodeGooglePolyline(points)
        val routePacket = VeloLinkPacket.RouteUpdate(
            destinationName = destName,
            destLat = destLat,
            destLon = destLon,
            originLat = snap.tripOriginLat ?: snap.latitude,
            originLon = snap.tripOriginLon ?: snap.longitude,
            originName = snap.tripOriginLabel.orEmpty(),
            distanceMeters = activeOption?.distanceMeters ?: snap.routeDistanceMeters ?: 0.0,
            durationSeconds = activeOption?.durationSeconds ?: snap.routeDurationSeconds ?: 0.0,
            routeIndex = activeOption?.index ?: 0,
            label = activeOption?.label.orEmpty(),
            polyline = encodedPoly,
            clear = false
        )
        val sentLocal = companionBridgeRepository.sendRouteUpdate(routePacket)
        val cloudState = cloudLinkController.state.value
        val sentCloud = cloudState.isSignedIn && cloudState.isSessionActive
        if (sentCloud) {
            cloudLinkController.publishRouteIfNeeded(routePacket)
        }
        val sent = sentLocal || sentCloud
        if (sent) {
            mapsStateFlow.update { it.copy(routeSentNonce = it.routeSentNonce + 1) }
        }
        return sent
    }

    private fun applyIncomingRoute(route: VeloLinkPacket.RouteUpdate) {
        if (route.clear) {
            clearMapRoute(syncRemote = false)
            return
        }
        mapSearchJob?.cancel()
        routeFetchJob?.cancel()

        val decodedPoints = if (route.polyline.isNotBlank()) {
            MapTileRepository.decodeGooglePolyline(route.polyline)
        } else {
            emptyList()
        }
        val initialOption = if (decodedPoints.size >= 2) {
            listOf(
                MapRouteOption(
                    index = 0,
                    label = route.label.ifBlank { "Ruta Velo Link" },
                    points = decodedPoints,
                    distanceMeters = route.distanceMeters,
                    durationSeconds = route.durationSeconds,
                    isFastest = true,
                    isShortest = false
                )
            )
        } else {
            emptyList()
        }

        mapsStateFlow.update { current ->
            current.copy(
                searchQuery = route.destinationName,
                destinationLabel = route.destinationName,
                destinationLat = route.destLat,
                destinationLng = route.destLon,
                tripOriginLabel = route.originName.takeIf { it.isNotBlank() },
                tripOriginLat = route.originLat,
                tripOriginLon = route.originLon,
                searchSuggestions = emptyList(),
                isSearching = false,
                searchNotFound = false,
                isFollowingGps = false,
                routeReceivedFromPhone = true,
                routeOptions = initialOption,
                selectedRouteIndex = 0,
                routePoints = decodedPoints,
                routeDistanceMeters = route.distanceMeters.takeIf { it > 0.0 },
                routeDurationSeconds = route.durationSeconds.takeIf { it > 0.0 },
                isLoadingRoute = false,
                routeFailed = false,
                refreshNonce = current.refreshNonce + 1
            )
        }

        // Also query OSRM alternatives so the driver can compare and pick the best route right on the stereo
        val snap = mapsStateFlow.value
        val originLat = route.originLat ?: snap.latitude
        val originLon = route.originLon ?: snap.longitude
        if (originLat != null && originLon != null) {
            fetchDrivingRouteIfPossible(
                originLat = originLat,
                originLon = originLon,
                destLat = route.destLat,
                destLon = route.destLon,
                preserveExistingIfFailed = decodedPoints.size >= 2,
                preferredRouteIndex = route.routeIndex
            )
        }
    }

    fun clearMapRoute(syncRemote: Boolean = true) {
        mapSearchJob?.cancel()
        routeFetchJob?.cancel()
        lastRouteOriginLat = null
        lastRouteOriginLon = null
        val hadRoute = mapsStateFlow.value.destinationLat != null
        mapsStateFlow.update {
            it.copy(
                searchQuery = "",
                destinationLabel = null,
                destinationLat = null,
                destinationLng = null,
                tripOriginLabel = null,
                tripOriginLat = null,
                tripOriginLon = null,
                searchSuggestions = emptyList(),
                isSearching = false,
                searchNotFound = false,
                routePoints = emptyList(),
                routeDistanceMeters = null,
                routeDurationSeconds = null,
                routeOptions = emptyList(),
                selectedRouteIndex = 0,
                routeReceivedFromPhone = false,
                isLoadingRoute = false,
                routeFailed = false
            )
        }
        if (syncRemote && hadRoute && companionBridgeRepository.bridgeState.value.isAnyLinkConnected) {
            val clearPacket = VeloLinkPacket.RouteUpdate(
                destinationName = "",
                destLat = 0.0,
                destLon = 0.0,
                clear = true
            )
            companionBridgeRepository.sendRouteUpdate(clearPacket)
            cloudLinkController.publishRouteIfNeeded(clearPacket)
        }
    }

    private fun maybeAutoRefreshActiveRoute(originLat: Double, originLon: Double) {
        val snap = mapsStateFlow.value
        if (snap.tripOriginLat != null && snap.tripOriginLon != null) return
        val destLat = snap.destinationLat ?: return
        val destLon = snap.destinationLng ?: return
        if (snap.isLoadingRoute) return
        if (snap.routePoints.isEmpty() && !snap.routeFailed) {
            fetchDrivingRouteIfPossible(originLat, originLon, destLat, destLon)
            return
        }
        val prevLat = lastRouteOriginLat
        val prevLon = lastRouteOriginLon
        if (prevLat != null && prevLon != null) {
            val outDist = FloatArray(1)
            Location.distanceBetween(prevLat, prevLon, originLat, originLon, outDist)
            if (outDist[0] >= 200f) {
                fetchDrivingRouteIfPossible(originLat, originLon, destLat, destLon)
            }
        }
    }

    private fun fetchDrivingRouteIfPossible(
        originLat: Double?,
        originLon: Double?,
        destLat: Double?,
        destLon: Double?,
        preserveExistingIfFailed: Boolean = false,
        preferredRouteIndex: Int = 0
    ) {
        if (originLat == null || originLon == null || destLat == null || destLon == null) return
        routeFetchJob?.cancel()
        lastRouteOriginLat = originLat
        lastRouteOriginLon = originLon
        mapsStateFlow.update {
            it.copy(
                isLoadingRoute = true,
                routeFailed = false
            )
        }
        routeFetchJob = viewModelScope.launch {
            val options = mapTileRepository.fetchDrivingRoutes(originLat, originLon, destLat, destLon)
            mapsStateFlow.update { current ->
                if (current.destinationLat == destLat && current.destinationLng == destLon) {
                    if (options.isNotEmpty()) {
                        val chosen = options.getOrNull(preferredRouteIndex.coerceIn(0, options.lastIndex))
                            ?: options.first()
                        current.copy(
                            routeOptions = options,
                            selectedRouteIndex = chosen.index,
                            routePoints = chosen.points,
                            routeDistanceMeters = chosen.distanceMeters,
                            routeDurationSeconds = chosen.durationSeconds,
                            isLoadingRoute = false,
                            routeFailed = false,
                            refreshNonce = current.refreshNonce + 1
                        )
                    } else if (preserveExistingIfFailed && current.routePoints.size >= 2) {
                        current.copy(
                            isLoadingRoute = false,
                            routeFailed = false
                        )
                    } else {
                        current.copy(
                            routeOptions = emptyList(),
                            selectedRouteIndex = 0,
                            routePoints = emptyList(),
                            routeDistanceMeters = null,
                            routeDurationSeconds = null,
                            isLoadingRoute = false,
                            routeFailed = true
                        )
                    }
                } else {
                    current
                }
            }
        }
    }

    fun toggleMapsLayer() {
        mapsStateFlow.update {
            it.copy(isSatellite = !it.isSatellite)
        }
    }

    fun setMapsFollowGps(following: Boolean) {
        mapsStateFlow.update {
            it.copy(isFollowingGps = following)
        }
    }

    fun refreshMapsLocation() {
        val gpsMode = _uiState.value.settings.gpsSourceMode
        val remoteGps = companionBridgeRepository.remoteGps.value
        if (gpsMode != GpsSourceMode.CAR_LOCAL && remoteGps != null) {
            val src = when {
                remoteGps.viaBluetooth && remoteGps.viaWifi -> GpsActiveSource.PHONE_BT_WIFI
                remoteGps.viaWifi -> GpsActiveSource.PHONE_WIFI
                else -> GpsActiveSource.PHONE_BLUETOOTH
            }
            mapsStateFlow.update {
                it.copy(
                    hasLocationPermission = true,
                    latitude = remoteGps.latitude,
                    longitude = remoteGps.longitude,
                    gpsSource = src,
                    speedKmh = remoteGps.speedKmh,
                    accuracyMeters = remoteGps.accuracyMeters,
                    isFollowingGps = true,
                    refreshNonce = it.refreshNonce + 1
                )
            }
            maybeAutoRefreshActiveRoute(remoteGps.latitude, remoteGps.longitude)
            if (gpsMode == GpsSourceMode.PHONE_ONLY) return
        }

        val permitted = locationRepository.hasLocationPermission()
        val lastKnown = if (permitted) locationRepository.readBestLastKnownLocation() else null
        mapsStateFlow.update {
            it.copy(
                hasLocationPermission = permitted || remoteGps != null,
                latitude = lastKnown?.first ?: it.latitude,
                longitude = lastKnown?.second ?: it.longitude,
                gpsSource = if (lastKnown != null && it.gpsSource == GpsActiveSource.NONE) GpsActiveSource.CAR_LOCAL else it.gpsSource,
                isFollowingGps = true,
                refreshNonce = it.refreshNonce + 1
            )
        }
        if (lastKnown != null) {
            maybeAutoRefreshActiveRoute(lastKnown.first, lastKnown.second)
        }
        if (permitted && gpsMode != GpsSourceMode.PHONE_ONLY) {
            locationRepository.requestSingleLocationUpdate { lat, lng ->
                if (!shouldIgnoreLocalCarGps()) {
                    mapsStateFlow.update {
                        it.copy(
                            hasLocationPermission = true,
                            latitude = lat,
                            longitude = lng,
                            gpsSource = GpsActiveSource.CAR_LOCAL
                        )
                    }
                    maybeAutoRefreshActiveRoute(lat, lng)
                }
            }
        }
    }

    fun openExternalNavigation() {
        val current = mapsStateFlow.value
        val targetLat = current.destinationLat ?: current.latitude
        val targetLng = current.destinationLng ?: current.longitude
        if (!locationRepository.openExternalNavigation(current.searchQuery, targetLat, targetLng)) {
            statusMessageFlow.value = "Mapas"
        }
    }

    private fun shouldIgnoreLocalCarGps(): Boolean {
        val settings = _uiState.value.settings
        if (settings.companionRole == CompanionDeviceRole.CAR_RECEIVER) {
            if (settings.gpsSourceMode == GpsSourceMode.PHONE_ONLY) return true
            if (settings.gpsSourceMode == GpsSourceMode.PHONE_PRIORITY &&
                lastRemoteGpsElapsedMs > 0L &&
                (SystemClock.elapsedRealtime() - lastRemoteGpsElapsedMs) < 15_000L
            ) {
                return true
            }
        }
        return false
    }

    fun startGpsSpeedTracking() {
        val permitted = locationRepository.hasLocationPermission()
        odometerStateFlow.update { it.copy(hasLocationPermission = permitted || lastRemoteGpsElapsedMs > 0L) }
        if (!permitted) return

        locationRepository.startSpeedTracking { sample ->
            if (_uiState.value.settings.companionRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                companionBridgeRepository.sendGpsSample(sample)
                cloudLinkController.publishGpsIfNeeded(sample)
            }

            if (shouldIgnoreLocalCarGps()) {
                return@startSpeedTracking
            }

            pendingOdometerMeters += sample.deltaDistanceMeters
            if (pendingOdometerMeters >= 25.0) {
                val wholeMeters = pendingOdometerMeters.toLong()
                pendingOdometerMeters -= wholeMeters
                viewModelScope.launch {
                    preferences.addOdometerMeters(wholeMeters)
                }
            }

            odometerStateFlow.update { current ->
                current.copy(
                    hasLocationPermission = true,
                    hasGpsFix = true,
                    gpsSource = GpsActiveSource.CAR_LOCAL,
                    speedKmh = sample.speedKmh,
                    maxSpeedKmh = maxOf(current.maxSpeedKmh, sample.speedKmh),
                    tripDistanceKm = current.tripDistanceKm + (sample.deltaDistanceMeters / 1000.0),
                    accuracyMeters = sample.accuracyMeters
                )
            }

            mapsStateFlow.update { current ->
                current.copy(
                    hasLocationPermission = true,
                    latitude = sample.latitude,
                    longitude = sample.longitude,
                    gpsSource = GpsActiveSource.CAR_LOCAL,
                    speedKmh = sample.speedKmh,
                    bearingDegrees = sample.bearingDegrees ?: current.bearingDegrees,
                    accuracyMeters = sample.accuracyMeters
                )
            }
            maybeAutoRefreshActiveRoute(sample.latitude, sample.longitude)
        }
    }

    fun stopGpsSpeedTracking() {
        locationRepository.stopSpeedTracking()
        if (pendingOdometerMeters >= 1.0) {
            val wholeMeters = pendingOdometerMeters.toLong()
            pendingOdometerMeters -= wholeMeters
            viewModelScope.launch {
                preferences.addOdometerMeters(wholeMeters)
            }
        }
    }

    fun resetTripOdometer() {
        odometerStateFlow.update {
            it.copy(
                tripDistanceKm = 0.0,
                maxSpeedKmh = it.speedKmh
            )
        }
    }

    fun saveOdometerCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        viewModelScope.launch(NonCancellable) {
            preferences.setOdometerCardLayout(widthFraction, heightFraction, posXFraction, posYFraction)
        }
    }

    fun resetOdometerCardLayout() {
        viewModelScope.launch(NonCancellable) {
            preferences.resetOdometerCardLayout()
        }
    }

    fun toggleEqualizerEnabled() {
        val nextEnabled = !equalizerRepository.eqState.value.isEnabled
        equalizerRepository.setEnabled(nextEnabled)
        persistEqualizerConfig()
    }

    fun selectEqualizerPreset(preset: EqualizerPreset) {
        equalizerRepository.selectPreset(preset)
        persistEqualizerConfig()
    }

    fun cycleEqualizerPreset() {
        equalizerRepository.cyclePreset()
        persistEqualizerConfig()
    }

    fun setEqualizerBandLevel(bandIndex: Int, levelMb: Int, persist: Boolean = false) {
        equalizerRepository.setBandLevel(bandIndex, levelMb)
        if (persist) {
            persistEqualizerConfig()
        }
    }

    fun setEqualizerBassBoost(percent: Int, persist: Boolean = false) {
        equalizerRepository.setBassBoostPercent(percent)
        if (persist) {
            persistEqualizerConfig()
        }
    }

    fun resetEqualizerFlat() {
        equalizerRepository.resetFlat()
        persistEqualizerConfig()
    }

    fun persistEqualizerConfig() {
        val eq = equalizerRepository.eqState.value
        viewModelScope.launch {
            preferences.setEqualizerAudioConfig(
                enabled = eq.isEnabled,
                presetId = eq.presetId,
                bandLevelsMb = eq.bandLevelsMb,
                bassBoostPercent = eq.bassBoostPercent
            )
        }
    }

    fun saveEqualizerCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        viewModelScope.launch(NonCancellable) {
            preferences.setEqualizerCardLayout(widthFraction, heightFraction, posXFraction, posYFraction)
        }
    }

    fun resetEqualizerCardLayout() {
        viewModelScope.launch(NonCancellable) {
            preferences.resetEqualizerCardLayout()
        }
    }

    fun saveClockCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        viewModelScope.launch(NonCancellable) {
            preferences.setClockCardLayout(widthFraction, heightFraction, posXFraction, posYFraction)
        }
    }

    fun resetClockCardLayout() {
        viewModelScope.launch(NonCancellable) {
            preferences.resetClockCardLayout()
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val maps = mapsStateFlow.value
            val lat = maps.latitude ?: 19.4326
            val lon = maps.longitude ?: -99.1332
            val cityName = if (maps.latitude != null) "Ubicación Actual" else "Ciudad de México"
            val data = WeatherRepository.fetchWeather(lat, lon, cityName)
            weatherStateFlow.value = data
        }
    }

    fun addPhotosFromPicker(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            photosStateFlow.update { it.copy(isImporting = true) }
            try {
                val existing = photosStateFlow.value.photoPaths
                val updated = photoRepository.importPhotosFromUris(
                    uris = uris,
                    existingPaths = existing,
                    protectedPaths = protectedPathsForActiveProfile()
                )
                val firstNewIdx = if (existing.isNotEmpty() && updated.size > existing.size) {
                    existing.size
                } else {
                    0
                }
                photoActiveIndexFlow.value = firstNewIdx.coerceIn(0, (updated.size - 1).coerceAtLeast(0))
                preferences.setPhotoPaths(updated)

                // If running as Phone Transmitter and linked to the car stereo, push newly added photos immediately
                if (_uiState.value.settings.companionRole == CompanionDeviceRole.PHONE_TRANSMITTER &&
                    companionBridgeRepository.bridgeState.value.isAnyLinkConnected
                ) {
                    val existingSet = existing.toSet()
                    val newlyAdded = updated.filterNot { it in existingSet }
                    newlyAdded.forEachIndexed { idx, path ->
                        val jpegBytes = photoRepository.encodePhotoForSyncJpegBytes(path) ?: return@forEachIndexed
                        val photoId = java.io.File(path).nameWithoutExtension
                        companionBridgeRepository.sendPhotoUpload(
                            id = photoId,
                            jpegBytes = jpegBytes,
                            clearFirst = false,
                            isLast = idx == newlyAdded.lastIndex
                        )
                    }
                }
            } finally {
                photosStateFlow.update { it.copy(isImporting = false) }
            }
        }
    }

    fun sendAllPhotosToCar() {
        val paths = photosStateFlow.value.photoPaths
        if (paths.isEmpty()) return
        viewModelScope.launch {
            paths.forEachIndexed { idx, path ->
                val jpegBytes = photoRepository.encodePhotoForSyncJpegBytes(path) ?: return@forEachIndexed
                val photoId = java.io.File(path).nameWithoutExtension
                companionBridgeRepository.sendPhotoUpload(
                    id = photoId,
                    jpegBytes = jpegBytes,
                    clearFirst = idx == 0,
                    isLast = idx == paths.lastIndex
                )
                delay(60L)
            }
        }
    }

    fun advancePhoto() {
        val total = photosStateFlow.value.photoPaths.size
        if (total <= 1) return
        photoActiveIndexFlow.update { current ->
            PhotoRepository.nextPhotoIndex(current, total)
        }
    }

    fun togglePhotosPaused() {
        val nextPaused = !photosStateFlow.value.isPaused
        viewModelScope.launch {
            preferences.setPhotosPaused(nextPaused)
        }
    }

    fun setPhotoIntervalSeconds(seconds: Int) {
        val clamped = PhotoRepository.clampIntervalSeconds(seconds)
        viewModelScope.launch {
            preferences.setPhotoIntervalSeconds(clamped)
        }
    }

    fun removeCurrentPhoto() {
        val paths = photosStateFlow.value.photoPaths
        if (paths.isEmpty()) return
        val idx = photoActiveIndexFlow.value.coerceIn(0, paths.size - 1)
        val pathToDelete = paths[idx]
        val remaining = paths.toMutableList().apply { removeAt(idx) }
        viewModelScope.launch {
            photoRepository.deletePhotoFile(
                path = pathToDelete,
                protectedPaths = protectedPathsForActiveProfile()
            )
            photoActiveIndexFlow.value = if (remaining.isEmpty()) 0 else idx.coerceIn(0, remaining.size - 1)
            preferences.setPhotoPaths(remaining)
        }
    }

    fun clearAllPhotos(syncRemote: Boolean = true) {
        val paths = photosStateFlow.value.photoPaths
        viewModelScope.launch {
            photoRepository.clearAllPhotos(
                paths = paths,
                protectedPaths = protectedPathsForActiveProfile()
            )
            photoActiveIndexFlow.value = 0
            preferences.setPhotoPaths(emptyList())
            if (syncRemote &&
                _uiState.value.settings.companionRole == CompanionDeviceRole.PHONE_TRANSMITTER &&
                companionBridgeRepository.bridgeState.value.isAnyLinkConnected
            ) {
                companionBridgeRepository.sendRemoteCommand(VeloLinkProtocol.ACTION_CLEAR_PHOTOS)
            }
        }
    }

    fun savePhotosCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        viewModelScope.launch(NonCancellable) {
            preferences.setPhotosCardLayout(widthFraction, heightFraction, posXFraction, posYFraction)
        }
    }

    fun resetPhotosCardLayout() {
        viewModelScope.launch(NonCancellable) {
            preferences.resetPhotosCardLayout()
        }
    }

    fun saveNotificationsCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        viewModelScope.launch(NonCancellable) {
            preferences.setNotificationsCardLayout(widthFraction, heightFraction, posXFraction, posYFraction)
        }
    }

    fun resetNotificationsCardLayout() {
        viewModelScope.launch(NonCancellable) {
            preferences.resetNotificationsCardLayout()
        }
    }

    fun launchAndroidAuto(targetPackageOverride: String? = null): Boolean {
        val state = _uiState.value
        val targetPkg = targetPackageOverride?.trim().orEmpty().ifEmpty {
            state.androidAuto.activeReceiver?.packageName.orEmpty()
        }
        if (targetPkg.isEmpty()) {
            statusMessageFlow.value = "Android Auto"
            return false
        }
        val launched = AndroidAutoRepository.launchReceiver(
            context = appContext,
            installedApps = installedAppsFlow.value,
            targetPackage = targetPkg,
            launchMode = state.androidAuto.launchMode
        )
        if (!launched) {
            val label = state.androidAuto.detectedReceivers.firstOrNull { it.packageName == targetPkg }?.label
                ?: installedAppsFlow.value.firstOrNull { it.packageName == targetPkg }?.label
                ?: "Android Auto"
            statusMessageFlow.value = label
        }
        return launched
    }

    fun setAndroidAutoPackage(packageName: String) {
        viewModelScope.launch(NonCancellable) {
            preferences.setAndroidAutoPackage(packageName)
        }
    }

    fun setAndroidAutoLaunchMode(mode: AndroidAutoLaunchMode) {
        viewModelScope.launch(NonCancellable) {
            preferences.setAndroidAutoLaunchMode(mode)
        }
    }

    fun saveAndroidAutoCardLayout(
        widthFraction: Float,
        heightFraction: Float,
        posXFraction: Float,
        posYFraction: Float
    ) {
        viewModelScope.launch(NonCancellable) {
            preferences.setAndroidAutoCardLayout(widthFraction, heightFraction, posXFraction, posYFraction)
        }
    }

    fun resetAndroidAutoCardLayout() {
        viewModelScope.launch(NonCancellable) {
            preferences.resetAndroidAutoCardLayout()
        }
    }

    fun openChatApp(chatApp: ChatAppType): Boolean {
        val candidatePkgs = when (chatApp) {
            ChatAppType.WHATSAPP -> listOf("com.whatsapp", "com.whatsapp.w4b")
            ChatAppType.MESSENGER -> listOf("com.facebook.orca", "com.facebook.mlite")
            ChatAppType.FACEBOOK -> listOf("com.facebook.katana")
            ChatAppType.FACEBOOK_LITE -> listOf("com.facebook.lite")
        }
        val installed = installedAppsFlow.value.firstOrNull { it.packageName in candidatePkgs }
        if (installed != null) {
            return launchApp(installed)
        }
        for (pkg in candidatePkgs) {
            val intent = runCatching {
                appContext.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }.getOrNull()
            if (intent != null && runCatching { appContext.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return false
    }

    fun setCardVisible(card: com.example.ui.DashboardCard, visible: Boolean) {
        viewModelScope.launch {
            preferences.setCardVisible(card, visible)
        }
    }

    fun setOdometerDisplayMode(mode: OdometerDisplayMode) {
        viewModelScope.launch {
            preferences.setOdometerDisplayMode(mode)
        }
    }

    fun setOdometerBackgroundStyle(style: OdometerBackgroundStyle) {
        viewModelScope.launch {
            preferences.setOdometerBackgroundStyle(style)
        }
    }

    fun resetAllCardsAndLayouts() {
        viewModelScope.launch {
            preferences.resetAllCardsAndLayouts()
        }
    }

    fun setCompanionRole(role: CompanionDeviceRole) {
        val sameRole = _uiState.value.settings.companionRole == role
        viewModelScope.launch {
            preferences.setCompanionRole(role)
            if (sameRole && role != CompanionDeviceRole.OFF) {
                companionBridgeRepository.retryTransports(forceRestart = true)
            }
        }
    }

    fun setCompanionWifiHost(host: String) {
        val trimmed = host.trim()
        val sameHost = _uiState.value.settings.companionWifiHost.trim() == trimmed
        viewModelScope.launch {
            preferences.setCompanionWifiHost(trimmed)
            if (sameHost) {
                companionBridgeRepository.retryTransports(forceRestart = true)
            }
        }
    }

    fun setCompanionBtAddress(address: String) {
        val trimmed = address.trim()
        val sameAddr = _uiState.value.settings.companionBtAddress.trim() == trimmed
        viewModelScope.launch {
            preferences.setCompanionBtAddress(trimmed)
            if (sameAddr) {
                companionBridgeRepository.retryTransports(forceRestart = true)
            }
        }
    }

    fun setGpsSourceMode(mode: GpsSourceMode) {
        viewModelScope.launch {
            preferences.setGpsSourceMode(mode)
        }
    }

    fun connectToPeerHotspot(ssid: String, passphrase: String) {
        val cleanSsid = ssid.trim()
        val cleanPass = passphrase
        viewModelScope.launch(Dispatchers.IO) {
            if (cleanSsid.isNotBlank()) {
                preferences.setCompanionHotspotSsid(cleanSsid)
            }
            if (cleanPass.isEmpty() || cleanPass.length >= 8) {
                localCredentialVault.saveHotspotPassphrase(cleanPass)
                _savedHotspotPassphrase.value = cleanPass
            }
            companionBridgeRepository.connectToPeerHotspot(cleanSsid, cleanPass)
        }
    }

    fun disconnectPeerHotspot() {
        companionBridgeRepository.disconnectPeerHotspot()
    }

    fun refreshCompanionBridge() {
        companionBridgeRepository.retryTransports(forceRestart = false)
        cloudLinkController.refreshNow()
    }

    fun retryCompanionBridge() {
        companionBridgeRepository.retryTransports(forceRestart = true)
        cloudLinkController.refreshNow()
    }

    fun onGoogleAuthSuccess() {
        cloudLinkController.onAuthCompleted()
    }

    suspend fun prepareCloudSignOut() {
        cloudLinkController.prepareSignOut()
    }

    fun onGoogleSignOutComplete() {
        companionBridgeRepository.setCloudConnected(false)
    }

    fun regenerateCloudPin() {
        cloudLinkController.regeneratePin()
    }

    fun joinCloudPin(pin: String) {
        cloudLinkController.joinPin(pin)
    }

    fun checkForAppUpdates(silent: Boolean = false, repoSlugOverride: String? = null) {
        if (appUpdateJob?.isActive == true) return
        val rawRepo = repoSlugOverride?.takeIf { it.isNotBlank() } ?: _uiState.value.settings.updateRepoSlug
        val repoSlug = AppUpdateRepository.normalizeRepoSlug(rawRepo)
        appUpdateJob = viewModelScope.launch {
            if (repoSlug != _uiState.value.settings.updateRepoSlug) {
                preferences.setUpdateRepoSlug(repoSlug)
            }
            if (!silent) {
                _appUpdateState.value = AppUpdateCheckState.Checking
            }
            val result = AppUpdateRepository.checkForUpdate(
                repoSlug = repoSlug,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            _appUpdateState.value = result
            if (result is AppUpdateCheckState.UpdateAvailable) {
                _showUpdateDialog.value = true
            }
        }
    }

    fun showAvailableUpdateDialog() {
        if (_appUpdateState.value is AppUpdateCheckState.UpdateAvailable) {
            _showUpdateDialog.value = true
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun openUpdateDownload(context: Context, repoSlugOverride: String? = null) {
        val rawRepo = repoSlugOverride?.takeIf { it.isNotBlank() } ?: _uiState.value.settings.updateRepoSlug
        val repoSlug = AppUpdateRepository.normalizeRepoSlug(rawRepo)
        if (repoSlug != _uiState.value.settings.updateRepoSlug) {
            viewModelScope.launch {
                preferences.setUpdateRepoSlug(repoSlug)
            }
        }
        val state = _appUpdateState.value
        val url = if (state is AppUpdateCheckState.UpdateAvailable && repoSlugOverride == null) {
            state.info.downloadUrl
        } else if (state is AppUpdateCheckState.UpdateAvailable && repoSlug == _uiState.value.settings.updateRepoSlug) {
            state.info.downloadUrl
        } else {
            AppUpdateRepository.fallbackApkUrl(repoSlug)
        }
        AppUpdateRepository.openExternalUrl(context, url)
        _showUpdateDialog.value = false
    }

    fun openReleasesPage(context: Context, repoSlugOverride: String? = null) {
        val rawRepo = repoSlugOverride?.takeIf { it.isNotBlank() } ?: _uiState.value.settings.updateRepoSlug
        val repoSlug = AppUpdateRepository.normalizeRepoSlug(rawRepo)
        if (repoSlug != _uiState.value.settings.updateRepoSlug) {
            viewModelScope.launch {
                preferences.setUpdateRepoSlug(repoSlug)
            }
        }
        val url = AppUpdateRepository.releasesPageUrl(repoSlug)
        AppUpdateRepository.openExternalUrl(context, url)
    }

    fun setUpdateRepoSlug(slug: String) {
        viewModelScope.launch {
            preferences.setUpdateRepoSlug(slug)
        }
    }

    private fun protectedPathsForActiveProfile(): Set<String> {
        val state = _driverProfilesState.value
        val activeId = state.activeProfile?.id ?: return emptySet()
        return state.referencedMediaPaths(excludeProfileId = activeId)
    }

    private fun scheduleSaveActiveProfile(settings: LauncherSettingsState) {
        profileSaveJob?.cancel()
        profileSaveJob = viewModelScope.launch {
            delay(400L)
            persistSettingsToActiveProfile(settings)
        }
    }

    private suspend fun persistSettingsToActiveProfile(settings: LauncherSettingsState) {
        val current = _driverProfilesState.value
        val active = current.activeProfile ?: return
        val newSnapshot = DriverProfileRepository.extractSnapshot(settings)
        if (active.snapshot == newSnapshot) return
        val updatedProfile = active.copy(
            snapshot = newSnapshot,
            updatedAtMs = System.currentTimeMillis()
        )
        val updatedState = current.copy(
            profiles = current.profiles.map { if (it.id == active.id) updatedProfile else it }
        )
        _driverProfilesState.value = updatedState
        driverProfileRepository.save(updatedState)
    }

    private suspend fun applyProfileSnapshotToDevice(snapshot: DriverProfileSnapshot) {
        isSwitchingProfile = true
        profileSaveJob?.cancel()
        try {
            liveCardOpacityOverrideFlow.value = null
            photoActiveIndexFlow.value = 0
            preferences.applyProfileSnapshot(snapshot)

            val currentEq = equalizerRepository.eqState.value
            val restoredBands = if (snapshot.eqBandLevelsRaw.isNotBlank()) {
                CarEqualizerRepository.deserializeBandLevels(
                    raw = snapshot.eqBandLevelsRaw,
                    expectedCount = currentEq.bandCenterFreqsHz.size,
                    minMb = currentEq.minLevelMb,
                    maxMb = currentEq.maxLevelMb
                )
            } else {
                CarEqualizerRepository.computePresetBands(
                    preset = EqualizerPreset.fromId(snapshot.eqPresetId),
                    bandFreqsHz = currentEq.bandCenterFreqsHz,
                    minMb = currentEq.minLevelMb,
                    maxMb = currentEq.maxLevelMb
                )
            }
            equalizerRepository.applyConfig(
                enabled = snapshot.eqEnabled,
                presetId = snapshot.eqPresetId,
                bandLevelsMb = restoredBands,
                bassBoostPercent = snapshot.eqBassBoostPercent
            )
            delay(150L)
        } finally {
            isSwitchingProfile = false
        }
        if (_uiState.value.settings.companionRole == CompanionDeviceRole.CAR_RECEIVER &&
            companionBridgeRepository.bridgeState.value.isAnyLinkConnected
        ) {
            sendCurrentSettingsToPhone()
        }
    }

    fun switchDriverProfile(profileId: String) {
        viewModelScope.launch {
            if (!profilesInitialized) return@launch
            val current = _driverProfilesState.value
            if (current.activeProfile?.id == profileId) return@launch
            val target = current.profiles.firstOrNull { it.id == profileId } ?: return@launch

            persistSettingsToActiveProfile(preferences.getSnapshot())
            val latest = _driverProfilesState.value
            val freshTarget = latest.profiles.firstOrNull { it.id == profileId } ?: target
            val nextState = latest.copy(activeProfileId = freshTarget.id)
            _driverProfilesState.value = nextState
            driverProfileRepository.save(nextState)

            applyProfileSnapshotToDevice(freshTarget.snapshot)
            statusMessageFlow.value = "Perfil activo: ${freshTarget.name}"
        }
    }

    fun createDriverProfile(
        name: String,
        avatarColorHex: Long,
        copyCurrentSettings: Boolean
    ) {
        viewModelScope.launch {
            if (!profilesInitialized) return@launch
            val currentSettings = preferences.getSnapshot()
            persistSettingsToActiveProfile(currentSettings)
            val latest = _driverProfilesState.value
            if (latest.profiles.size >= DriverProfileRepository.MAX_PROFILES) {
                statusMessageFlow.value = "Máximo de ${DriverProfileRepository.MAX_PROFILES} usuarios alcanzado."
                return@launch
            }
            val cleanName = DriverProfileRepository.sanitizeProfileName(name)
            val snapshot = if (copyCurrentSettings) {
                DriverProfileRepository.extractSnapshot(currentSettings)
            } else {
                DriverProfileSnapshot()
            }
            val newProfile = DriverProfile(
                id = DriverProfileRepository.generateProfileId(),
                name = cleanName,
                avatarColorHex = avatarColorHex,
                snapshot = snapshot,
                updatedAtMs = System.currentTimeMillis()
            )
            val nextState = latest.copy(
                profiles = latest.profiles + newProfile,
                activeProfileId = newProfile.id
            )
            _driverProfilesState.value = nextState
            driverProfileRepository.save(nextState)

            if (!copyCurrentSettings) {
                applyProfileSnapshotToDevice(snapshot)
            }
            statusMessageFlow.value = "Usuario creado: $cleanName"
        }
    }

    fun updateDriverProfile(profileId: String, newName: String, avatarColorHex: Long) {
        viewModelScope.launch {
            val current = _driverProfilesState.value
            val cleanName = DriverProfileRepository.sanitizeProfileName(newName)
            val nextState = current.copy(
                profiles = current.profiles.map {
                    if (it.id == profileId) {
                        it.copy(
                            name = cleanName,
                            avatarColorHex = avatarColorHex,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    } else {
                        it
                    }
                }
            )
            _driverProfilesState.value = nextState
            driverProfileRepository.save(nextState)
        }
    }

    fun deleteDriverProfile(profileId: String) {
        viewModelScope.launch {
            val current = _driverProfilesState.value
            if (current.profiles.size <= 1) {
                statusMessageFlow.value = "Debe existir al menos un usuario."
                return@launch
            }
            val target = current.profiles.firstOrNull { it.id == profileId } ?: return@launch
            val remaining = current.profiles.filterNot { it.id == profileId }
            val wasActive = current.activeProfile?.id == profileId
            val nextActive = if (wasActive) remaining.first() else (remaining.firstOrNull { it.id == current.activeProfileId } ?: remaining.first())
            val nextState = DriverProfilesState(
                profiles = remaining,
                activeProfileId = nextActive.id
            )
            _driverProfilesState.value = nextState
            driverProfileRepository.save(nextState)

            // Delete media files that belonged exclusively to the deleted profile
            val stillReferenced = nextState.referencedMediaPaths()
            target.snapshot.referencedMediaPaths().forEach { path ->
                if (path !in stillReferenced) {
                    if (path == target.snapshot.customWallpaperPath) {
                        photoRepository.clearWallpaper(path, stillReferenced)
                    } else {
                        photoRepository.deletePhotoFile(path, stillReferenced)
                    }
                }
            }

            if (wasActive) {
                applyProfileSnapshotToDevice(nextActive.snapshot)
            }
            statusMessageFlow.value = "Usuario eliminado: ${target.name}"
        }
    }

    private fun applyIncomingSetting(key: String, value: String) {
        val boolVal = value.equals("true", ignoreCase = true) || value == "1"
        viewModelScope.launch {
            when (key) {
                VeloLinkProtocol.KEY_THEME_MODE ->
                    preferences.setThemeMode(LauncherThemeMode.fromKey(value))
                VeloLinkProtocol.KEY_ACCENT_STYLE ->
                    preferences.setAccentStyle(LauncherAccentStyle.fromKey(value))
                VeloLinkProtocol.KEY_BACKGROUND_STYLE ->
                    preferences.setBackgroundStyle(LauncherBackgroundStyle.fromKey(value))
                VeloLinkProtocol.KEY_VISUALIZER_STYLE ->
                    preferences.setMusicVisualizerStyle(MusicVisualizerStyle.fromKey(value))
                VeloLinkProtocol.KEY_CARD_OPACITY -> {
                    val opacity = value.toFloatOrNull() ?: return@launch
                    liveCardOpacityOverrideFlow.value = null
                    preferences.setCardOpacity(opacity)
                }
                VeloLinkProtocol.KEY_UI_SCALE -> {
                    val scale = value.toFloatOrNull() ?: return@launch
                    preferences.setUiScale(scale)
                }
                VeloLinkProtocol.KEY_ODOMETER_MODE ->
                    preferences.setOdometerDisplayMode(OdometerDisplayMode.fromKey(value))
                VeloLinkProtocol.KEY_ODOMETER_BG ->
                    preferences.setOdometerBackgroundStyle(OdometerBackgroundStyle.fromKey(value))
                VeloLinkProtocol.KEY_USE_24H_CLOCK ->
                    preferences.setUse24HourClock(boolVal)
                VeloLinkProtocol.KEY_SHOW_ICONS ->
                    preferences.setShowIcons(boolVal)
                VeloLinkProtocol.KEY_AUTO_LAUNCH_SINGLE ->
                    preferences.setAutoLaunchSingleMatch(boolVal)
                VeloLinkProtocol.KEY_START_ON_BOOT ->
                    setStartOnBoot(boolVal)
                VeloLinkProtocol.KEY_GPS_SOURCE_MODE ->
                    preferences.setGpsSourceMode(GpsSourceMode.fromKey(value))
                VeloLinkProtocol.KEY_AA_LAUNCH_MODE ->
                    preferences.setAndroidAutoLaunchMode(AndroidAutoLaunchMode.fromKey(value))
                VeloLinkProtocol.KEY_AA_PACKAGE ->
                    preferences.setAndroidAutoPackage(value)
                VeloLinkProtocol.KEY_SHOW_PLAYER ->
                    preferences.setCardVisible(com.example.ui.DashboardCard.PLAYER, boolVal)
                VeloLinkProtocol.KEY_SHOW_MAPS ->
                    preferences.setCardVisible(com.example.ui.DashboardCard.MAPS, boolVal)
                VeloLinkProtocol.KEY_SHOW_ANDROID_AUTO ->
                    preferences.setCardVisible(com.example.ui.DashboardCard.ANDROID_AUTO, boolVal)
                VeloLinkProtocol.KEY_SHOW_ODOMETER ->
                    preferences.setCardVisible(com.example.ui.DashboardCard.ODOMETER, boolVal)
                VeloLinkProtocol.KEY_SHOW_NOTIFICATIONS ->
                    preferences.setCardVisible(com.example.ui.DashboardCard.NOTIFICATIONS, boolVal)
                VeloLinkProtocol.KEY_SHOW_EQUALIZER ->
                    preferences.setCardVisible(com.example.ui.DashboardCard.EQUALIZER, boolVal)
                VeloLinkProtocol.KEY_SHOW_CLOCK ->
                    preferences.setCardVisible(com.example.ui.DashboardCard.CLOCK, boolVal)
                VeloLinkProtocol.KEY_SHOW_PHOTOS ->
                    preferences.setCardVisible(com.example.ui.DashboardCard.PHOTOS, boolVal)
                VeloLinkProtocol.KEY_PHOTO_INTERVAL -> {
                    val secs = value.toIntOrNull() ?: return@launch
                    preferences.setPhotoIntervalSeconds(secs)
                }
                VeloLinkProtocol.KEY_PHOTOS_PAUSED ->
                    preferences.setPhotosPaused(boolVal)
                VeloLinkProtocol.KEY_EQ_ENABLED -> {
                    equalizerRepository.setEnabled(boolVal)
                    persistEqualizerConfig()
                }
                VeloLinkProtocol.KEY_EQ_PRESET -> {
                    equalizerRepository.selectPreset(EqualizerPreset.fromId(value))
                    persistEqualizerConfig()
                }
                VeloLinkProtocol.KEY_EQ_BASS_BOOST -> {
                    val boost = value.toIntOrNull() ?: return@launch
                    equalizerRepository.setBassBoostPercent(boost.coerceIn(0, 100))
                    persistEqualizerConfig()
                }
            }
        }
    }

    private fun sendCurrentSettingsToPhone() {
        val s = _uiState.value.settings
        val eq = equalizerRepository.eqState.value
        val pairs = listOf(
            VeloLinkProtocol.KEY_THEME_MODE to s.themeMode.storageKey,
            VeloLinkProtocol.KEY_ACCENT_STYLE to s.accentStyle.storageKey,
            VeloLinkProtocol.KEY_BACKGROUND_STYLE to s.backgroundStyle.storageKey,
            VeloLinkProtocol.KEY_VISUALIZER_STYLE to s.musicVisualizerStyle.storageKey,
            VeloLinkProtocol.KEY_CARD_OPACITY to String.format(Locale.US, "%.2f", s.cardOpacity),
            VeloLinkProtocol.KEY_UI_SCALE to String.format(Locale.US, "%.2f", s.uiScale),
            VeloLinkProtocol.KEY_ODOMETER_MODE to s.odometerDisplayMode.storageKey,
            VeloLinkProtocol.KEY_ODOMETER_BG to s.odometerBackgroundStyle.storageKey,
            VeloLinkProtocol.KEY_USE_24H_CLOCK to s.use24HourClock.toString(),
            VeloLinkProtocol.KEY_SHOW_ICONS to s.showIcons.toString(),
            VeloLinkProtocol.KEY_AUTO_LAUNCH_SINGLE to s.autoLaunchSingleMatch.toString(),
            VeloLinkProtocol.KEY_START_ON_BOOT to s.startOnBoot.toString(),
            VeloLinkProtocol.KEY_GPS_SOURCE_MODE to s.gpsSourceMode.key,
            VeloLinkProtocol.KEY_AA_LAUNCH_MODE to s.androidAutoLaunchMode.key,
            VeloLinkProtocol.KEY_AA_PACKAGE to s.androidAutoPackage,
            VeloLinkProtocol.KEY_SHOW_PLAYER to s.showPlayerCard.toString(),
            VeloLinkProtocol.KEY_SHOW_MAPS to s.showMapsCard.toString(),
            VeloLinkProtocol.KEY_SHOW_ANDROID_AUTO to s.showAndroidAutoCard.toString(),
            VeloLinkProtocol.KEY_SHOW_ODOMETER to s.showOdometerCard.toString(),
            VeloLinkProtocol.KEY_SHOW_NOTIFICATIONS to s.showNotificationsCard.toString(),
            VeloLinkProtocol.KEY_SHOW_EQUALIZER to s.showEqualizerCard.toString(),
            VeloLinkProtocol.KEY_SHOW_CLOCK to s.showClockCard.toString(),
            VeloLinkProtocol.KEY_SHOW_PHOTOS to s.showPhotosCard.toString(),
            VeloLinkProtocol.KEY_PHOTO_INTERVAL to s.photoIntervalSeconds.toString(),
            VeloLinkProtocol.KEY_PHOTOS_PAUSED to s.photosPaused.toString(),
            VeloLinkProtocol.KEY_EQ_ENABLED to eq.isEnabled.toString(),
            VeloLinkProtocol.KEY_EQ_PRESET to eq.presetId,
            VeloLinkProtocol.KEY_EQ_BASS_BOOST to eq.bassBoostPercent.toString()
        )
        companionBridgeRepository.sendSettingsBatch(pairs)
    }

    fun dismissChatBanner() {
        VeloNotificationBridge.dismissBanner()
    }

    fun clearChatNotifications() {
        VeloNotificationBridge.clearAll()
    }

    fun onTrimMemory(level: Int) {
        repository.trimMemory(level)
        lyricsRepository.trimMemory(level)
        lyricsTranslationRepository.trimMemory(level)
        mediaRepository.trimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
        ) {
            photoRepository.trimMemory()
        }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            companionBridgeRepository.clearRemoteMediaArtCache()
        }
        refreshSystemTelemetry()
    }

    private fun mergeMediaStates(
        local: MediaPlayerUiState,
        remote: RemoteMediaSnapshot?,
        bridge: CompanionBridgeUiState
    ): MediaPlayerUiState {
        if (remote != null && (!remote.title.isNullOrBlank() || (bridge.isAnyLinkConnected && local.trackTitle.isNullOrBlank()))) {
            val src = when {
                remote.viaBluetooth && remote.viaWifi -> MediaTransportSource.BT_AND_WIFI
                remote.viaWifi -> MediaTransportSource.WIFI_LINK
                remote.viaBluetooth -> MediaTransportSource.BLUETOOTH_LINK
                else -> local.transportSource
            }
            val sameTrackAsLocal = !remote.title.isNullOrBlank() &&
                remote.title == local.trackTitle
            return MediaPlayerUiState(
                hasNotificationAccess = true,
                bluetoothDeviceName = bridge.connectedPeerName ?: local.bluetoothDeviceName,
                isBluetoothConnected = local.isBluetoothConnected || bridge.isBluetoothConnected,
                isWifiBridgeConnected = bridge.isWifiConnected,
                transportSource = src,
                sourcePackage = "velo.companion",
                sourceAppLabel = remote.sourceApp ?: bridge.connectedPeerName ?: "Teléfono",
                trackTitle = remote.title ?: local.trackTitle,
                trackArtist = remote.artist ?: local.trackArtist,
                trackAlbum = remote.album ?: local.trackAlbum,
                albumArt = remote.albumArt ?: if (sameTrackAsLocal) local.albumArt else null,
                isPlaying = remote.isPlaying,
                positionMs = remote.positionMs,
                lastPositionUpdateTimeMs = remote.lastUpdatedElapsedMs,
                playbackSpeed = remote.playbackSpeed,
                durationMs = remote.durationMs
            )
        }
        return local.copy(
            isBluetoothConnected = local.isBluetoothConnected || bridge.isBluetoothConnected,
            isWifiBridgeConnected = bridge.isWifiConnected,
            bluetoothDeviceName = local.bluetoothDeviceName ?: bridge.connectedPeerName
        )
    }

    private fun readInitialMapsState(): CarMapsUiState {
        val permitted = locationRepository.hasLocationPermission()
        val lastKnown = if (permitted) locationRepository.readBestLastKnownLocation() else null
        return CarMapsUiState(
            hasLocationPermission = permitted,
            latitude = lastKnown?.first,
            longitude = lastKnown?.second,
            gpsSource = if (lastKnown != null) GpsActiveSource.CAR_LOCAL else GpsActiveSource.NONE
        )
    }

    fun setStartOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setStartOnBoot(enabled)
            val componentName = ComponentName(appContext, BootReceiver::class.java)
            val newState = if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                appContext.packageManager.setComponentEnabledSetting(
                    componentName,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    private fun registerReceivers() {
        val systemFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }
        ContextCompat.registerReceiver(
            appContext,
            systemEventReceiver,
            systemFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        val packageFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            appContext,
            packageChangeReceiver,
            packageFilter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun readInitialTelemetry(): TelemetrySnapshot {
        val batteryIntent = appContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val bat = extractBatteryInfo(batteryIntent)
        return TelemetrySnapshot(
            nowMillis = System.currentTimeMillis(),
            batteryPercent = bat.percent,
            isCharging = bat.isCharging,
            batteryPluggedSource = bat.pluggedSource,
            batteryTempC = bat.temperatureC,
            isDefaultHome = repository.isDefaultLauncher(),
            memoryUsageMb = computeUsedMemoryMb(),
            audio = repository.getAudioSnapshot()
        )
    }

    private fun refreshClockAndMemory() {
        systemTelemetryFlow.update {
            it.copy(
                nowMillis = System.currentTimeMillis(),
                memoryUsageMb = computeUsedMemoryMb()
            )
        }
    }

    private fun updateBatteryFromIntent(intent: Intent) {
        val bat = extractBatteryInfo(intent)
        systemTelemetryFlow.update {
            it.copy(
                batteryPercent = bat.percent,
                isCharging = bat.isCharging,
                batteryPluggedSource = bat.pluggedSource,
                batteryTempC = bat.temperatureC
            )
        }
        companionBridgeRepository.updateLocalBatteryStatus(
            percent = bat.percent,
            isCharging = bat.isCharging,
            pluggedSource = bat.pluggedSource,
            temperatureC = bat.temperatureC
        )
        cloudLinkController.publishBatteryIfNeeded(
            percent = bat.percent,
            isCharging = bat.isCharging,
            pluggedSource = bat.pluggedSource,
            temperatureC = bat.temperatureC
        )
    }

    private fun extractBatteryInfo(intent: Intent?): LocalBatterySnapshot {
        if (intent == null) return LocalBatterySnapshot(-1, false, "none", 0f)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pluggedInt = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val pluggedSource = when {
            (pluggedInt and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "ac"
            (pluggedInt and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "usb"
            (pluggedInt and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> "wireless"
            else -> "none"
        }
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val tempC = (tempTenths / 10f).coerceIn(0f, 100f)
        return LocalBatterySnapshot(
            percent = pct,
            isCharging = charging,
            pluggedSource = pluggedSource,
            temperatureC = tempC
        )
    }

    private fun computeUsedMemoryMb(): Long {
        val runtime = Runtime.getRuntime()
        val usedBytes = runtime.totalMemory() - runtime.freeMemory()
        return (usedBytes / (1024L * 1024L)).coerceAtLeast(1L)
    }

    private fun formatClock(millis: Long, use24h: Boolean): String {
        val pattern = if (use24h) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }

    private fun formatDate(millis: Long): String {
        val raw = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(millis))
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    }

    fun openVoiceAssistant(autoStartListening: Boolean = false) {
        val hasMic = VoicePermissionHelper.hasMicPermission(appContext)
        _voiceState.update {
            it.copy(
                isOpen = true,
                hasMicPermission = hasMic,
                errorMessage = null
            )
        }
        if (autoStartListening && hasMic) {
            voiceSpeechManager.startListening()
        }
    }

    fun closeVoiceAssistant() {
        voiceSpeechManager.stopListening()
        voiceSpeechManager.stopSpeaking()
        _voiceState.update { it.copy(isOpen = false, isListening = false, rmsDb = 0f) }
    }

    fun onVoiceForegroundChanged(isForeground: Boolean) {
        if (isForeground) {
            val hasMic = VoicePermissionHelper.hasMicPermission(appContext)
            _voiceState.update { it.copy(hasMicPermission = hasMic) }
            voiceSpeechManager.configureWakeWord(
                name = _voiceState.value.assistantName,
                enabled = _voiceState.value.wakeWordEnabled,
                hasMicPermission = hasMic
            )
            offlineSpanishPackManager.updateTtsAvailability(voiceSpeechManager.getTtsEngine())
        }
        voiceSpeechManager.setForegroundActive(isForeground)
    }

    fun checkSpanishVoicePacks() {
        offlineSpanishPackManager.checkSpanishPacks(voiceSpeechManager.getTtsEngine())
    }

    fun downloadSpanishSttPack() {
        offlineSpanishPackManager.downloadSpanishSttPack()
    }

    fun installSpanishTtsPack() {
        offlineSpanishPackManager.installSpanishTtsData()
    }

    fun openVoiceInputSettings() {
        offlineSpanishPackManager.openVoiceInputSettings()
    }

    fun setAssistantName(name: String) {
        val clean = WakeWordMatcher.sanitizeName(name)
        viewModelScope.launch {
            preferences.setAssistantName(clean)
        }
    }

    fun setAssistantWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAssistantWakeWordEnabled(enabled)
        }
    }

    fun setAssistantOfflineOnly(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAssistantOfflineOnly(enabled)
        }
    }

    private fun handleWakeWordTriggered(command: String) {
        if (command.isNotBlank()) {
            submitVoiceCommand(command)
            return
        }
        openVoiceAssistant(autoStartListening = false)
        val hasMic = VoicePermissionHelper.hasMicPermission(appContext)
        if (!hasMic) return
        if (_voiceState.value.ttsEnabled) {
            voiceSpeechManager.speak("¿Dime?") {
                voiceSpeechManager.startListening()
            }
        } else {
            voiceSpeechManager.startListening()
        }
    }

    fun updateVoiceMicPermission(granted: Boolean) {
        _voiceState.update {
            it.copy(
                hasMicPermission = granted,
                errorMessage = if (granted) null else it.errorMessage
            )
        }
        voiceSpeechManager.configureWakeWord(
            name = _voiceState.value.assistantName,
            enabled = _voiceState.value.wakeWordEnabled,
            hasMicPermission = granted
        )
    }

    fun startVoiceListening() {
        val hasMic = VoicePermissionHelper.hasMicPermission(appContext)
        _voiceState.update { it.copy(hasMicPermission = hasMic, errorMessage = null) }
        if (!hasMic) {
            return
        }
        voiceSpeechManager.clearError()
        voiceSpeechManager.startListening()
    }

    fun stopVoiceListening() {
        voiceSpeechManager.stopListening()
    }

    fun toggleVoiceTts() {
        val next = !_voiceState.value.ttsEnabled
        if (!next) {
            voiceSpeechManager.stopSpeaking()
        }
        _voiceState.update { it.copy(ttsEnabled = next) }
    }

    fun clearVoiceConversation() {
        voiceAssistantRepository.clearHistory()
        voiceSpeechManager.stopSpeaking()
        _voiceState.update { it.copy(history = emptyList(), errorMessage = null) }
    }

    fun clearVoiceError() {
        voiceSpeechManager.clearError()
        _voiceState.update { it.copy(errorMessage = null) }
    }

    fun submitVoiceCommand(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        voiceSpeechManager.stopListening()
        voiceSpeechManager.stopSpeaking()
        voiceSpeechManager.setThinking(true)
        voiceJob?.cancel()
        voiceJob = viewModelScope.launch {
            _voiceState.update {
                it.copy(
                    isOpen = true,
                    isThinking = true,
                    partialTranscript = "",
                    errorMessage = null
                )
            }
            val currentSnapshot = _uiState.value
            val forceOffline = _voiceState.value.offlineOnly
            val hasInternet = LocalVoiceCommandParser.isInternetAvailable(appContext)

            if (forceOffline || !hasInternet) {
                val localPlan = LocalVoiceCommandParser.parse(trimmed, currentSnapshot)
                voiceSpeechManager.setThinking(false)
                if (localPlan != null) {
                    applyVoicePlan(trimmed, localPlan, isLocalOffline = true)
                } else {
                    val msg = if (forceOffline) {
                        "Modo local activo: solo puedo ejecutar órdenes del estéreo y consultas del tablero sin internet."
                    } else {
                        "Sin conexión a internet. Puedo ejecutar órdenes directas como cambiar color, música, volumen, mapas o ecualizador."
                    }
                    appendVoiceError(trimmed, msg)
                }
                return@launch
            }

            try {
                if (ensureFirebaseInitialized(appContext) == null) {
                    voiceSpeechManager.setThinking(false)
                    val localFallback = LocalVoiceCommandParser.parse(trimmed, _uiState.value)
                    if (localFallback != null) {
                        applyVoicePlan(trimmed, localFallback, isLocalOffline = true)
                    } else {
                        appendVoiceError(
                            trimmed,
                            "Firebase no está inicializado en esta instalación."
                        )
                    }
                    return@launch
                }
                val contextSnapshot = VoiceCommandContextBuilder.build(currentSnapshot)
                val plan = voiceAssistantRepository.interpretCommand(
                    userText = trimmed,
                    dashboardContext = contextSnapshot,
                    assistantName = _voiceState.value.assistantName
                )
                voiceSpeechManager.setThinking(false)
                applyVoicePlan(trimmed, plan, isLocalOffline = false)
            } catch (e: TimeoutCancellationException) {
                voiceSpeechManager.setThinking(false)
                val localFallback = LocalVoiceCommandParser.parse(trimmed, _uiState.value)
                if (localFallback != null) {
                    applyVoicePlan(trimmed, localFallback, isLocalOffline = true)
                } else {
                    Log.e("VeloVoiceAI", "Voice command timed out", e)
                    appendVoiceError(trimmed, "El asistente tardó demasiado en responder. Intenta de nuevo.")
                }
            } catch (e: CancellationException) {
                voiceSpeechManager.setThinking(false)
                throw e
            } catch (e: Exception) {
                voiceSpeechManager.setThinking(false)
                val localFallback = LocalVoiceCommandParser.parse(trimmed, _uiState.value)
                if (localFallback != null) {
                    Log.w("VeloVoiceAI", "Falling back to local parser after cloud error", e)
                    applyVoicePlan(trimmed, localFallback, isLocalOffline = true)
                } else {
                    Log.e("VeloVoiceAI", "Voice command failed", e)
                    val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "No se pudo conectar con el asistente IA."
                    appendVoiceError(trimmed, msg)
                }
            }
        }
    }

    private fun applyVoicePlan(
        userText: String,
        plan: VoiceAssistantPlan,
        isLocalOffline: Boolean
    ) {
        val executedLabels = plan.actions.mapNotNull { action ->
            executeVoiceAction(action)
        }
        val entry = VoiceChatEntry(
            id = ++voiceEntrySeq,
            userText = userText,
            assistantReply = plan.reply,
            executedLabels = executedLabels,
            isLocalOffline = isLocalOffline
        )
        _voiceState.update { current ->
            current.copy(
                isThinking = false,
                history = (current.history + entry).takeLast(12)
            )
        }
        if (_voiceState.value.ttsEnabled) {
            voiceSpeechManager.speak(plan.reply)
        }
    }

    private fun appendVoiceError(userText: String, errorMsg: String) {
        val entry = VoiceChatEntry(
            id = ++voiceEntrySeq,
            userText = userText,
            assistantReply = errorMsg,
            isError = true
        )
        _voiceState.update { current ->
            current.copy(
                isThinking = false,
                errorMessage = errorMsg,
                history = (current.history + entry).takeLast(12)
            )
        }
    }

    private fun executeVoiceAction(action: VoiceAction): String? {
        val label = action.summary.ifBlank { null }
        when (action.type) {
            "play_pause" -> dispatchMediaPlayPause()
            "next" -> dispatchMediaNext()
            "prev" -> dispatchMediaPrevious()
            "rewind_10" -> mediaRewind10()
            "forward_10" -> mediaForward10()
            "load_lyrics" -> loadLyricsForCurrentTrack(forceRefresh = true)
            "open_music" -> launchMusicApp()
            "volume_up" -> volumeUp()
            "volume_down" -> volumeDown()
            "toggle_mute" -> toggleMute()
            "search_maps" -> if (action.value.isNotBlank()) {
                searchOnMaps(action.value)
                _voiceNavEvents.tryEmit(VoiceNavigationEvent.GoHome)
            }
            "clear_map_route" -> clearMapRoute()
            "toggle_map_layer" -> toggleMapsLayer()
            "center_map" -> refreshMapsLocation()
            "open_navigation" -> openExternalNavigation()
            "reset_trip" -> resetTripOdometer()
            "set_odometer_mode" -> VoiceCardMapper.parseOdometerMode(action.value)?.let {
                setOdometerDisplayMode(it)
            }
            "set_odometer_bg" -> VoiceCardMapper.parseOdometerBg(action.value)?.let {
                setOdometerBackgroundStyle(it)
            }
            "set_theme" -> VoiceCardMapper.parseTheme(action.value)?.let {
                setThemeMode(it)
            }
            "set_accent" -> VoiceCardMapper.parseAccent(action.value)?.let {
                setAccentStyle(it)
            }
            "set_background" -> VoiceCardMapper.parseBackground(action.value)?.let {
                setBackgroundStyle(it)
            }
            "set_visualizer" -> VoiceCardMapper.parseVisualizer(action.value)?.let {
                setMusicVisualizerStyle(it)
            }
            "set_card_opacity" -> action.value.toFloatOrNull()?.let { pct ->
                val clamped = if (pct > 1f) (pct / 100f) else pct
                setCardOpacity(clamped.coerceIn(0f, 1f), persist = true)
            }
            "set_ui_scale" -> action.value.toFloatOrNull()?.let { pct ->
                val clamped = if (pct > 2f) (pct / 100f) else pct
                setUiScale(clamped.coerceIn(0.55f, 1.25f))
            }
            "set_clock_24h" -> setUse24HourClock(
                action.value.equals("true", ignoreCase = true) || action.value == "1"
            )
            "set_show_icons" -> setShowIcons(
                action.value.equals("true", ignoreCase = true) || action.value == "1"
            )
            "show_card" -> VoiceCardMapper.parseCard(action.value)?.let {
                setCardVisible(it, true)
            }
            "hide_card" -> VoiceCardMapper.parseCard(action.value)?.let {
                setCardVisible(it, false)
            }
            "reset_cards" -> resetAllCardsAndLayouts()
            "set_eq_enabled" -> {
                val enabled = action.value.equals("true", ignoreCase = true) || action.value == "1"
                equalizerRepository.setEnabled(enabled)
                persistEqualizerConfig()
            }
            "set_eq_preset" -> VoiceCardMapper.parseEqPreset(action.value)?.let {
                selectEqualizerPreset(it)
            }
            "set_eq_bass" -> action.value.toIntOrNull()?.let { boost ->
                setEqualizerBassBoost(boost.coerceIn(0, 100), persist = true)
            }
            "next_photo" -> advancePhoto()
            "toggle_photos_paused" -> togglePhotosPaused()
            "set_photo_interval" -> action.value.toIntOrNull()?.let { secs ->
                setPhotoIntervalSeconds(secs.coerceAtLeast(3))
            }
            "open_settings" -> _voiceNavEvents.tryEmit(VoiceNavigationEvent.OpenSettings)
            "close_settings" -> _voiceNavEvents.tryEmit(VoiceNavigationEvent.CloseSettings)
            "open_drawer" -> _voiceNavEvents.tryEmit(VoiceNavigationEvent.OpenDrawer)
            "go_home" -> _voiceNavEvents.tryEmit(VoiceNavigationEvent.GoHome)
            "open_messages" -> _voiceNavEvents.tryEmit(VoiceNavigationEvent.OpenMessages)
            "clear_notifications" -> clearChatNotifications()
            "read_notifications" -> Unit
            "search_apps" -> {
                updateSearchQuery(action.value)
                _voiceNavEvents.tryEmit(VoiceNavigationEvent.OpenDrawer)
            }
            "launch_app" -> {
                val target = AppEntry.normalizeText(action.value)
                if (target.isNotBlank()) {
                    val match = _uiState.value.allVisibleApps.firstOrNull {
                        it.packageName.equals(action.value, ignoreCase = true) ||
                            it.normalizedLabel == target ||
                            it.normalizedLabel.contains(target)
                    }
                    if (match != null) {
                        launchApp(match)
                    }
                }
            }
            "launch_android_auto" -> launchAndroidAuto()
            "open_dialer" -> launchDialer()
            "open_camera" -> launchCamera()
            "open_bluetooth_settings" -> openBluetoothSettings()
            "refresh_weather" -> refreshWeather()
            else -> return null
        }
        return label
    }

    override fun onCleared() {
        super.onCleared()
        voiceJob?.cancel()
        offlineSpanishPackManager.release()
        voiceSpeechManager.release()
        mediaRepository.release()
        locationRepository.release()
        equalizerRepository.release()
        cloudLinkController.release()
        companionBridgeRepository.release()
        runCatching { appContext.unregisterReceiver(systemEventReceiver) }
        runCatching { appContext.unregisterReceiver(packageChangeReceiver) }
    }

    private data class CoreCombineState(
        val installed: List<AppEntry>,
        val settings: LauncherSettingsState,
        val query: String,
        val loading: Boolean,
        val telemetry: TelemetrySnapshot
    )

    private data class SecondaryCombineState(
        val lyrics: LyricsUiState,
        val maps: CarMapsUiState,
        val odometer: OdometerUiState,
        val equalizer: CarEqualizerUiState,
        val weather: WeatherData
    )

    private data class TertiaryCombineState(
        val chats: List<CarChatNotification>,
        val banner: CarChatNotification?,
        val bridge: CompanionBridgeUiState,
        val photos: PhotoGalleryUiState,
        val customWallpaperBitmap: ImageBitmap?,
        val liveCardOpacity: Float?
    )

    private data class TelemetrySnapshot(
        val nowMillis: Long,
        val batteryPercent: Int,
        val isCharging: Boolean,
        val batteryPluggedSource: String,
        val batteryTempC: Float,
        val isDefaultHome: Boolean,
        val memoryUsageMb: Long,
        val audio: CarAudioSnapshot
    )

    private data class LocalBatterySnapshot(
        val percent: Int,
        val isCharging: Boolean,
        val pluggedSource: String,
        val temperatureC: Float
    )
}
