package com.example.launcher

import android.content.ComponentCallbacks2
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

enum class MediaTransportSource {
    NONE,
    BLUETOOTH_AVRCP,
    BLUETOOTH_LINK,
    WIFI_LINK,
    BT_AND_WIFI,
    LOCAL_APP
}

data class MediaPlayerUiState(
    val hasNotificationAccess: Boolean = false,
    val bluetoothDeviceName: String? = null,
    val isBluetoothConnected: Boolean = false,
    val isWifiBridgeConnected: Boolean = false,
    val transportSource: MediaTransportSource = MediaTransportSource.NONE,
    val sourcePackage: String? = null,
    val sourceAppLabel: String? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val trackAlbum: String? = null,
    val albumArt: ImageBitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val lastPositionUpdateTimeMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val durationMs: Long = 0L
) {
    fun currentEstimatedPositionMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        if (!isPlaying || lastPositionUpdateTimeMs <= 0L) return positionMs.coerceAtLeast(0L)
        val delta = ((nowElapsedMs - lastPositionUpdateTimeMs) * playbackSpeed.coerceAtLeast(0.5f)).toLong()
        val raw = (positionMs + delta.coerceAtLeast(0L)).coerceAtLeast(0L)
        return if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
    }
}

class CarMediaRepository(private val context: Context) {

