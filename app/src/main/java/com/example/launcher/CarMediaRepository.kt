package com.example.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MediaPlayerUiState(
    val hasNotificationAccess: Boolean = false,
    val bluetoothDeviceName: String? = null,
    val isBluetoothConnected: Boolean = false,
    val sourcePackage: String? = null,
    val sourceAppLabel: String? = null,
    val isYouTubeMusic: Boolean = false,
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
        const val YOUTUBE_MUSIC_PACKAGE = "com.google.android.apps.youtube.music"
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"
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
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.contains(context.packageName)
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
        _mediaState.update {
            it.copy(
                isBluetoothConnected = btDevice != null,
                bluetoothDeviceName = btName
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
        // Prioritize YouTube Music, then YouTube, then any currently playing session, then first active session
        val picked = controllers.firstOrNull { it.packageName == YOUTUBE_MUSIC_PACKAGE }
            ?: controllers.firstOrNull { it.packageName == YOUTUBE_PACKAGE }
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
        _mediaState.update {
            it.copy(
                sourcePackage = null,
                sourceAppLabel = null,
                isYouTubeMusic = false,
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
        val isYtm = pkg == YOUTUBE_MUSIC_PACKAGE || pkg == YOUTUBE_PACKAGE

        val appLabel = when (pkg) {
            YOUTUBE_MUSIC_PACKAGE -> "YouTube Music"
            YOUTUBE_PACKAGE -> "YouTube"
            else -> runCatching {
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
        val updateTime = playback?.lastPositionUpdateTime ?: 0L
        val speed = playback?.playbackSpeed ?: 1f

        val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val scaledArt = rawArt?.let { scaleArtBitmap(it, 160) }

        val playing = playback?.state == PlaybackState.STATE_PLAYING

        _mediaState.update {
            it.copy(
                sourcePackage = pkg,
                sourceAppLabel = appLabel,
                isYouTubeMusic = isYtm,
                trackTitle = title?.takeIf { s -> s.isNotBlank() },
                trackArtist = artist?.takeIf { s -> s.isNotBlank() },
                trackAlbum = album?.takeIf { s -> s.isNotBlank() },
                albumArt = scaledArt,
                isPlaying = playing,
                positionMs = position.coerceAtLeast(0L),
                lastPositionUpdateTimeMs = updateTime,
                playbackSpeed = speed,
                durationMs = duration.coerceAtLeast(0L)
            )
        }
    }

    private fun scaleArtBitmap(source: Bitmap, maxDim: Int): ImageBitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDim && height <= maxDim) {
            return source.asImageBitmap()
        }
        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true).asImageBitmap()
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
    }

    fun skipPrevious() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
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

    fun openYouTubeMusic(): Boolean {
        val ytmIntent = context.packageManager.getLaunchIntentForPackage(YOUTUBE_MUSIC_PACKAGE)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (ytmIntent != null && runCatching { context.startActivity(ytmIntent) }.isSuccess) {
            return true
        }
        val fallback = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MUSIC)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(fallback) }.isSuccess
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
        unregisterSessionListenerIfNeeded()
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
    }
}
