package com.velo.companion

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VeloLinkService : Service() {

    companion object {
        private const val CHANNEL_ID = "velo_link_fg_channel"
        private const val NOTIF_ID = 4747
        const val ACTION_START_OR_SYNC = "com.velo.companion.ACTION_START_OR_SYNC"
        const val ACTION_STOP_SERVICE = "com.velo.companion.ACTION_STOP_SERVICE"

        private val _liveStatus = MutableStateFlow(CompanionBridgeStatus())
        val liveStatus: StateFlow<CompanionBridgeStatus> = _liveStatus.asStateFlow()

        @Volatile
        private var instance: VeloLinkService? = null

        fun refreshDevices() {
            instance?.bridgeClient?.refreshAdapterAndDevices()
        }

        fun sendStereoSetting(key: String, value: String) {
            instance?.bridgeClient?.sendSetting(key, value)
        }

        fun pushAllStereoSettings(config: StereoDashboardConfig) {
            instance?.bridgeClient?.sendSettingsBatch(config.toSettingPairs())
        }

        fun requestStereoSettings() {
            instance?.bridgeClient?.sendCommand(VeloLinkProtocol.ACTION_GET_CONFIG)
        }

        fun sendStereoCommand(action: String) {
            instance?.bridgeClient?.sendCommand(action)
        }

        fun startOrSync(context: Context) {
            val intent = Intent(context, VeloLinkService::class.java).apply {
                action = ACTION_START_OR_SYNC
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { ContextCompat.startForegroundService(context, intent) }
            } else {
                runCatching { context.startService(intent) }
            }
        }

        fun stopServiceIntent(context: Context) {
            val intent = Intent(context, VeloLinkService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            runCatching { context.startService(intent) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferences: CompanionPreferences
    private lateinit var mediaObserver: PhoneMediaObserver
    private lateinit var locationTracker: PhoneLocationTracker
    private lateinit var bridgeClient: CompanionBridgeClient

    private var currentConfig = CompanionConfig()
    private var lastGpsTrackingAllowed = false
    private var batteryReceiverRegistered = false
    private var periodicJob: Job? = null

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                pushBatteryFromIntent(intent, force = false)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        preferences = CompanionPreferences(applicationContext)
        mediaObserver = PhoneMediaObserver(applicationContext)
        locationTracker = PhoneLocationTracker(applicationContext)
        bridgeClient = CompanionBridgeClient(applicationContext)

        ensureNotificationChannel()
        startForegroundSafe(currentConfig, isConnected = false)

        ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
        batteryReceiverRegistered = true

        observeRuntime()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SERVICE) {
            scope.launch {
                preferences.setServiceEnabled(false)
                shutdownSelf()
            }
            return START_NOT_STICKY
        }

        mediaObserver.refreshSessions()
        bridgeClient.refreshAdapterAndDevices()
        syncLocationTracking()
        startForegroundSafe(currentConfig, bridgeClient.status.value.isAnyConnected)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun observeRuntime() {
        scope.launch {
            preferences.configFlow.collect { config ->
                currentConfig = config
                if (!config.serviceEnabled) {
                    shutdownSelf()
                    return@collect
                }
                bridgeClient.startOrUpdate(config)
                syncLocationTracking()
                startForegroundSafe(config, bridgeClient.status.value.isAnyConnected)
                registerReceiverSnapshotBattery(force = true)
            }
        }

        scope.launch {
            bridgeClient.status.collect { status ->
                _liveStatus.value = status
                updateNotification(status.isAnyConnected)
                if (status.isAnyConnected) {
                    val media = mediaObserver.mediaState.value
                    bridgeClient.sendMediaSnapshot(media) {
                        mediaObserver.extractCompactArtJpegBytes()
                    }
                    registerReceiverSnapshotBattery(force = true)
                }
            }
        }

        scope.launch {
            mediaObserver.mediaState.collect { media ->
                bridgeClient.sendMediaSnapshot(media) {
                    mediaObserver.extractCompactArtJpegBytes()
                }
            }
        }

        scope.launch {
            CompanionChatBridge.events.collect { chat ->
                bridgeClient.sendChatNotification(chat)
            }
        }

        scope.launch {
            bridgeClient.incomingCommands.collect { cmd ->
                mediaObserver.executeRemoteCommand(cmd)
            }
        }

        scope.launch {
            bridgeClient.incomingSettings.collect { update ->
                preferences.setStereoSetting(update.key, update.value)
            }
        }

        periodicJob = scope.launch {
            var tick = 0
            while (isActive) {
                delay(3000L)
                tick++
                if (!currentConfig.serviceEnabled) continue
                mediaObserver.refreshSessions()
                val status = bridgeClient.status.value
                val media = mediaObserver.mediaState.value
                if (status.isAnyConnected && media.isPlaying && currentConfig.sendMedia) {
                    bridgeClient.sendMediaSnapshot(media) { null }
                }
                if (tick % 5 == 0) {
                    registerReceiverSnapshotBattery(force = status.isAnyConnected)
                }
            }
        }
    }

    private fun syncLocationTracking() {
        val shouldTrack = currentConfig.serviceEnabled &&
            currentConfig.sendGps &&
            locationTracker.hasLocationPermission()
        if (shouldTrack == lastGpsTrackingAllowed) return
        lastGpsTrackingAllowed = shouldTrack
        if (shouldTrack) {
            locationTracker.startTracking { sample ->
                bridgeClient.sendGpsSample(sample)
            }
        } else {
            locationTracker.stopTracking()
        }
    }

    private fun registerReceiverSnapshotBattery(force: Boolean) {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        pushBatteryFromIntent(intent, force = force)
    }

    private fun pushBatteryFromIntent(intent: Intent, force: Boolean) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        if (pct !in 0..100) return
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val src = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "ac"
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "usb"
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> "wireless"
            else -> "none"
        }
        val tempC = (intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f).coerceIn(0f, 100f)
        bridgeClient.updateBatteryStatus(
            percent = pct,
            isCharging = charging,
            pluggedSource = src,
            temperatureC = tempC,
            force = force
        )
    }

    private fun startForegroundSafe(config: CompanionConfig, isConnected: Boolean) {
        val notification = buildNotification(isConnected)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var types = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            if (config.sendGps && locationTracker.hasLocationPermission()) {
                types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            }
            if (bridgeClient.hasBluetoothPermission()) {
                types = types or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            }
            runCatching {
                startForeground(NOTIF_ID, notification, types)
            }.onFailure {
                runCatching {
                    startForeground(
                        NOTIF_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                }
            }
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun updateNotification(isConnected: Boolean) {
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        mgr.notify(NOTIF_ID, buildNotification(isConnected))
    }

    private fun buildNotification(isConnected: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, VeloLinkService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = getString(
            if (isConnected) R.string.fg_notif_title_connected else R.string.fg_notif_title_searching
        )
        val text = getString(
            if (isConnected) R.string.fg_notif_text_connected else R.string.fg_notif_text_waiting
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.fg_notif_stop_action), stopIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.fg_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.fg_channel_desc)
            setShowBadge(false)
        }
        mgr.createNotificationChannel(channel)
    }

    private fun shutdownSelf() {
        locationTracker.stopTracking()
        bridgeClient.stop()
        _liveStatus.value = bridgeClient.status.value
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        instance = null
        periodicJob?.cancel()
        locationTracker.stopTracking()
        mediaObserver.release()
        bridgeClient.stop()
        if (batteryReceiverRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            batteryReceiverRegistered = false
        }
        scope.cancel()
        super.onDestroy()
    }
}
