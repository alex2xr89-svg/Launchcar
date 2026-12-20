package com.example.launcher

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

enum class CompanionDeviceRole(val key: String) {
    CAR_RECEIVER("car_receiver"),
    PHONE_TRANSMITTER("phone_transmitter"),
    OFF("off");

    companion object {
        fun fromKey(key: String?): CompanionDeviceRole =
            entries.firstOrNull { it.key == key } ?: CAR_RECEIVER
    }
}

enum class GpsSourceMode(val key: String) {
    PHONE_PRIORITY("phone_priority"),
    PHONE_ONLY("phone_only"),
    CAR_LOCAL("car_local");

    companion object {
        fun fromKey(key: String?): GpsSourceMode =
            entries.firstOrNull { it.key == key } ?: PHONE_PRIORITY
    }
}

data class PairedBluetoothDeviceInfo(
    val name: String,
    val address: String
)

data class RemoteMediaSnapshot(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val positionMs: Long = 0L,
    val lastUpdatedElapsedMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val playbackSpeed: Float = 1f,
    val sourceApp: String? = null,
    val albumArt: ImageBitmap? = null,
    val viaBluetooth: Boolean = false,
    val viaWifi: Boolean = false
)

data class RemoteGpsSnapshot(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float,
    val accuracyMeters: Int,
    val receivedElapsedMs: Long,
    val viaBluetooth: Boolean,
    val viaWifi: Boolean
)

data class RemoteBatterySnapshot(
    val percent: Int,
    val isCharging: Boolean,
    val pluggedSource: String,
    val temperatureC: Float,
    val receivedElapsedMs: Long,
    val updatedAtMs: Long,
    val viaWifi: Boolean,
    val viaBluetooth: Boolean
)

data class CompanionBridgeUiState(
    val role: CompanionDeviceRole = CompanionDeviceRole.CAR_RECEIVER,
    val hasBluetoothPermission: Boolean = false,
    val isBluetoothAdapterEnabled: Boolean = false,
    val isWifiServerListening: Boolean = false,
    val isBluetoothServerListening: Boolean = false,
    val isWifiConnected: Boolean = false,
    val isBluetoothConnected: Boolean = false,
    val connectedPeerName: String? = null,
    val localIpAddresses: List<String> = emptyList(),
    val discoveredCarHost: String? = null,
    val pairedBluetoothDevices: List<PairedBluetoothDeviceInfo> = emptyList(),
    val packetsSent: Long = 0L,
    val packetsReceived: Long = 0L
) {
    val isAnyLinkConnected: Boolean get() = isWifiConnected || isBluetoothConnected
}

/**
 * Dual-transport (Bluetooth Classic RFCOMM + Wi-Fi TCP/NSD) companion bridge.
 * Designed for low RAM: 4 KB socket buffers, single-track art deduplication, zero idle polling.
 */
class CompanionBridgeRepository(private val context: Context) {