    companion object {
        private val BLUETOOTH_AVRCP_PACKAGES = setOf(
            "com.android.bluetooth",
            "com.google.android.bluetooth",
            "com.android.bluetoothmidiservice",
            "com.qti.bluetooth",
            "com.mediatek.bluetooth"
        )

        fun isBluetoothAvrcpPackage(pkg: String?): Boolean {
            if (pkg.isNullOrBlank()) return false
            return pkg in BLUETOOTH_AVRCP_PACKAGES || pkg.contains("bluetooth", ignoreCase = true)
        }

        fun formatDurationMs(ms: Long): String {
            val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                String.format("%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format("%02d:%02d", minutes, seconds)
            }
        }

        fun decodeCompactArtBytes(bytes: ByteArray?): ImageBitmap? {
            if (bytes == null || bytes.isEmpty()) return null
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
                inMutable = false
            }
            return runCatching {
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent = ComponentName(context, VeloMediaNotificationListener::class.java)

    private val _mediaState = MutableStateFlow(MediaPlayerUiState())
    val mediaState: StateFlow<MediaPlayerUiState> = _mediaState.asStateFlow()

    private var activeController: MediaController? = null
    private var sessionsListenerRegistered = false
    private val artExecutor = Executors.newSingleThreadExecutor()
    private var lastArtTrackKey: String = ""
    private var lastArtUriKey: String = ""
    private var cachedArt: ImageBitmap? = null
    private var cachedArtRawBitmap: Bitmap? = null
    private val skipRefreshRunnables = mutableListOf<Runnable>()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            syncFromController(activeController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            syncFromController(activeController)
        }

        override fun onSessionDestroyed() {
            refreshSessions()
        }
    }

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateControllers(controllers.orEmpty())
        }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshBluetoothDeviceState()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshBluetoothDeviceState()
        }
    }

    init {
        audioManager?.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
        refreshAll()
    }

    fun refreshAll() {
        refreshBluetoothDeviceState()
        refreshSessions()
    }

    fun isNotificationAccessEnabled(): Boolean {
        val viaCompat = runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        }.getOrDefault(false)
        if (viaCompat) return true
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.contains(context.packageName)
    }

    fun trimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW && !_mediaState.value.isPlaying) {
            cachedArt = null
            lastArtTrackKey = ""
            _mediaState.update { it.copy(albumArt = null) }
        }
    }

    private fun refreshBluetoothDeviceState() {
        val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        val btDevice = devices.firstOrNull { device ->
            val type = device.type
            type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
        val btName = btDevice?.productName?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        _mediaState.update { current ->
            val nextTransport = if (current.trackTitle != null) {
                current.transportSource
            } else if (btDevice != null) {
                MediaTransportSource.BLUETOOTH_AVRCP
            } else {
                MediaTransportSource.NONE
            }
            current.copy(
                isBluetoothConnected = btDevice != null,
                bluetoothDeviceName = btName ?: current.bluetoothDeviceName,
                transportSource = nextTransport
            )
        }
    }

    private fun refreshSessions() {
        val hasAccess = isNotificationAccessEnabled()
        _mediaState.update { it.copy(hasNotificationAccess = hasAccess) }

        val manager = mediaSessionManager
        if (!hasAccess || manager == null) {
            unregisterSessionListenerIfNeeded()
            clearActiveController()
            return
        }

        if (!VeloMediaNotificationListener.isConnected) {
            runCatching {
                android.service.notification.NotificationListenerService.requestRebind(listenerComponent)
            }
        }

        registerSessionListenerIfNeeded()
        val controllers = runCatching {
            manager.getActiveSessions(listenerComponent)
        }.getOrNull().orEmpty()

        updateControllers(controllers)
    }

    private fun registerSessionListenerIfNeeded() {
        val manager = mediaSessionManager ?: return
        if (sessionsListenerRegistered) return
        runCatching {
            manager.addOnActiveSessionsChangedListener(
                activeSessionsListener,
                listenerComponent,
                mainHandler
            )
            sessionsListenerRegistered = true
        }
    }

    private fun unregisterSessionListenerIfNeeded() {
        val manager = mediaSessionManager ?: return
        if (!sessionsListenerRegistered) return
        runCatching {
            manager.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
        sessionsListenerRegistered = false
    }

    private fun updateControllers(controllers: List<MediaController>) {
        // Prioritize Bluetooth AVRCP sessions first, then any actively playing session, then first active session
        val picked = controllers.firstOrNull {
            isBluetoothAvrcpPackage(it.packageName) &&
                it.playbackState?.state == PlaybackState.STATE_PLAYING
        }
            ?: controllers.firstOrNull { isBluetoothAvrcpPackage(it.packageName) }
            ?: controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            }
            ?: controllers.firstOrNull()

        if (picked?.sessionToken != activeController?.sessionToken) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = picked
            picked?.registerCallback(controllerCallback, mainHandler)
        }

        syncFromController(picked)
    }

    private fun clearActiveController() {
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        cachedArt = null
        lastArtTrackKey = ""
        _mediaState.update {
            it.copy(
                sourcePackage = null,
                sourceAppLabel = null,
                transportSource = if (it.isBluetoothConnected) MediaTransportSource.BLUETOOTH_AVRCP else MediaTransportSource.NONE,
                trackTitle = null,
                trackArtist = null,
                trackAlbum = null,
                albumArt = null,
                isPlaying = audioManager?.isMusicActive == true,
                positionMs = 0L,
                lastPositionUpdateTimeMs = 0L,
                playbackSpeed = 1f,
                durationMs = 0L
            )
        }
    }

    private fun syncFromController(controller: MediaController?) {
        if (controller == null) {
            clearActiveController()
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val pkg = controller.packageName
        val isBtAvrcp = isBluetoothAvrcpPackage(pkg)

        val appLabel = if (isBtAvrcp) {
            "Audio Bluetooth"
        } else {
            runCatching {
                val appInfo = context.packageManager.getApplicationInfo(pkg, 0)
                context.packageManager.getApplicationLabel(appInfo).toString()
            }.getOrNull()
        }

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = playback?.position ?: 0L
        val updateTime = playback?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime()
        val speed = playback?.playbackSpeed ?: 1f

        val trackKey = "${artist.orEmpty()}|${title.orEmpty()}|${album.orEmpty()}"
        val artUriString = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)

        val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val artBitmap = when {
            rawArt != null && (trackKey != lastArtTrackKey || cachedArt == null) -> {
                val compact = scaleArtBitmapRgb565(rawArt, 384)
                lastArtTrackKey = trackKey
                lastArtUriKey = ""
                cachedArt = compact
                cachedArtRawBitmap = null
                compact
            }
            trackKey == lastArtTrackKey && cachedArt != null -> cachedArt
            else -> {
                if (trackKey != lastArtTrackKey) {
                    lastArtTrackKey = trackKey
                    cachedArt = null
                    cachedArtRawBitmap = null
                    lastArtUriKey = ""
                }
                if (!artUriString.isNullOrBlank() && artUriString != lastArtUriKey) {
                    lastArtUriKey = artUriString
                    loadArtFromUriAsync(trackKey, artUriString)
                }
                cachedArt
            }
        }

        val playing = playback?.state == PlaybackState.STATE_PLAYING

        _mediaState.update {
            it.copy(
                sourcePackage = pkg,
                sourceAppLabel = appLabel,
                transportSource = when {
                    isBtAvrcp || it.isBluetoothConnected -> MediaTransportSource.BLUETOOTH_AVRCP
                    else -> MediaTransportSource.LOCAL_APP
                },
                trackTitle = title?.takeIf { s -> s.isNotBlank() },
                trackArtist = artist?.takeIf { s -> s.isNotBlank() },
                trackAlbum = album?.takeIf { s -> s.isNotBlank() },
                albumArt = artBitmap,
                isPlaying = playing,
                positionMs = position.coerceAtLeast(0L),
                lastPositionUpdateTimeMs = updateTime,
                playbackSpeed = speed,
                durationMs = duration.coerceAtLeast(0L)
            )
        }
    }

    /**
     * Scales album art down to maxDim (112px) in RGB_565 (2 bytes/px => ~25 KB max RAM).
     */
    private fun scaleArtBitmapRgb565(source: Bitmap, maxDim: Int): ImageBitmap {
        val width = source.width.coerceAtLeast(1)
        val height = source.height.coerceAtLeast(1)
        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height, 1f)
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)

        val scaled = if (targetW == width && targetH == height) {
            source
        } else {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        }

        val finalBitmap = if (scaled.config != Bitmap.Config.RGB_565) {
            val converted = scaled.copy(Bitmap.Config.RGB_565, false)
            if (scaled !== source && !scaled.isRecycled) {
                scaled.recycle()
            }
            converted ?: scaled
        } else {
            scaled
        }
        return finalBitmap.asImageBitmap()
    }

    private fun loadArtFromUriAsync(expectedTrackKey: String, uriString: String) {
        artExecutor.execute {
            val decoded = runCatching {
                val stream = if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                    val conn = (URL(uriString).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4000
                        readTimeout = 4000
                        instanceFollowRedirects = true
                    }
                    if (conn.responseCode in 200..299) conn.inputStream else null
                } else {
                    context.contentResolver.openInputStream(Uri.parse(uriString))
                }
                stream?.use { input ->
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeStream(input, null, opts)
                }
            }.getOrNull() ?: return@execute

            val compact = scaleArtBitmapRgb565(decoded, 384)
            mainHandler.post {
                if (lastArtTrackKey == expectedTrackKey) {
                    cachedArtRawBitmap = decoded
                    cachedArt = compact
                    _mediaState.update { it.copy(albumArt = compact) }
                }
            }
        }
    }

    /**
     * Encodes the current active controller's album art into a compact JPEG
     * for Bluetooth/Wi-Fi transmission to the car stereo.
     */
    fun extractCompactArtJpegBytes(maxDim: Int = 220, quality: Int = 72): ByteArray? {
        val metadata = activeController?.metadata
        val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: cachedArtRawBitmap
            ?: return null

        val width = rawArt.width.coerceAtLeast(1)
        val height = rawArt.height.coerceAtLeast(1)
        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height, 1f)
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (targetW == width && targetH == height) {
            rawArt
        } else {
            Bitmap.createScaledBitmap(rawArt, targetW, targetH, true)
        }

        return try {
            ByteArrayOutputStream(8192).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(45, 85), out)
                out.toByteArray()
            }
        } finally {
            if (scaled !== rawArt && !scaled.isRecycled) {
                scaled.recycle()
            }
        }
    }

    fun playPause() {
        val controller = activeController
        if (controller != null) {
            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (isPlaying) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun skipNext() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
        schedulePostSkipArtRefresh()
    }

    fun skipPrevious() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
        schedulePostSkipArtRefresh()
    }

    private fun schedulePostSkipArtRefresh() {
        skipRefreshRunnables.forEach { mainHandler.removeCallbacks(it) }
        skipRefreshRunnables.clear()
        lastArtTrackKey = ""
        lastArtUriKey = ""
        cachedArt = null
        cachedArtRawBitmap = null
        listOf(350L, 900L, 1800L).forEach { delayMs ->
            val runnable = Runnable {
                val ctrl = activeController
                if (ctrl != null) {
                    syncFromController(ctrl)
                } else {
                    refreshSessions()
                }
            }
            skipRefreshRunnables.add(runnable)
            mainHandler.postDelayed(runnable, delayMs)
        }
    }

    fun seekRelative(deltaMs: Long) {
        val controller = activeController
        val playback = controller?.playbackState
        if (controller != null && playback != null) {
            val duration = _mediaState.value.durationMs
            val target = (playback.position + deltaMs).let { pos ->
                if (duration > 0L) pos.coerceIn(0L, duration) else pos.coerceAtLeast(0L)
            }
            controller.transportControls.seekTo(target)
        } else {
            val key = if (deltaMs < 0) KeyEvent.KEYCODE_MEDIA_REWIND
            else KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
            dispatchMediaKey(key)
        }
    }

    fun seekTo(targetMs: Long) {
        val controller = activeController ?: return
        val duration = _mediaState.value.durationMs
        val clamped = if (duration > 0L) targetMs.coerceIn(0L, duration) else targetMs.coerceAtLeast(0L)
        controller.transportControls.seekTo(clamped)
    }

    fun openBluetoothMusicApp(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MUSIC)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    fun openNotificationAccessSettings(): Boolean {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun dispatchMediaKey(keyCode: Int) {
        val manager = audioManager ?: return
        val eventTime = SystemClock.uptimeMillis()
        manager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
        manager.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
    }

    fun release() {
        skipRefreshRunnables.forEach { mainHandler.removeCallbacks(it) }
        skipRefreshRunnables.clear()
        unregisterSessionListenerIfNeeded()
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        cachedArt = null
        cachedArtRawBitmap = null
        runCatching { artExecutor.shutdownNow() }
        runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
    }
}
