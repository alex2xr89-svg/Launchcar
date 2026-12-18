package com.velo.companion

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream

data class PhoneMediaSnapshot(
    val hasNotificationAccess: Boolean = false,
    val sourceAppLabel: String? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val trackAlbum: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val lastUpdatedElapsedMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val durationMs: Long = 0L
) {
    fun currentEstimatedPositionMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        if (!isPlaying || lastUpdatedElapsedMs <= 0L) return positionMs.coerceAtLeast(0L)
        val delta = ((nowElapsedMs - lastUpdatedElapsedMs) * playbackSpeed.coerceAtLeast(0.5f)).toLong()
        val raw = (positionMs + delta.coerceAtLeast(0L)).coerceAtLeast(0L)
        return if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
    }
}

class PhoneMediaObserver(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent = ComponentName(context, CompanionNotificationListener::class.java)

    private val _mediaState = MutableStateFlow(PhoneMediaSnapshot())
    val mediaState: StateFlow<PhoneMediaSnapshot> = _mediaState.asStateFlow()

    private var activeController: MediaController? = null
    private var sessionsRegistered = false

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

    fun isNotificationAccessEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        return enabled.contains(context.packageName)
    }

    fun refreshSessions() {
        val hasAccess = isNotificationAccessEnabled()
        val manager = mediaSessionManager
        if (!hasAccess || manager == null) {
            unregisterSessionListenerIfNeeded()
            clearActiveController(hasAccess)
            return
        }

        runCatching {
            android.service.notification.NotificationListenerService.requestRebind(listenerComponent)
        }

        registerSessionListenerIfNeeded()
        val controllers = runCatching {
            manager.getActiveSessions(listenerComponent)
        }.getOrNull().orEmpty()

        updateControllers(controllers)
    }

    private fun registerSessionListenerIfNeeded() {
        val manager = mediaSessionManager ?: return
        if (sessionsRegistered) return
        runCatching {
            manager.addOnActiveSessionsChangedListener(
                activeSessionsListener,
                listenerComponent,
                mainHandler
            )
            sessionsRegistered = true
        }
    }

    private fun unregisterSessionListenerIfNeeded() {
        val manager = mediaSessionManager ?: return
        if (!sessionsRegistered) return
        runCatching {
            manager.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
        sessionsRegistered = false
    }

    private fun updateControllers(controllers: List<MediaController>) {
        val picked = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()

        if (picked?.sessionToken != activeController?.sessionToken) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = picked
            picked?.registerCallback(controllerCallback, mainHandler)
        }
        syncFromController(picked)
    }

    private fun clearActiveController(hasAccess: Boolean) {
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        _mediaState.value = PhoneMediaSnapshot(
            hasNotificationAccess = hasAccess,
            isPlaying = audioManager?.isMusicActive == true
        )
    }

    private fun syncFromController(controller: MediaController?) {
        val hasAccess = isNotificationAccessEnabled()
        if (controller == null) {
            clearActiveController(hasAccess)
            return
        }

        val metadata = controller.metadata
        val playback = controller.playbackState
        val pkg = controller.packageName
        val appLabel = runCatching {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrNull()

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
        val playing = playback?.state == PlaybackState.STATE_PLAYING

        _mediaState.value = PhoneMediaSnapshot(
            hasNotificationAccess = hasAccess,
            sourceAppLabel = appLabel,
            trackTitle = title?.takeIf { it.isNotBlank() },
            trackArtist = artist?.takeIf { it.isNotBlank() },
            trackAlbum = album?.takeIf { it.isNotBlank() },
            isPlaying = playing,
            positionMs = position.coerceAtLeast(0L),
            lastUpdatedElapsedMs = updateTime,
            playbackSpeed = speed,
            durationMs = duration.coerceAtLeast(0L)
        )
    }

    fun extractCompactArtJpegBytes(maxDim: Int = 96, quality: Int = 65): ByteArray? {
        val metadata = activeController?.metadata ?: return null
        val rawArt = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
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
            ByteArrayOutputStream(4096).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 85), out)
                out.toByteArray()
            }
        } finally {
            if (scaled !== rawArt && !scaled.isRecycled) {
                scaled.recycle()
            }
        }
    }

    fun executeRemoteCommand(cmd: VeloLinkPacket.RemoteCommand) {
        when (cmd.action) {
            VeloLinkProtocol.ACTION_PLAY_PAUSE -> playPause()
            VeloLinkProtocol.ACTION_NEXT -> skipNext()
            VeloLinkProtocol.ACTION_PREV -> skipPrevious()
            VeloLinkProtocol.ACTION_REWIND_10 -> seekRelative(-10_000L)
            VeloLinkProtocol.ACTION_FORWARD_10 -> seekRelative(10_000L)
            VeloLinkProtocol.ACTION_SEEK -> seekTo(cmd.valueMs)
        }
    }

    private fun playPause() {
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

    private fun skipNext() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    private fun skipPrevious() {
        val controller = activeController
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    private fun seekRelative(deltaMs: Long) {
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

    private fun seekTo(targetMs: Long) {
        val controller = activeController ?: return
        val duration = _mediaState.value.durationMs
        val clamped = if (duration > 0L) targetMs.coerceIn(0L, duration) else targetMs.coerceAtLeast(0L)
        controller.transportControls.seekTo(clamped)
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
    }
}