    companion object {
        const val WIFI_PORT = 47471
        const val NSD_SERVICE_TYPE = "_velo._tcp."
        const val NSD_SERVICE_NAME = "VeloAuto"
        val VELO_BT_UUID: UUID = UUID.fromString("a9c6d2e0-7c4b-4b88-9b7a-5e2b8f64c101")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private val _bridgeState = MutableStateFlow(CompanionBridgeUiState())
    val bridgeState: StateFlow<CompanionBridgeUiState> = _bridgeState.asStateFlow()

    private val _remoteMedia = MutableStateFlow<RemoteMediaSnapshot?>(null)
    val remoteMedia: StateFlow<RemoteMediaSnapshot?> = _remoteMedia.asStateFlow()

    private val _remoteGps = MutableStateFlow<RemoteGpsSnapshot?>(null)
    val remoteGps: StateFlow<RemoteGpsSnapshot?> = _remoteGps.asStateFlow()

    private val _remoteBattery = MutableStateFlow<RemoteBatterySnapshot?>(null)
    val remoteBattery: StateFlow<RemoteBatterySnapshot?> = _remoteBattery.asStateFlow()

    private val _incomingCommands = MutableSharedFlow<VeloLinkPacket.RemoteCommand>(extraBufferCapacity = 8)
    val incomingCommands: SharedFlow<VeloLinkPacket.RemoteCommand> = _incomingCommands.asSharedFlow()

    private val _incomingSettings = MutableSharedFlow<VeloLinkPacket.SettingUpdate>(extraBufferCapacity = 64)
    val incomingSettings: SharedFlow<VeloLinkPacket.SettingUpdate> = _incomingSettings.asSharedFlow()

    private val _incomingPhotos = MutableSharedFlow<VeloLinkPacket.PhotoUpload>(extraBufferCapacity = 16)
    val incomingPhotos: SharedFlow<VeloLinkPacket.PhotoUpload> = _incomingPhotos.asSharedFlow()

    private val _incomingRoutes = MutableSharedFlow<VeloLinkPacket.RouteUpdate>(extraBufferCapacity = 8)
    val incomingRoutes: SharedFlow<VeloLinkPacket.RouteUpdate> = _incomingRoutes.asSharedFlow()

    private var currentRole: CompanionDeviceRole = CompanionDeviceRole.OFF
    private var targetWifiHost: String = ""
    private var targetBtAddress: String = ""

    private var wifiServerJob: Job? = null
    private var btServerJob: Job? = null
    private var wifiClientJob: Job? = null
    private var btClientJob: Job? = null

    private var wifiServerSocket: ServerSocket? = null
    private var btServerSocket: BluetoothServerSocket? = null

    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private data class ActiveTransportWriter(
        val isWifi: Boolean,
        val peerName: String?,
        val writer: BufferedWriter,
        val closeable: java.io.Closeable
    )

    private val activeWriters = CopyOnWriteArrayList<ActiveTransportWriter>()
    private val pendingNotifications = ArrayDeque<CarChatNotification>()
    private var lastReceivedArtTrackKey: String = ""
    private var lastReceivedArtBitmap: ImageBitmap? = null
    private var lastSentArtTrackKey: String = ""
    private var lastSentGpsTimeMs: Long = 0L
    private var lastSentBatteryTimeMs: Long = 0L
    private var cachedLocalBatteryPacket: VeloLinkPacket.BatteryUpdate? = null

    fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshAdapterAndDevices() {
        val btPerm = hasBluetoothPermissions()
        val btEnabled = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)
        val paired = if (btPerm && btEnabled) {
            runCatching {
                bluetoothAdapter?.bondedDevices.orEmpty()
                    .map { device ->
                        PairedBluetoothDeviceInfo(
                            name = device.name?.takeIf { it.isNotBlank() } ?: device.address,
                            address = device.address
                        )
                    }
                    .sortedBy { it.name.lowercase() }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val ips = readLocalIpv4Addresses()
        _bridgeState.update {
            it.copy(
                hasBluetoothPermission = btPerm,
                isBluetoothAdapterEnabled = btEnabled,
                pairedBluetoothDevices = paired,
                localIpAddresses = ips
            )
        }
    }

    fun configure(
        role: CompanionDeviceRole,
        wifiHost: String,
        bluetoothAddress: String
    ) {
        val normalizedHost = wifiHost.trim()
        val normalizedBt = bluetoothAddress.trim()
        val changed = role != currentRole ||
            normalizedHost != targetWifiHost ||
            normalizedBt != targetBtAddress

        currentRole = role
        targetWifiHost = normalizedHost
        targetBtAddress = normalizedBt

        refreshAdapterAndDevices()

        if (!changed && role != CompanionDeviceRole.OFF) return

        stopAllTransports()
        _bridgeState.update { it.copy(role = role) }

        when (role) {
            CompanionDeviceRole.CAR_RECEIVER -> {
                startWifiReceiver()
                startBluetoothReceiver()
            }
            CompanionDeviceRole.PHONE_TRANSMITTER -> {
                startNsdDiscovery()
                startWifiClientLoop()
                startBluetoothClientLoop()
            }
            CompanionDeviceRole.OFF -> {
                _remoteMedia.value = null
                _remoteGps.value = null
                _remoteBattery.value = null
                lastReceivedArtBitmap = null
                lastReceivedArtTrackKey = ""
            }
        }
    }

    fun clearRemoteMediaArtCache() {
        lastReceivedArtBitmap = null
        lastReceivedArtTrackKey = ""
        _remoteMedia.update { it?.copy(albumArt = null) }
    }

    fun invalidateLastSentArtKey() {
        lastSentArtTrackKey = ""
    }

    private fun startWifiReceiver() {
        registerNsdService()
        wifiServerJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                var server: ServerSocket? = null
                try {
                    server = ServerSocket(WIFI_PORT).apply { reuseAddress = true }
                    wifiServerSocket = server
                    _bridgeState.update {
                        it.copy(
                            isWifiServerListening = true,
                            localIpAddresses = readLocalIpv4Addresses()
                        )
                    }
                    while (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                        val socket = server.accept()
                        launch {
                            handleSocketSession(
                                input = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8), 4096),
                                writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), 4096),
                                closeable = socket,
                                isWifi = true,
                                peerName = socket.inetAddress?.hostAddress
                            )
                        }
                    }
                } catch (_: Exception) {
                    _bridgeState.update { it.copy(isWifiServerListening = false) }
                    delay(2000L)
                } finally {
                    runCatching { server?.close() }
                    wifiServerSocket = null
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBluetoothReceiver() {
        if (!hasBluetoothPermissions() || bluetoothAdapter?.isEnabled != true) {
            _bridgeState.update { it.copy(isBluetoothServerListening = false) }
            return
        }
        btServerJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                var server: BluetoothServerSocket? = null
                try {
                    server = bluetoothAdapter.listenUsingRfcommWithServiceRecord("VeloLink", VELO_BT_UUID)
                    btServerSocket = server
                    _bridgeState.update { it.copy(isBluetoothServerListening = true) }
                    while (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                        val socket: BluetoothSocket = server.accept()
                        val deviceName = runCatching { socket.remoteDevice?.name }.getOrNull()
                        launch {
                            handleSocketSession(
                                input = BufferedReader(InputStreamReader(socket.inputStream, StandardCharsets.UTF_8), 4096),
                                writer = BufferedWriter(OutputStreamWriter(socket.outputStream, StandardCharsets.UTF_8), 4096),
                                closeable = socket,
                                isWifi = false,
                                peerName = deviceName
                            )
                        }
                    }
                } catch (_: Exception) {
                    _bridgeState.update { it.copy(isBluetoothServerListening = false) }
                    delay(2500L)
                } finally {
                    runCatching { server?.close() }
                    btServerSocket = null
                }
            }
        }
    }

    private fun startWifiClientLoop() {
        wifiClientJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                val host = targetWifiHost.ifBlank { _bridgeState.value.discoveredCarHost.orEmpty() }
                if (host.isBlank()) {
                    delay(1500L)
                    continue
                }
                var socket: Socket? = null
                try {
                    socket = Socket()
                    socket.connect(InetSocketAddress(host, WIFI_PORT), 3500)
                    lastSentArtTrackKey = ""
                    handleSocketSession(
                        input = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8), 4096),
                        writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), 4096),
                        closeable = socket,
                        isWifi = true,
                        peerName = host
                    )
                } catch (_: Exception) {
                    runCatching { socket?.close() }
                }
                delay(2500L)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBluetoothClientLoop() {
        if (!hasBluetoothPermissions() || bluetoothAdapter?.isEnabled != true) return
        val addr = targetBtAddress.trim()
        if (addr.isBlank()) return

        btClientJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                var socket: BluetoothSocket? = null
                try {
                    val device: BluetoothDevice = bluetoothAdapter.getRemoteDevice(addr)
                    socket = device.createRfcommSocketToServiceRecord(VELO_BT_UUID)
                    runCatching { bluetoothAdapter.cancelDiscovery() }
                    socket.connect()
                    lastSentArtTrackKey = ""
                    val peerName = runCatching { device.name }.getOrNull() ?: addr
                    handleSocketSession(
                        input = BufferedReader(InputStreamReader(socket.inputStream, StandardCharsets.UTF_8), 4096),
                        writer = BufferedWriter(OutputStreamWriter(socket.outputStream, StandardCharsets.UTF_8), 4096),
                        closeable = socket,
                        isWifi = false,
                        peerName = peerName
                    )
                } catch (_: Exception) {
                    runCatching { socket?.close() }
                }
                delay(3000L)
            }
        }
    }

    private fun handleSocketSession(
        input: BufferedReader,
        writer: BufferedWriter,
        closeable: java.io.Closeable,
        isWifi: Boolean,
        peerName: String?
    ) {
        val entry = ActiveTransportWriter(isWifi, peerName, writer, closeable)
        activeWriters.add(entry)
        updateConnectionFlags()
        if (currentRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
            flushQueuedAndRecentNotifications()
            cachedLocalBatteryPacket?.let { latestBat ->
                sendBatteryPacket(latestBat.copy(timestampMs = System.currentTimeMillis()), force = true)
            }
        }
        try {
            while (true) {
                val line = input.readLine() ?: break
                if (line.isBlank()) continue
                val packet = VeloLinkProtocol.decode(line) ?: continue
                handleIncomingPacket(packet, isWifi)
            }
        } catch (_: Exception) {
            // Connection closed normally or dropped
        } finally {
            activeWriters.remove(entry)
            runCatching { closeable.close() }
            updateConnectionFlags()
        }
    }

    private fun handleIncomingPacket(packet: VeloLinkPacket, viaWifi: Boolean) {
        _bridgeState.update { it.copy(packetsReceived = it.packetsReceived + 1) }
        when (packet) {
            is VeloLinkPacket.MediaUpdate -> {
                val trackKey = "${packet.artist}|${packet.title}|${packet.album}"
                val artBitmap = when {
                    trackKey.isBlank() -> null
                    !packet.artBase64.isNullOrEmpty() -> {
                        val bytes = runCatching { Base64.decode(packet.artBase64, Base64.DEFAULT) }.getOrNull()
                        val decoded = CarMediaRepository.decodeCompactArtBytes(bytes)
                        lastReceivedArtTrackKey = trackKey
                        lastReceivedArtBitmap = decoded
                        decoded
                    }
                    trackKey == lastReceivedArtTrackKey -> lastReceivedArtBitmap
                    else -> {
                        lastReceivedArtTrackKey = trackKey
                        lastReceivedArtBitmap = null
                        null
                    }
                }
                val hasWifi = activeWriters.any { it.isWifi } || viaWifi
                val hasBt = activeWriters.any { !it.isWifi } || !viaWifi
                _remoteMedia.value = RemoteMediaSnapshot(
                    title = packet.title.takeIf { it.isNotBlank() },
                    artist = packet.artist.takeIf { it.isNotBlank() },
                    album = packet.album.takeIf { it.isNotBlank() },
                    positionMs = packet.positionMs,
                    lastUpdatedElapsedMs = SystemClock.elapsedRealtime(),
                    durationMs = packet.durationMs,
                    isPlaying = packet.isPlaying,
                    playbackSpeed = packet.playbackSpeed,
                    sourceApp = packet.sourceApp.takeIf { it.isNotBlank() },
                    albumArt = artBitmap,
                    viaBluetooth = hasBt,
                    viaWifi = hasWifi
                )
            }

            is VeloLinkPacket.GpsUpdate -> {
                val hasWifi = activeWriters.any { it.isWifi } || viaWifi
                val hasBt = activeWriters.any { !it.isWifi } || !viaWifi
                _remoteGps.value = RemoteGpsSnapshot(
                    latitude = packet.latitude,
                    longitude = packet.longitude,
                    speedKmh = packet.speedKmh,
                    accuracyMeters = packet.accuracyMeters,
                    receivedElapsedMs = SystemClock.elapsedRealtime(),
                    viaBluetooth = hasBt,
                    viaWifi = hasWifi
                )
            }

            is VeloLinkPacket.ChatNotification -> {
                VeloNotificationBridge.pushFromPhoneBridge(
                    CarChatNotification(
                        id = packet.id,
                        app = packet.app,
                        sender = packet.sender,
                        message = packet.message,
                        timestampMs = packet.timestampMs,
                        isFromPhoneBridge = true
                    )
                )
            }

            is VeloLinkPacket.RemoteCommand -> {
                _incomingCommands.tryEmit(packet)
            }

            is VeloLinkPacket.BatteryUpdate -> {
                val hasWifi = activeWriters.any { it.isWifi } || viaWifi
                val hasBt = activeWriters.any { !it.isWifi } || !viaWifi
                _remoteBattery.value = RemoteBatterySnapshot(
                    percent = packet.percent,
                    isCharging = packet.isCharging,
                    pluggedSource = packet.pluggedSource,
                    temperatureC = packet.temperatureC,
                    receivedElapsedMs = SystemClock.elapsedRealtime(),
                    updatedAtMs = if (packet.timestampMs > 0L) packet.timestampMs else System.currentTimeMillis(),
                    viaWifi = hasWifi,
                    viaBluetooth = hasBt
                )
            }

            is VeloLinkPacket.SettingUpdate -> {
                _incomingSettings.tryEmit(packet)
            }

            is VeloLinkPacket.PhotoUpload -> {
                _incomingPhotos.tryEmit(packet)
            }

            is VeloLinkPacket.RouteUpdate -> {
                _incomingRoutes.tryEmit(packet)
            }
        }
    }

    fun sendMediaSnapshot(
        media: MediaPlayerUiState,
        compactArtJpegProvider: () -> ByteArray?
    ) {
        if (currentRole != CompanionDeviceRole.PHONE_TRANSMITTER) return
        if (activeWriters.isEmpty()) return
        val title = media.trackTitle.orEmpty()
        val artist = media.trackArtist.orEmpty()
        val album = media.trackAlbum.orEmpty()
        val trackKey = "$artist|$title|$album"
        val artB64 = if (trackKey.isNotBlank() && trackKey != lastSentArtTrackKey) {
            val bytes = compactArtJpegProvider()
            if (bytes != null && bytes.isNotEmpty()) {
                lastSentArtTrackKey = trackKey
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else {
                // Do not lock lastSentArtTrackKey when art isn't ready yet (often loads slightly after track skip)
                null
            }
        } else {
            null
        }
        sendPacket(
            VeloLinkPacket.MediaUpdate(
                title = title,
                artist = artist,
                album = album,
                positionMs = media.currentEstimatedPositionMs(),
                durationMs = media.durationMs,
                isPlaying = media.isPlaying,
                playbackSpeed = media.playbackSpeed,
                sourceApp = media.sourceAppLabel ?: "Teléfono",
                artBase64 = artB64
            )
        )
    }

    fun sendGpsSample(sample: GpsSpeedSample) {
        if (currentRole != CompanionDeviceRole.PHONE_TRANSMITTER) return
        if (activeWriters.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastSentGpsTimeMs < 850L) return
        lastSentGpsTimeMs = now

        sendPacket(
            VeloLinkPacket.GpsUpdate(
                latitude = sample.latitude,
                longitude = sample.longitude,
                speedKmh = sample.speedKmh,
                accuracyMeters = sample.accuracyMeters ?: 15,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    fun sendChatNotification(notification: CarChatNotification) {
        if (currentRole != CompanionDeviceRole.PHONE_TRANSMITTER) return
        if (activeWriters.isEmpty()) {
            synchronized(pendingNotifications) {
                if (pendingNotifications.none { it.id == notification.id }) {
                    if (pendingNotifications.size >= 12) pendingNotifications.removeFirst()
                    pendingNotifications.addLast(notification)
                }
            }
            return
        }
        sendPacket(
            VeloLinkPacket.ChatNotification(
                id = notification.id,
                app = notification.app,
                sender = notification.sender,
                message = notification.message,
                timestampMs = notification.timestampMs
            )
        )
    }

    private fun flushQueuedAndRecentNotifications() {
        val toFlush = mutableListOf<CarChatNotification>()
        synchronized(pendingNotifications) {
            toFlush.addAll(pendingNotifications)
            pendingNotifications.clear()
        }
        val recentCaptured = VeloNotificationBridge.notifications.value
            .filterNot { it.isFromPhoneBridge }
            .take(6)
            .reversed()
        recentCaptured.forEach { item ->
            if (toFlush.none { it.id == item.id }) {
                toFlush.add(item)
            }
        }
        toFlush.forEach { item ->
            sendPacket(
                VeloLinkPacket.ChatNotification(
                    id = item.id,
                    app = item.app,
                    sender = item.sender,
                    message = item.message,
                    timestampMs = item.timestampMs
                )
            )
        }
    }

    fun updateLocalBatteryStatus(
        percent: Int,
        isCharging: Boolean,
        pluggedSource: String,
        temperatureC: Float,
        force: Boolean = false
    ) {
        if (percent !in 0..100) return
        val packet = VeloLinkPacket.BatteryUpdate(
            percent = percent,
            isCharging = isCharging,
            pluggedSource = pluggedSource,
            temperatureC = temperatureC,
            timestampMs = System.currentTimeMillis()
        )
        val previous = cachedLocalBatteryPacket
        val changed = previous == null ||
            previous.percent != packet.percent ||
            previous.isCharging != packet.isCharging ||
            previous.pluggedSource != packet.pluggedSource
        cachedLocalBatteryPacket = packet
        if (currentRole != CompanionDeviceRole.PHONE_TRANSMITTER) return
        sendBatteryPacket(packet, force = force || changed)
    }

    private fun sendBatteryPacket(packet: VeloLinkPacket.BatteryUpdate, force: Boolean) {
        val writers = activeWriters.filter { it.isWifi }.ifEmpty { activeWriters.toList() }
        if (writers.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastSentBatteryTimeMs < 5000L) return
        lastSentBatteryTimeMs = now
        sendPacketToWriters(packet, writers)
    }

    fun sendRemoteCommand(action: String, valueMs: Long = 0L): Boolean {
        if (activeWriters.isEmpty()) return false
        sendPacket(VeloLinkPacket.RemoteCommand(action = action, valueMs = valueMs))
        return true
    }

    fun sendSettingUpdate(key: String, value: String) {
        if (activeWriters.isEmpty()) return
        sendPacket(VeloLinkPacket.SettingUpdate(key = key, value = value))
    }

    fun sendPhotoUpload(
        id: String,
        jpegBytes: ByteArray,
        clearFirst: Boolean = false,
        isLast: Boolean = true
    ): Boolean {
        val writers = activeWriters.filter { it.isWifi }.ifEmpty { activeWriters.toList() }
        if (writers.isEmpty() || jpegBytes.isEmpty()) return false
        val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        sendPacketToWriters(
            VeloLinkPacket.PhotoUpload(
                id = id,
                jpegBase64 = encoded,
                clearFirst = clearFirst,
                isLast = isLast
            ),
            writers
        )
        return true
    }

    fun sendRouteUpdate(packet: VeloLinkPacket.RouteUpdate): Boolean {
        val writers = activeWriters.filter { it.isWifi }.ifEmpty { activeWriters.toList() }
        if (writers.isEmpty()) return false
        sendPacketToWriters(packet, writers)
        return true
    }

    fun sendSettingsBatch(pairs: List<Pair<String, String>>) {
        val writers = activeWriters.toList()
        if (writers.isEmpty() || pairs.isEmpty()) return
        val lines = pairs.map { (k, v) -> VeloLinkProtocol.encode(VeloLinkPacket.SettingUpdate(k, v)) }
        scope.launch {
            var delivered = 0L
            for (entry in writers) {
                val ok = runCatching {
                    synchronized(entry.writer) {
                        for (line in lines) {
                            entry.writer.write(line)
                            entry.writer.newLine()
                        }
                        entry.writer.flush()
                    }
                }.isSuccess
                if (ok) {
                    delivered += lines.size
                } else {
                    activeWriters.remove(entry)
                    runCatching { entry.closeable.close() }
                }
            }
            if (delivered > 0L) {
                _bridgeState.update { it.copy(packetsSent = it.packetsSent + lines.size) }
            } else {
                updateConnectionFlags()
            }
        }
    }

    private fun sendPacket(packet: VeloLinkPacket) {
        val writers = activeWriters.toList()
        if (writers.isEmpty()) return
        sendPacketToWriters(packet, writers)
    }

    private fun sendPacketToWriters(packet: VeloLinkPacket, writers: List<ActiveTransportWriter>) {
        if (writers.isEmpty()) return
        val line = VeloLinkProtocol.encode(packet)
        scope.launch {
            var deliveredAny = false
            for (entry in writers) {
                val ok = runCatching {
                    synchronized(entry.writer) {
                        entry.writer.write(line)
                        entry.writer.newLine()
                        entry.writer.flush()
                    }
                }.isSuccess
                if (ok) {
                    deliveredAny = true
                } else {
                    activeWriters.remove(entry)
                    runCatching { entry.closeable.close() }
                }
            }
            if (deliveredAny) {
                _bridgeState.update { it.copy(packetsSent = it.packetsSent + 1) }
            } else {
                updateConnectionFlags()
            }
        }
    }

    private fun updateConnectionFlags() {
        val wifiConnected = activeWriters.any { it.isWifi }
        val btConnected = activeWriters.any { !it.isWifi }
        val peerName = activeWriters.firstOrNull { !it.peerName.isNullOrBlank() }?.peerName
        _bridgeState.update {
            it.copy(
                isWifiConnected = wifiConnected,
                isBluetoothConnected = btConnected,
                connectedPeerName = peerName
            )
        }
    }

    private fun registerNsdService() {
        val manager = nsdManager ?: return
        unregisterNsdService()
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = NSD_SERVICE_NAME
            serviceType = NSD_SERVICE_TYPE
            port = WIFI_PORT
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatching {
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val manager = nsdManager ?: return
        val listener = registrationListener ?: return
        registrationListener = null
        runCatching { manager.unregisterService(listener) }
    }

    private fun startNsdDiscovery() {
        val manager = nsdManager ?: return
        stopNsdDiscovery()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType.contains("_velo") &&
                    service.serviceName.contains(NSD_SERVICE_NAME, ignoreCase = true)
                ) {
                    @Suppress("DEPRECATION")
                    runCatching {
                        manager.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val host = serviceInfo.host?.hostAddress ?: return
                                _bridgeState.update { it.copy(discoveredCarHost = host) }
                            }
                        })
                    }
                }
            }
            override fun onServiceLost(service: NsdServiceInfo) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        discoveryListener = listener
        runCatching {
            manager.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun stopNsdDiscovery() {
        val manager = nsdManager ?: return
        val listener = discoveryListener ?: return
        discoveryListener = null
        runCatching { manager.stopServiceDiscovery(listener) }
    }

    private fun stopAllTransports() {
        wifiServerJob?.cancel()
        btServerJob?.cancel()
        wifiClientJob?.cancel()
        btClientJob?.cancel()
        wifiServerJob = null
        btServerJob = null
        wifiClientJob = null
        btClientJob = null

        unregisterNsdService()
        stopNsdDiscovery()

        runCatching { wifiServerSocket?.close() }
        runCatching { btServerSocket?.close() }
        wifiServerSocket = null
        btServerSocket = null

        for (entry in activeWriters) {
            runCatching { entry.closeable.close() }
        }
        activeWriters.clear()

        _bridgeState.update {
            it.copy(
                isWifiServerListening = false,
                isBluetoothServerListening = false,
                isWifiConnected = false,
                isBluetoothConnected = false,
                connectedPeerName = null
            )
        }
    }

    private fun readLocalIpv4Addresses(): List<String> {
        return runCatching {
            NetworkInterface.getNetworkInterfaces()
                ?.toList()
                .orEmpty()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .mapNotNull { it.hostAddress }
                .distinct()
                .take(3)
        }.getOrDefault(emptyList())
    }

    fun release() {
        currentRole = CompanionDeviceRole.OFF
        stopAllTransports()
        scope.cancel()
    }
}
