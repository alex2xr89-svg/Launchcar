package com.velo.companion

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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
import java.io.Closeable
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.CopyOnWriteArrayList

data class PairedBtDevice(
    val name: String,
    val address: String
)

data class CompanionBridgeStatus(
    val isServiceRunning: Boolean = false,
    val isWifiConnected: Boolean = false,
    val isBluetoothConnected: Boolean = false,
    val connectedPeerName: String? = null,
    val discoveredCarHost: String? = null,
    val hasBluetoothPermission: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val pairedBtDevices: List<PairedBtDevice> = emptyList(),
    val packetsSent: Long = 0L
) {
    val isAnyConnected: Boolean get() = isWifiConnected || isBluetoothConnected
}

class CompanionBridgeClient(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private val _status = MutableStateFlow(CompanionBridgeStatus())
    val status: StateFlow<CompanionBridgeStatus> = _status.asStateFlow()

    private val _incomingCommands = MutableSharedFlow<VeloLinkPacket.RemoteCommand>(extraBufferCapacity = 8)
    val incomingCommands: SharedFlow<VeloLinkPacket.RemoteCommand> = _incomingCommands.asSharedFlow()

    private val _incomingSettings = MutableSharedFlow<VeloLinkPacket.SettingUpdate>(extraBufferCapacity = 64)
    val incomingSettings: SharedFlow<VeloLinkPacket.SettingUpdate> = _incomingSettings.asSharedFlow()

    private var activeConfig: CompanionConfig? = null
    private var running = false

    private var wifiJob: Job? = null
    private var btJob: Job? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private data class ActiveWriter(
        val isWifi: Boolean,
        val peerName: String?,
        val writer: BufferedWriter,
        val closeable: Closeable
    )

    private val writers = CopyOnWriteArrayList<ActiveWriter>()
    private val pendingChats = ArrayDeque<VeloLinkPacket.ChatNotification>()
    private var lastSentArtTrackKey: String = ""
    private var lastSentGpsTimeMs: Long = 0L
    private var lastSentBatteryTimeMs: Long = 0L
    private var cachedBatteryPacket: VeloLinkPacket.BatteryUpdate? = null

    fun hasBluetoothPermission(): Boolean {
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
        val btPerm = hasBluetoothPermission()
        val btEnabled = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)
        val paired = if (btPerm && btEnabled) {
            runCatching {
                bluetoothAdapter?.bondedDevices.orEmpty()
                    .map { device ->
                        PairedBtDevice(
                            name = device.name?.takeIf { it.isNotBlank() } ?: device.address,
                            address = device.address
                        )
                    }
                    .sortedBy { it.name.lowercase() }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        _status.update {
            it.copy(
                hasBluetoothPermission = btPerm,
                isBluetoothEnabled = btEnabled,
                pairedBtDevices = paired
            )
        }
    }

    fun startOrUpdate(config: CompanionConfig) {
        val normalizedHost = config.wifiHost.trim()
        val normalizedBt = config.btAddress.trim()
        val prev = activeConfig
        val transportChanged = !running ||
            prev?.wifiHost?.trim() != normalizedHost ||
            prev?.btAddress?.trim() != normalizedBt ||
            prev?.serviceEnabled != config.serviceEnabled

        activeConfig = config
        refreshAdapterAndDevices()

        if (!config.serviceEnabled) {
            stop()
            return
        }

        if (!transportChanged) return

        stopTransportsOnly()
        running = true
        _status.update { it.copy(isServiceRunning = true) }

        startNsdDiscovery()
        startWifiClientLoop(normalizedHost)
        startBluetoothClientLoop(normalizedBt)
    }

    fun stop() {
        running = false
        stopTransportsOnly()
        _status.update {
            it.copy(
                isServiceRunning = false,
                isWifiConnected = false,
                isBluetoothConnected = false,
                connectedPeerName = null
            )
        }
    }

    private fun startWifiClientLoop(configuredHost: String) {
        wifiJob = scope.launch {
            while (isActive && running) {
                val host = configuredHost.ifBlank { _status.value.discoveredCarHost.orEmpty() }
                if (host.isBlank()) {
                    delay(1500L)
                    continue
                }
                var socket: Socket? = null
                try {
                    socket = Socket()
                    socket.connect(InetSocketAddress(host, VeloLinkProtocol.WIFI_PORT), 3500)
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
    private fun startBluetoothClientLoop(btAddress: String) {
        if (!hasBluetoothPermission() || bluetoothAdapter?.isEnabled != true) return
        if (btAddress.isBlank()) return

        btJob = scope.launch {
            while (isActive && running) {
                var socket: BluetoothSocket? = null
                try {
                    val device: BluetoothDevice = bluetoothAdapter.getRemoteDevice(btAddress)
                    socket = device.createRfcommSocketToServiceRecord(VeloLinkProtocol.VELO_BT_UUID)
                    runCatching { bluetoothAdapter.cancelDiscovery() }
                    socket.connect()
                    lastSentArtTrackKey = ""
                    val peerName = runCatching { device.name }.getOrNull() ?: btAddress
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
        closeable: Closeable,
        isWifi: Boolean,
        peerName: String?
    ) {
        val entry = ActiveWriter(isWifi, peerName, writer, closeable)
        writers.add(entry)
        updateConnectionFlags()
        flushPendingOnConnect()

        try {
            while (true) {
                val line = input.readLine() ?: break
                if (line.isBlank()) continue
                val packet = VeloLinkProtocol.decode(line) ?: continue
                when (packet) {
                    is VeloLinkPacket.RemoteCommand -> _incomingCommands.tryEmit(packet)
                    is VeloLinkPacket.SettingUpdate -> _incomingSettings.tryEmit(packet)
                    else -> Unit
                }
            }
        } catch (_: Exception) {
            // Socket closed cleanly
        } finally {
            writers.remove(entry)
            runCatching { closeable.close() }
            updateConnectionFlags()
        }
    }

    private fun flushPendingOnConnect() {
        val cfg = activeConfig ?: return
        if (cfg.sendChat) {
            val toSend = mutableListOf<VeloLinkPacket.ChatNotification>()
            synchronized(pendingChats) {
                toSend.addAll(pendingChats)
                pendingChats.clear()
            }
            CompanionChatBridge.recent.value.take(6).reversed().forEach { item ->
                if (toSend.none { it.id == item.id }) {
                    toSend.add(item)
                }
            }
            toSend.forEach { sendPacket(it) }
        }
        if (cfg.sendBattery) {
            cachedBatteryPacket?.let { bat ->
                sendBatteryPacket(bat.copy(timestampMs = System.currentTimeMillis()), force = true)
            }
        }
        // Pull the stereo's current config so phone controls mirror reality immediately
        sendCommand(VeloLinkProtocol.ACTION_GET_CONFIG)
    }

    fun sendMediaSnapshot(
        media: PhoneMediaSnapshot,
        compactArtJpegProvider: () -> ByteArray?
    ) {
        if (!running || activeConfig?.sendMedia != true || writers.isEmpty()) return
        val title = media.trackTitle.orEmpty()
        val artist = media.trackArtist.orEmpty()
        val album = media.trackAlbum.orEmpty()
        val trackKey = "$artist|$title|$album"
        val artB64 = if (trackKey.isNotBlank() && trackKey != lastSentArtTrackKey) {
            val bytes = compactArtJpegProvider()
            lastSentArtTrackKey = trackKey
            if (bytes != null && bytes.isNotEmpty()) {
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } else {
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

    fun sendGpsSample(sample: PhoneGpsSample) {
        if (!running || activeConfig?.sendGps != true || writers.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastSentGpsTimeMs < 850L) return
        lastSentGpsTimeMs = now

        sendPacket(
            VeloLinkPacket.GpsUpdate(
                latitude = sample.latitude,
                longitude = sample.longitude,
                speedKmh = sample.speedKmh,
                accuracyMeters = sample.accuracyMeters,
                timestampMs = System.currentTimeMillis()
            )
        )
    }

    fun sendChatNotification(item: VeloLinkPacket.ChatNotification) {
        if (!running || activeConfig?.sendChat != true) return
        if (writers.isEmpty()) {
            synchronized(pendingChats) {
                if (pendingChats.none { it.id == item.id }) {
                    if (pendingChats.size >= 12) pendingChats.removeFirst()
                    pendingChats.addLast(item)
                }
            }
            return
        }
        sendPacket(item)
    }

    fun updateBatteryStatus(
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
        val prev = cachedBatteryPacket
        val changed = prev == null ||
            prev.percent != packet.percent ||
            prev.isCharging != packet.isCharging ||
            prev.pluggedSource != packet.pluggedSource
        cachedBatteryPacket = packet

        if (!running || activeConfig?.sendBattery != true) return
        sendBatteryPacket(packet, force = force || changed)
    }

    private fun sendBatteryPacket(packet: VeloLinkPacket.BatteryUpdate, force: Boolean) {
        val targetWriters = writers.filter { it.isWifi }.ifEmpty { writers.toList() }
        if (targetWriters.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastSentBatteryTimeMs < 5000L) return
        lastSentBatteryTimeMs = now
        sendPacketToWriters(packet, targetWriters)
    }

    fun sendSetting(key: String, value: String) {
        if (writers.isEmpty()) return
        sendPacket(VeloLinkPacket.SettingUpdate(key = key, value = value))
    }

    fun sendSettingsBatch(pairs: List<Pair<String, String>>) {
        val targetWriters = writers.toList()
        if (targetWriters.isEmpty() || pairs.isEmpty()) return
        val lines = pairs.map { (k, v) -> VeloLinkProtocol.encode(VeloLinkPacket.SettingUpdate(k, v)) }
        scope.launch {
            var delivered = 0L
            for (entry in targetWriters) {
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
                    writers.remove(entry)
                    runCatching { entry.closeable.close() }
                }
            }
            if (delivered > 0L) {
                _status.update { it.copy(packetsSent = it.packetsSent + lines.size) }
            } else {
                updateConnectionFlags()
            }
        }
    }

    fun sendCommand(action: String, valueMs: Long = 0L) {
        if (writers.isEmpty()) return
        sendPacket(VeloLinkPacket.RemoteCommand(action = action, valueMs = valueMs))
    }

    private fun sendPacket(packet: VeloLinkPacket) {
        val targetWriters = writers.toList()
        if (targetWriters.isEmpty()) return
        sendPacketToWriters(packet, targetWriters)
    }

    private fun sendPacketToWriters(packet: VeloLinkPacket, targetWriters: List<ActiveWriter>) {
        if (targetWriters.isEmpty()) return
        val line = VeloLinkProtocol.encode(packet)
        scope.launch {
            var deliveredAny = false
            for (entry in targetWriters) {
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
                    writers.remove(entry)
                    runCatching { entry.closeable.close() }
                }
            }
            if (deliveredAny) {
                _status.update { it.copy(packetsSent = it.packetsSent + 1) }
            } else {
                updateConnectionFlags()
            }
        }
    }

    private fun updateConnectionFlags() {
        val wifi = writers.any { it.isWifi }
        val bt = writers.any { !it.isWifi }
        val peer = writers.firstOrNull { !it.peerName.isNullOrBlank() }?.peerName
        _status.update {
            it.copy(
                isWifiConnected = wifi,
                isBluetoothConnected = bt,
                connectedPeerName = peer
            )
        }
    }

    private fun startNsdDiscovery() {
        val manager = nsdManager ?: return
        stopNsdDiscovery()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType.contains("_velo") &&
                    service.serviceName.contains(VeloLinkProtocol.NSD_SERVICE_NAME, ignoreCase = true)
                ) {
                    @Suppress("DEPRECATION")
                    runCatching {
                        manager.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val host = serviceInfo.host?.hostAddress ?: return
                                _status.update { it.copy(discoveredCarHost = host) }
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
            manager.discoverServices(VeloLinkProtocol.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun stopNsdDiscovery() {
        val manager = nsdManager ?: return
        val listener = discoveryListener ?: return
        discoveryListener = null
        runCatching { manager.stopServiceDiscovery(listener) }
    }

    private fun stopTransportsOnly() {
        wifiJob?.cancel()
        btJob?.cancel()
        wifiJob = null
        btJob = null
        stopNsdDiscovery()
        for (entry in writers) {
            runCatching { entry.closeable.close() }
        }
        writers.clear()
    }
}
