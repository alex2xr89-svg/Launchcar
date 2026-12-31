package com.example.launcher

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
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
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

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

enum class PeerWifiState {
    IDLE,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE,
    UNSUPPORTED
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
    val isCloudConnected: Boolean = false,
    val isNsdRegistered: Boolean = false,
    val isNsdDiscovering: Boolean = false,
    val connectedPeerName: String? = null,
    val localBluetoothName: String? = null,
    val localIpAddresses: List<String> = emptyList(),
    val isLocalHotspotActive: Boolean = false,
    val localHotspotIp: String? = null,
    val wifiGatewayIp: String? = null,
    val hotspotDiagStatus: String? = null,
    val peerWifiState: PeerWifiState = PeerWifiState.IDLE,
    val peerWifiSsid: String? = null,
    val peerWifiMessage: String? = null,
    val discoveredCarHost: String? = null,
    val pairedBluetoothDevices: List<PairedBluetoothDeviceInfo> = emptyList(),
    val lastWifiError: String? = null,
    val lastBtError: String? = null,
    val packetsSent: Long = 0L,
    val packetsReceived: Long = 0L
) {
    val isAnyLinkConnected: Boolean get() = isWifiConnected || isBluetoothConnected || isCloudConnected
}

/**
 * Dual-transport (Bluetooth Classic RFCOMM + Wi-Fi TCP/NSD) companion bridge.
 * Designed for low RAM: 4 KB socket buffers, single-track art deduplication, zero idle polling.
 */
class CompanionBridgeRepository(private val context: Context) {

    companion object {
        private const val TAG = "VeloLinkBridge"
        const val WIFI_PORT = 47471
        const val HOTSPOT_BEACON_PORT = 47472
        const val NSD_SERVICE_TYPE = "_velo._tcp."
        const val NSD_SERVICE_NAME = "VeloAuto"
        val VELO_BT_UUID: UUID = UUID.fromString("a9c6d2e0-7c4b-4b88-9b7a-5e2b8f64c101")

        private val serverSocketLock = Any()
        @Volatile private var activeGlobalWifiServerSocket: ServerSocket? = null
        @Volatile private var activeGlobalBtServerSocket: BluetoothServerSocket? = null

        internal fun isSelfOrLoopbackHost(host: String, localIps: List<String>): Boolean {
            val h = host.trim()
            return h.isEmpty() || h.startsWith("127.") || h == "::1" || h == "localhost" || h in localIps
        }

        internal fun isHotspotInterfaceName(interfaceName: String): Boolean {
            val name = interfaceName.lowercase()
            return name.startsWith("ap") ||
                name.startsWith("softap") ||
                name.startsWith("swlan") ||
                name.startsWith("uap") ||
                name.startsWith("p2p")
        }

        internal fun pickLocalHotspotCandidateIp(interfaceIps: List<Pair<String, String>>): String? {
            val explicit = interfaceIps.firstOrNull { (name, ip) ->
                isHotspotInterfaceName(name) && isPrivateLanIpv4(ip)
            }?.second
            if (explicit != null) return explicit

            // Fallback for Android car head units whose SoftAP uses wlan0/wlan1/etc.
            // with the standard gateway address ending in ".1".
            return interfaceIps.firstOrNull { (name, ip) ->
                val lower = name.lowercase()
                val excluded = lower.startsWith("rmnet") || lower.startsWith("ccmni") ||
                    lower.startsWith("tun") || lower.startsWith("ppp") || lower.startsWith("lo")
                !excluded && isPrivateLanIpv4(ip) && ip.endsWith(".1")
            }?.second
        }

        internal fun rankIpv4Interface(interfaceName: String, ip: String): Int {
            val name = interfaceName.lowercase()
            val ifaceScore = when {
                isHotspotInterfaceName(name) -> 0
                name.startsWith("wlan") || name.startsWith("wifi") -> 1
                name.startsWith("p2p") || name.startsWith("rndis") || name.startsWith("usb") -> 2
                name.startsWith("eth") -> 3
                name.startsWith("tun") || name.startsWith("ppp") -> 8
                name.startsWith("rmnet") || name.startsWith("ccmni") -> 9
                else -> 5
            }
            val ipScore = when {
                ip.startsWith("192.168.") -> 0
                ip.startsWith("10.") -> 1
                ip.startsWith("172.") -> 2
                else -> 4
            }
            return ifaceScore * 10 + ipScore
        }

        internal fun parseHostAndPort(raw: String, defaultPort: Int = WIFI_PORT): Pair<String, Int>? {
            var cleaned = raw.trim()
            if (cleaned.isEmpty()) return null
            cleaned = cleaned
                .removePrefix("http://")
                .removePrefix("https://")
                .removePrefix("tcp://")
                .substringBefore("/")
                .trim()
            if (cleaned.isEmpty()) return null

            val lastColon = cleaned.lastIndexOf(':')
            return if (lastColon > 0 && lastColon < cleaned.length - 1 && cleaned.indexOf(':') == lastColon) {
                val hostPart = cleaned.substring(0, lastColon).trim()
                val portPart = cleaned.substring(lastColon + 1).trim().toIntOrNull()
                if (hostPart.isEmpty()) {
                    null
                } else {
                    val safePort = portPart?.takeIf { it in 1..65535 } ?: defaultPort
                    hostPart to safePort
                }
            } else {
                cleaned.trimEnd(':') to defaultPort
            }
        }

        internal fun isPrivateLanIpv4(ip: String): Boolean {
            val parts = ip.trim().split('.')
            if (parts.size != 4) return false
            val nums = parts.map { it.toIntOrNull() ?: return false }
            if (nums.any { it !in 0..255 }) return false
            return nums[0] == 10 ||
                (nums[0] == 192 && nums[1] == 168) ||
                (nums[0] == 172 && nums[1] in 16..31)
        }

        internal fun inferGatewayFromLocalIp(ip: String): String? {
            if (!isPrivateLanIpv4(ip)) return null
            val parts = ip.trim().split('.')
            if (parts.size != 4) return null
            val last = parts[3].toIntOrNull() ?: return null
            if (last == 1) return null
            return "${parts[0]}.${parts[1]}.${parts[2]}.1"
        }

        internal fun buildHotspotSubnetCandidates(
            hotspotIp: String,
            preferredClientIp: String? = null
        ): List<String> {
            if (!isPrivateLanIpv4(hotspotIp)) return emptyList()
            val parts = hotspotIp.trim().split('.')
            if (parts.size != 4) return emptyList()
            val ownLast = parts[3].toIntOrNull() ?: return emptyList()
            val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
            val candidates = ArrayList<String>(254)
            val cleanPreferred = preferredClientIp?.trim()
            if (!cleanPreferred.isNullOrBlank() &&
                isPrivateLanIpv4(cleanPreferred) &&
                cleanPreferred.startsWith("$prefix.") &&
                cleanPreferred != hotspotIp.trim()
            ) {
                candidates.add(cleanPreferred)
            }
            for (host in 2..254) {
                if (host == ownLast) continue
                val ip = "$prefix.$host"
                if (ip != cleanPreferred) {
                    candidates.add(ip)
                }
            }
            if (ownLast != 1) {
                val ip1 = "$prefix.1"
                if (ip1 != cleanPreferred) candidates.add(ip1)
            }
            return candidates
        }

        internal fun parseHotspotBeaconPort(payload: String, defaultPort: Int = WIFI_PORT): Int {
            val map = VeloLinkProtocol.parseFlatJson(payload) ?: return defaultPort
            val parsed = map["port"]?.toIntOrNull() ?: return defaultPort
            return parsed.takeIf { it in 1..65535 } ?: defaultPort
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var multicastLock: WifiManager.MulticastLock? = null
    private val nsdResolving = AtomicBoolean(false)
    private var monitorsRegistered = false

    private val btStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
            if (state == BluetoothAdapter.STATE_ON) {
                retryTransports(forceRestart = false)
            } else if (state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF) {
                refreshAdapterAndDevices()
            }
        }
    }

    private var lastRegisteredNsdIp: String? = null
    private var lastRegisteredNsdNetworkHandle: Long = 0L

    private val wifiNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            handleNetworkUpdated(network)
        }

        override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
            handleNetworkUpdated(network)
        }

        override fun onLost(network: Network) {
            if (lastRegisteredNsdNetworkHandle == network.networkHandle) {
                lastRegisteredNsdNetworkHandle = 0L
                lastRegisteredNsdIp = null
            }
            refreshAdapterAndDevices()
        }
    }

    private fun handleNetworkUpdated(network: Network) {
        scope.launch {
            delay(400L)
            if (currentRole == CompanionDeviceRole.OFF) return@launch
            refreshAdapterAndDevices()
            if (currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                val primaryIp = _bridgeState.value.localIpAddresses.firstOrNull()
                val networkChanged = network.networkHandle != lastRegisteredNsdNetworkHandle
                val ipChanged = primaryIp != null && primaryIp != lastRegisteredNsdIp
                if (!_bridgeState.value.isNsdRegistered || networkChanged || ipChanged) {
                    registerNsdService(preferredNetwork = network)
                }
                if (!_bridgeState.value.isWifiConnected) {
                    startCarHotspotClientLoop()
                }
            } else if (currentRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                if (!_bridgeState.value.isNsdDiscovering) {
                    startNsdDiscovery()
                }
                if (wifiServerJob?.isActive != true) {
                    startWifiReceiver()
                }
                if (!_bridgeState.value.isWifiConnected) {
                    startWifiClientLoop()
                }
            }
            ensureMissingTransports()
        }
    }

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
    private var carHotspotClientJob: Job? = null
    private var hotspotBeaconJob: Job? = null
    private var btClientJob: Job? = null
    private var nsdRetryJob: Job? = null
    @Volatile
    private var confirmedHotspotGateway: String? = null
    @Volatile
    private var lastHotspotClientIp: String? = null
    @Volatile
    private var udpBeaconsReceived: Int = 0
    @Volatile
    private var hotspotBeaconSocket: DatagramSocket? = null
    @Volatile
    private var peerWifiNetwork: Network? = null
    private var peerWifiCallback: ConnectivityManager.NetworkCallback? = null

    private var wifiServerSocket: ServerSocket? = null
    private var btServerSocket: BluetoothServerSocket? = null
    private var preferInsecureBtListen: Boolean = false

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

    private fun registerSystemMonitors() {
        if (monitorsRegistered) return
        monitorsRegistered = true
        runCatching {
            val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
            ContextCompat.registerReceiver(
                context,
                btStateReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        runCatching {
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, wifiNetworkCallback)
        }
    }

    private fun unregisterSystemMonitors() {
        if (!monitorsRegistered) return
        monitorsRegistered = false
        runCatching { context.unregisterReceiver(btStateReceiver) }
        runCatching { connectivityManager?.unregisterNetworkCallback(wifiNetworkCallback) }
    }

    @SuppressLint("MissingPermission")
    fun refreshAdapterAndDevices() {
        val btPerm = hasBluetoothPermissions()
        val btEnabled = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)
        val localBtName = if (btPerm && btEnabled) {
            runCatching { bluetoothAdapter?.name?.takeIf { it.isNotBlank() } }.getOrNull()
        } else {
            null
        }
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
        val hotspotIp = readLocalHotspotIp()
        val gatewayIp = findWifiGatewayWithNetwork()?.second
        _bridgeState.update {
            it.copy(
                hasBluetoothPermission = btPerm,
                isBluetoothAdapterEnabled = btEnabled,
                isBluetoothServerListening = if (btPerm && btEnabled) it.isBluetoothServerListening else false,
                localBluetoothName = localBtName,
                pairedBluetoothDevices = paired,
                localIpAddresses = ips,
                isLocalHotspotActive = hotspotIp != null,
                localHotspotIp = hotspotIp,
                wifiGatewayIp = gatewayIp
            )
        }
    }

    fun configure(
        role: CompanionDeviceRole,
        wifiHost: String,
        bluetoothAddress: String
    ) {
        registerSystemMonitors()
        val normalizedHost = wifiHost.trim()
        val normalizedBt = bluetoothAddress.trim()
        val changed = role != currentRole ||
            normalizedHost != targetWifiHost ||
            normalizedBt != targetBtAddress

        currentRole = role
        targetWifiHost = normalizedHost
        targetBtAddress = normalizedBt

        refreshAdapterAndDevices()

        if (!changed && role != CompanionDeviceRole.OFF) {
            // Even when settings did not change, ensure transports whose permissions or adapters
            // became available after startup are started.
            ensureMissingTransports()
            return
        }

        stopAllTransports()
        if (role != CompanionDeviceRole.PHONE_TRANSMITTER) {
            disconnectPeerHotspot()
        }
        _bridgeState.update {
            it.copy(
                role = role,
                lastWifiError = null,
                lastBtError = null
            )
        }

        startTransportsForCurrentRole()
    }

    fun retryTransports(forceRestart: Boolean = false) {
        registerSystemMonitors()
        refreshAdapterAndDevices()
        if (currentRole == CompanionDeviceRole.OFF) return
        if (forceRestart) {
            stopAllTransports()
            _bridgeState.update {
                it.copy(
                    lastWifiError = null,
                    lastBtError = null
                )
            }
            startTransportsForCurrentRole()
        } else {
            ensureMissingTransports()
        }
    }

    private fun startTransportsForCurrentRole() {
        when (currentRole) {
            CompanionDeviceRole.CAR_RECEIVER -> {
                acquireMulticastLock()
                startWifiReceiver()
                startHotspotBeaconListener()
                startCarHotspotClientLoop()
                startBluetoothReceiver()
            }
            CompanionDeviceRole.PHONE_TRANSMITTER -> {
                acquireMulticastLock()
                startNsdDiscovery()
                startWifiReceiver()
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

    private fun ensureMissingTransports() {
        when (currentRole) {
            CompanionDeviceRole.CAR_RECEIVER -> {
                acquireMulticastLock()
                if (wifiServerJob?.isActive != true) {
                    startWifiReceiver()
                } else if (!_bridgeState.value.isNsdRegistered) {
                    registerNsdService()
                }
                if (hotspotBeaconJob?.isActive != true) {
                    startHotspotBeaconListener()
                }
                if (carHotspotClientJob?.isActive != true) {
                    startCarHotspotClientLoop()
                }
                if (btServerJob?.isActive != true) {
                    startBluetoothReceiver()
                }
            }
            CompanionDeviceRole.PHONE_TRANSMITTER -> {
                acquireMulticastLock()
                if (!_bridgeState.value.isNsdDiscovering) {
                    startNsdDiscovery()
                }
                if (wifiServerJob?.isActive != true) {
                    startWifiReceiver()
                }
                if (wifiClientJob?.isActive != true) {
                    startWifiClientLoop()
                }
                if (btClientJob?.isActive != true &&
                    hasBluetoothPermissions() &&
                    bluetoothAdapter?.isEnabled == true &&
                    targetBtAddress.isNotBlank()
                ) {
                    startBluetoothClientLoop()
                }
            }
            CompanionDeviceRole.OFF -> Unit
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
        if (currentRole == CompanionDeviceRole.CAR_RECEIVER) {
            registerNsdService()
        }
        wifiServerJob?.cancel()
        wifiServerJob = scope.launch {
            var bindAttempts = 0
            while (isActive && currentRole != CompanionDeviceRole.OFF) {
                var server: ServerSocket? = null
                try {
                    synchronized(serverSocketLock) {
                        val stale = activeGlobalWifiServerSocket
                        if (stale != null) {
                            activeGlobalWifiServerSocket = null
                            runCatching { stale.close() }
                        }
                    }
                    if (!isActive || currentRole == CompanionDeviceRole.OFF) break
                    val created = ServerSocket().apply {
                        reuseAddress = true
                        val ipv4Any = runCatching { InetAddress.getByName("0.0.0.0") }.getOrNull()
                        if (ipv4Any != null) {
                            bind(InetSocketAddress(ipv4Any, WIFI_PORT))
                        } else {
                            bind(InetSocketAddress(WIFI_PORT))
                        }
                    }
                    val keepSocket = synchronized(serverSocketLock) {
                        if (!isActive || currentRole == CompanionDeviceRole.OFF) {
                            false
                        } else {
                            activeGlobalWifiServerSocket?.let { old -> runCatching { old.close() } }
                            activeGlobalWifiServerSocket = created
                            wifiServerSocket = created
                            true
                        }
                    }
                    if (!keepSocket) {
                        runCatching { created.close() }
                        break
                    }
                    server = created
                    bindAttempts = 0
                    _bridgeState.update {
                        it.copy(
                            isWifiServerListening = true,
                            lastWifiError = null,
                            localIpAddresses = readLocalIpv4Addresses()
                        )
                    }
                    while (isActive && currentRole != CompanionDeviceRole.OFF) {
                        val socket = server.accept().apply {
                            runCatching {
                                tcpNoDelay = true
                                keepAlive = true
                            }
                        }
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
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isActive && currentRole != CompanionDeviceRole.OFF) {
                        val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                        val isAddrInUse = msg.contains("EADDRINUSE", ignoreCase = true) ||
                            msg.contains("Address already in use", ignoreCase = true)
                        Log.w(TAG, "Wi-Fi server error on port $WIFI_PORT: $msg")
                        _bridgeState.update {
                            it.copy(
                                isWifiServerListening = false,
                                lastWifiError = if (isAddrInUse) {
                                    "Wi-Fi :$WIFI_PORT ocupado por otra app o instancia (EADDRINUSE)"
                                } else {
                                    "Wi-Fi :$WIFI_PORT — $msg"
                                }
                            )
                        }
                        bindAttempts++
                        delay(if (isAddrInUse && bindAttempts == 1) 600L else 2000L)
                    }
                } finally {
                    val toClose = server
                    if (toClose != null) {
                        runCatching { toClose.close() }
                        synchronized(serverSocketLock) {
                            if (activeGlobalWifiServerSocket === toClose) {
                                activeGlobalWifiServerSocket = null
                            }
                            if (wifiServerSocket === toClose) {
                                wifiServerSocket = null
                            }
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBluetoothReceiver() {
        btServerJob?.cancel()
        if (!hasBluetoothPermissions()) {
            _bridgeState.update {
                it.copy(
                    isBluetoothServerListening = false,
                    lastBtError = "Falta permiso Bluetooth cercano."
                )
            }
            return
        }
        if (bluetoothAdapter == null) {
            _bridgeState.update {
                it.copy(
                    isBluetoothServerListening = false,
                    lastBtError = "Este dispositivo no tiene Bluetooth."
                )
            }
            return
        }
        if (bluetoothAdapter.isEnabled != true) {
            _bridgeState.update {
                it.copy(
                    isBluetoothServerListening = false,
                    lastBtError = "Bluetooth está apagado."
                )
            }
            return
        }
        btServerJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                if (!hasBluetoothPermissions() || bluetoothAdapter.isEnabled != true) {
                    _bridgeState.update {
                        it.copy(
                            isBluetoothServerListening = false,
                            lastBtError = if (!hasBluetoothPermissions()) {
                                "Falta permiso Bluetooth cercano."
                            } else {
                                "Bluetooth está apagado."
                            }
                        )
                    }
                    break
                }
                var server: BluetoothServerSocket? = null
                val usedInsecure = preferInsecureBtListen
                try {
                    synchronized(serverSocketLock) {
                        val stale = activeGlobalBtServerSocket
                        if (stale != null) {
                            activeGlobalBtServerSocket = null
                            runCatching { stale.close() }
                        }
                    }
                    if (!isActive || currentRole != CompanionDeviceRole.CAR_RECEIVER) break
                    val created = if (usedInsecure) {
                        try {
                            bluetoothAdapter.listenUsingInsecureRfcommWithServiceRecord("VeloLink", VELO_BT_UUID)
                        } catch (insecureErr: Exception) {
                            Log.w(TAG, "Insecure RFCOMM listen failed; falling back to secure RFCOMM.", insecureErr)
                            preferInsecureBtListen = false
                            bluetoothAdapter.listenUsingRfcommWithServiceRecord("VeloLink", VELO_BT_UUID)
                        }
                    } else {
                        try {
                            bluetoothAdapter.listenUsingRfcommWithServiceRecord("VeloLink", VELO_BT_UUID)
                        } catch (secureErr: Exception) {
                            Log.w(TAG, "Secure RFCOMM listen failed; falling back to insecure RFCOMM.", secureErr)
                            preferInsecureBtListen = true
                            bluetoothAdapter.listenUsingInsecureRfcommWithServiceRecord("VeloLink", VELO_BT_UUID)
                        }
                    }
                    val keepBt = synchronized(serverSocketLock) {
                        if (!isActive || currentRole != CompanionDeviceRole.CAR_RECEIVER) {
                            false
                        } else {
                            activeGlobalBtServerSocket?.let { old -> runCatching { old.close() } }
                            activeGlobalBtServerSocket = created
                            btServerSocket = created
                            true
                        }
                    }
                    if (!keepBt) {
                        runCatching { created.close() }
                        break
                    }
                    server = created
                    _bridgeState.update {
                        it.copy(
                            isBluetoothServerListening = true,
                            lastBtError = null
                        )
                    }
                    Log.d(TAG, "Bluetooth server listening (insecure=$usedInsecure)")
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
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                        val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                        Log.w(TAG, "Bluetooth server error (insecure=$usedInsecure): $msg; toggling mode")
                        preferInsecureBtListen = !usedInsecure
                        _bridgeState.update {
                            it.copy(
                                isBluetoothServerListening = false,
                                lastBtError = "BT — $msg"
                            )
                        }
                        delay(2000L)
                    }
                } finally {
                    val toClose = server
                    if (toClose != null) {
                        runCatching { toClose.close() }
                        synchronized(serverSocketLock) {
                            if (activeGlobalBtServerSocket === toClose) {
                                activeGlobalBtServerSocket = null
                            }
                            if (btServerSocket === toClose) {
                                btServerSocket = null
                            }
                        }
                    }
                }
            }
        }
    }

    private fun startWifiClientLoop() {
        wifiClientJob?.cancel()
        wifiClientJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                if (_bridgeState.value.isWifiConnected) {
                    delay(2000L)
                    continue
                }
                val wifiGatewayInfo = findWifiGatewayWithNetwork()
                val rawTarget = targetWifiHost
                    .ifBlank { _bridgeState.value.discoveredCarHost.orEmpty() }
                    .ifBlank { wifiGatewayInfo?.second.orEmpty() }
                val target = parseHostAndPort(rawTarget, WIFI_PORT)
                if (target == null) {
                    delay(1500L)
                    continue
                }
                val (host, port) = target
                if (isSelfOrLoopbackHost(host, readLocalIpv4Addresses())) {
                    delay(2000L)
                    continue
                }
                // Bind private LAN/hotspot connections directly to the Wi-Fi network
                // so Android keeps 4G/5G mobile data active for Spotify/WhatsApp/Maps
                // (just like Wireless Android Auto) while routing Velo Link over Wi-Fi.
                val wifiNetwork = if (isPrivateLanIpv4(host)) wifiGatewayInfo?.first else null
                var socket: Socket? = null
                try {
                    socket = runCatching {
                        wifiNetwork?.socketFactory?.createSocket()
                    }.getOrNull() ?: Socket()
                    if (wifiNetwork != null) {
                        runCatching { wifiNetwork.bindSocket(socket) }
                    }
                    socket.apply {
                        tcpNoDelay = true
                        keepAlive = true
                    }
                    socket.connect(InetSocketAddress(host, port), 3500)
                    lastSentArtTrackKey = ""
                    _bridgeState.update { it.copy(lastWifiError = null) }
                    handleSocketSession(
                        input = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8), 4096),
                        writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), 4096),
                        closeable = socket,
                        isWifi = true,
                        peerName = host
                    )
                } catch (e: CancellationException) {
                    runCatching { socket?.close() }
                    throw e
                } catch (e: Exception) {
                    runCatching { socket?.close() }
                    if (isActive && currentRole == CompanionDeviceRole.PHONE_TRANSMITTER && !_bridgeState.value.isWifiConnected) {
                        val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                        _bridgeState.update { it.copy(lastWifiError = "No conecta a $host:$port ($msg)") }
                    }
                }
                delay(2500L)
            }
        }
    }

    /**
     * Listens for UDP "velo_hello" beacons on HOTSPOT_BEACON_PORT (47472) from Velo Link.
     * When the car stereo's SoftAP firewall blocks incoming TCP 47471 from clients,
     * the stereo can still connect OUT to the phone's IP:47471 immediately on receipt.
     */
    private fun startHotspotBeaconListener() {
        hotspotBeaconJob?.cancel()
        hotspotBeaconJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                var udp: DatagramSocket? = null
                try {
                    udp = DatagramSocket(null).apply {
                        reuseAddress = true
                        broadcast = true
                        bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), HOTSPOT_BEACON_PORT))
                    }
                    hotspotBeaconSocket = udp
                    _bridgeState.update {
                        if (it.isWifiConnected) it
                        else it.copy(hotspotDiagStatus = "Escuchando baliza UDP $HOTSPOT_BEACON_PORT")
                    }
                    val buf = ByteArray(512)
                    while (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                        val packet = DatagramPacket(buf, buf.size)
                        udp.receive(packet)
                        val senderIp = packet.address?.hostAddress?.trim().orEmpty()
                        if (senderIp.isBlank() || !isPrivateLanIpv4(senderIp)) continue
                        if (isSelfOrLoopbackHost(senderIp, readLocalIpv4Addresses())) continue
                        val payload = String(packet.data, packet.offset, packet.length, StandardCharsets.UTF_8)
                        udpBeaconsReceived++
                        if (!payload.contains("velo_hello", ignoreCase = true)) continue
                        val port = parseHotspotBeaconPort(payload, WIFI_PORT)
                        lastHotspotClientIp = senderIp
                        Log.d(TAG, "Received hotspot beacon from $senderIp:$port")
                        _bridgeState.update {
                            if (it.isWifiConnected) it
                            else it.copy(hotspotDiagStatus = "Baliza #$udpBeaconsReceived de $senderIp:$port → conectando…")
                        }
                        if (!_bridgeState.value.isWifiConnected) {
                            launch {
                                tryConnectReverseToPeer(senderIp, port, timeoutMs = 2500, wifiNetwork = null)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                        val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                        Log.d(TAG, "UDP beacon listener paused: $msg")
                        _bridgeState.update {
                            if (it.isWifiConnected) it
                            else it.copy(hotspotDiagStatus = "UDP $HOTSPOT_BEACON_PORT error: $msg")
                        }
                        delay(4000L)
                    }
                } finally {
                    if (hotspotBeaconSocket === udp) hotspotBeaconSocket = null
                    runCatching { udp?.close() }
                }
            }
        }
    }

    private suspend fun tryConnectReverseToPeer(
        host: String,
        port: Int,
        timeoutMs: Int,
        wifiNetwork: Network?,
        reportFailure: Boolean = true
    ): Boolean {
        if (!isPrivateLanIpv4(host)) return false
        if (_bridgeState.value.isWifiConnected) return true
        var socket: Socket? = null
        return try {
            socket = runCatching {
                wifiNetwork?.socketFactory?.createSocket()
            }.getOrNull() ?: Socket()
            if (wifiNetwork != null) {
                runCatching { wifiNetwork.bindSocket(socket) }
            }
            socket.apply {
                tcpNoDelay = true
                keepAlive = true
            }
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            useConnectedReverseSocket(socket, host, port)
            true
        } catch (e: CancellationException) {
            runCatching { socket?.close() }
            throw e
        } catch (e: Exception) {
            runCatching { socket?.close() }
            if (reportFailure && currentRole != CompanionDeviceRole.OFF && !_bridgeState.value.isWifiConnected) {
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                _bridgeState.update {
                    it.copy(hotspotDiagStatus = "No conecta a $host:$port ($msg)")
                }
            }
            false
        }
    }

    private fun useConnectedReverseSocket(socket: Socket, host: String, port: Int) {
        lastHotspotClientIp = host
        _bridgeState.update {
            it.copy(
                lastWifiError = null,
                hotspotDiagStatus = "Enlazado inverso a $host:$port"
            )
        }
        Log.d(TAG, "Reverse-connected to hotspot peer $host:$port")
        handleSocketSession(
            input = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8), 4096),
            writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), 4096),
            closeable = socket,
            isWifi = true,
            peerName = host
        )
    }

    /**
     * Sweeps the SoftAP /24 subnet gently and keeps the exact winning Socket open
     * (never opening and immediately closing a probe socket, which can disrupt
     * single-accept ServerSocket loops on companion apps).
     */
    private suspend fun sweepAndConnectHotspotSubnet(hotspotIp: String): Boolean = coroutineScope {
        val candidates = buildHotspotSubnetCandidates(hotspotIp, lastHotspotClientIp)
        if (candidates.isEmpty()) return@coroutineScope false
        val subnetLabel = hotspotIp.substringBeforeLast('.') + ".x"
        _bridgeState.update {
            if (it.isWifiConnected) it
            else it.copy(hotspotDiagStatus = "Buscando Velo Link en $subnetLabel… ($udpBeaconsReceived UDP)")
        }
        var refusedIp: String? = null
        var firstError: String? = null
        for (chunk in candidates.chunked(24)) {
            if (!isActive || currentRole != CompanionDeviceRole.CAR_RECEIVER || _bridgeState.value.isWifiConnected) {
                return@coroutineScope false
            }
            val outcomes = chunk.map { ip ->
                async(Dispatchers.IO) {
                    var s: Socket? = null
                    try {
                        s = Socket().apply {
                            tcpNoDelay = true
                            keepAlive = true
                        }
                        s.connect(InetSocketAddress(ip, WIFI_PORT), 550)
                        Triple(ip, s, null as String?)
                    } catch (e: CancellationException) {
                        runCatching { s?.close() }
                        throw e
                    } catch (e: Exception) {
                        runCatching { s?.close() }
                        val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                        Triple(ip, null as Socket?, msg)
                    }
                }
            }.awaitAll()
            val winners = outcomes.filter { it.second != null }
            if (winners.isNotEmpty()) {
                val winner = winners.first()
                for (extra in winners.drop(1)) {
                    runCatching { extra.second?.close() }
                }
                val winnerSocket = winner.second ?: return@coroutineScope false
                if (!_bridgeState.value.isWifiConnected) {
                    useConnectedReverseSocket(winnerSocket, winner.first, WIFI_PORT)
                    return@coroutineScope true
                } else {
                    runCatching { winnerSocket.close() }
                    return@coroutineScope true
                }
            }
            for ((ip, _, err) in outcomes) {
                if (err == null) continue
                if (firstError == null) firstError = err
                if (refusedIp == null &&
                    (err.contains("ECONNREFUSED", ignoreCase = true) ||
                        err.contains("Connection refused", ignoreCase = true))
                ) {
                    refusedIp = ip
                }
            }
        }
        if (refusedIp != null) {
            lastHotspotClientIp = refusedIp
        }
        _bridgeState.update {
            if (it.isWifiConnected) {
                it
            } else {
                val detail = when {
                    refusedIp != null ->
                        "Respondió $refusedIp pero :$WIFI_PORT está cerrado (ECONNREFUSED · $udpBeaconsReceived UDP)"
                    !firstError.isNullOrBlank() ->
                        "Sin respuesta en $subnetLabel ($udpBeaconsReceived UDP · $firstError)"
                    else ->
                        "Sin respuesta :$WIFI_PORT en $subnetLabel ($udpBeaconsReceived UDP)"
                }
                it.copy(hotspotDiagStatus = detail)
            }
        }
        false
    }

    /**
     * Reverse-connect loop for the car head unit:
     * 1) If the stereo is a Wi-Fi client on the phone's hotspot, dial the gateway directly.
     * 2) If the stereo is the hotspot host (SoftAP, e.g. 192.168.43.1 on ap0/swlan0/wlan0),
     *    sweep the /24 subnet gently and connect OUT directly to Velo Link (bypassing
     *    head-unit incoming hotspot firewalls that silently drop client->stereo TCP 47471).
     */
    private fun startCarHotspotClientLoop() {
        carHotspotClientJob?.cancel()
        carHotspotClientJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                if (_bridgeState.value.isWifiConnected) {
                    delay(2500L)
                    continue
                }
                val wifiTarget = findWifiGatewayWithNetwork()
                val gateway = wifiTarget?.second
                if (!gateway.isNullOrBlank()) {
                    val connected = tryConnectReverseToPeer(
                        host = gateway,
                        port = WIFI_PORT,
                        timeoutMs = 2200,
                        wifiNetwork = wifiTarget.first,
                        reportFailure = false
                    )
                    if (connected) {
                        confirmedHotspotGateway = gateway
                    }
                    val retryMs = if (confirmedHotspotGateway == gateway) 2000L else 6000L
                    delay(retryMs)
                    continue
                }
                confirmedHotspotGateway = null
                val hotspotIp = readLocalHotspotIp()
                if (!hotspotIp.isNullOrBlank()) {
                    sweepAndConnectHotspotSubnet(hotspotIp)
                    delay(5000L)
                } else {
                    _bridgeState.update {
                        if (it.isWifiConnected) it
                        else it.copy(hotspotDiagStatus = "No se detectó IP de hotspot local")
                    }
                    delay(2500L)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBluetoothClientLoop() {
        btClientJob?.cancel()
        if (!hasBluetoothPermissions() || bluetoothAdapter?.isEnabled != true) return
        val addr = targetBtAddress.trim()
        if (addr.isBlank()) return

        btClientJob = scope.launch {
            while (isActive && currentRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                var socket: BluetoothSocket? = null
                try {
                    val device: BluetoothDevice = bluetoothAdapter.getRemoteDevice(addr)
                    runCatching { bluetoothAdapter.cancelDiscovery() }
                    socket = try {
                        val secure = device.createRfcommSocketToServiceRecord(VELO_BT_UUID)
                        socket = secure
                        secure.connect()
                        secure
                    } catch (secureErr: Exception) {
                        Log.w(TAG, "Secure RFCOMM connect failed; trying insecure RFCOMM.", secureErr)
                        runCatching { socket?.close() }
                        val insecure = device.createInsecureRfcommSocketToServiceRecord(VELO_BT_UUID)
                        socket = insecure
                        insecure.connect()
                        insecure
                    }
                    lastSentArtTrackKey = ""
                    val peerName = runCatching { device.name }.getOrNull() ?: addr
                    _bridgeState.update { it.copy(lastBtError = null) }
                    handleSocketSession(
                        input = BufferedReader(InputStreamReader(socket.inputStream, StandardCharsets.UTF_8), 4096),
                        writer = BufferedWriter(OutputStreamWriter(socket.outputStream, StandardCharsets.UTF_8), 4096),
                        closeable = socket,
                        isWifi = false,
                        peerName = peerName
                    )
                } catch (e: CancellationException) {
                    runCatching { socket?.close() }
                    throw e
                } catch (e: Exception) {
                    runCatching { socket?.close() }
                    if (isActive && currentRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
                        val msg = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                        _bridgeState.update { it.copy(lastBtError = "BT no conecta ($msg)") }
                    }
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
        if (!peerName.isNullOrBlank()) {
            val stale = activeWriters.filter { it.isWifi == isWifi && it.peerName == peerName }
            for (old in stale) {
                activeWriters.remove(old)
                runCatching { old.closeable.close() }
            }
        }
        val entry = ActiveTransportWriter(isWifi, peerName, writer, closeable)
        activeWriters.add(entry)
        Log.d(TAG, "Link connected (wifi=$isWifi, peer=${peerName ?: "unknown"})")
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
                val packet = VeloLinkProtocol.decode(line)
                if (packet != null) {
                    handleIncomingPacket(packet, isWifi)
                } else if (VeloLinkProtocol.parseFlatJson(line)?.get("t") == "ping") {
                    runCatching {
                        synchronized(writer) {
                            writer.write("{\"t\":\"pong\"}")
                            writer.newLine()
                            writer.flush()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Link session closed (wifi=$isWifi, peer=${peerName ?: "unknown"}): ${e.message}")
        } finally {
            activeWriters.remove(entry)
            runCatching { closeable.close() }
            updateConnectionFlags()
        }
    }

    fun setCloudConnected(connected: Boolean, peerName: String? = null) {
        _bridgeState.update { state ->
            state.copy(
                isCloudConnected = connected,
                connectedPeerName = when {
                    !state.connectedPeerName.isNullOrBlank() && (state.isWifiConnected || state.isBluetoothConnected) ->
                        state.connectedPeerName
                    connected && !peerName.isNullOrBlank() -> peerName
                    !connected && !state.isWifiConnected && !state.isBluetoothConnected -> null
                    else -> state.connectedPeerName
                }
            )
        }
    }

    fun ingestCloudPacket(packet: VeloLinkPacket) {
        handleIncomingPacket(packet, viaWifi = true)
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

    private fun acquireMulticastLock() {
        runCatching {
            val lock = multicastLock ?: wifiManager?.createMulticastLock("VeloLinkNsdLock")?.apply {
                setReferenceCounted(false)
            }?.also { multicastLock = it }
            if (lock != null && !lock.isHeld) {
                lock.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    private fun findActiveLanNetwork(): Network? {
        return runCatching {
            val cm = connectivityManager ?: return@runCatching null
            val active = cm.activeNetwork
            if (active != null) {
                val caps = cm.getNetworkCapabilities(active)
                if (caps != null && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
                ) {
                    return@runCatching active
                }
            }
            null
        }.getOrNull()
    }

    private fun registerNsdService(preferredNetwork: Network? = null) {
        val manager = nsdManager ?: return
        unregisterNsdService()
        val lanNetwork = preferredNetwork ?: findActiveLanNetwork()
        val primaryIp = readLocalIpv4Addresses().firstOrNull()
        lastRegisteredNsdIp = primaryIp
        lastRegisteredNsdNetworkHandle = lanNetwork?.networkHandle ?: 0L

        val serviceInfo = NsdServiceInfo().apply {
            serviceName = NSD_SERVICE_NAME
            serviceType = NSD_SERVICE_TYPE
            port = WIFI_PORT
            runCatching {
                setAttribute("proto", "velo-json-1")
                setAttribute("port", WIFI_PORT.toString())
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && lanNetwork != null) {
                runCatching { network = lanNetwork }
            }
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {
                Log.d(TAG, "NSD registered: name=${info.serviceName} type=${info.serviceType} port=$WIFI_PORT ip=$primaryIp")
                _bridgeState.update { it.copy(isNsdRegistered = true) }
            }
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "NSD registration failed: code=$errorCode")
                _bridgeState.update { it.copy(isNsdRegistered = false) }
                if (currentRole == CompanionDeviceRole.CAR_RECEIVER && nsdRetryJob?.isActive != true) {
                    nsdRetryJob = scope.launch {
                        delay(1500L)
                        if (currentRole == CompanionDeviceRole.CAR_RECEIVER && !_bridgeState.value.isNsdRegistered) {
                            registerNsdService()
                        }
                    }
                }
            }
            override fun onServiceUnregistered(info: NsdServiceInfo) {
                _bridgeState.update { it.copy(isNsdRegistered = false) }
            }
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                _bridgeState.update { it.copy(isNsdRegistered = false) }
            }
        }
        registrationListener = listener
        runCatching {
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            Log.w(TAG, "registerService threw exception", it)
            _bridgeState.update { state -> state.copy(isNsdRegistered = false) }
        }
    }

    private fun unregisterNsdService() {
        val manager = nsdManager ?: return
        val listener = registrationListener ?: return
        registrationListener = null
        lastRegisteredNsdIp = null
        lastRegisteredNsdNetworkHandle = 0L
        _bridgeState.update { it.copy(isNsdRegistered = false) }
        runCatching { manager.unregisterService(listener) }
    }

    private fun startNsdDiscovery() {
        val manager = nsdManager ?: return
        stopNsdDiscovery()
        nsdResolving.set(false)
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                _bridgeState.update { it.copy(isNsdDiscovering = true) }
            }
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType.contains("_velo") &&
                    service.serviceName.contains(NSD_SERVICE_NAME, ignoreCase = true)
                ) {
                    if (!nsdResolving.compareAndSet(false, true)) return
                    @Suppress("DEPRECATION")
                    runCatching {
                        manager.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                                nsdResolving.set(false)
                            }
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                nsdResolving.set(false)
                                @Suppress("DEPRECATION")
                                val host = serviceInfo.host?.hostAddress ?: return
                                if (isSelfOrLoopbackHost(host, readLocalIpv4Addresses())) {
                                    Log.d(TAG, "Ignoring self/loopback NSD host: $host")
                                    return
                                }
                                _bridgeState.update { it.copy(discoveredCarHost = host) }
                            }
                        })
                    }.onFailure {
                        nsdResolving.set(false)
                    }
                }
            }
            override fun onServiceLost(service: NsdServiceInfo) {
                if (service.serviceName.contains(NSD_SERVICE_NAME, ignoreCase = true)) {
                    _bridgeState.update { it.copy(discoveredCarHost = null) }
                }
            }
            override fun onDiscoveryStopped(serviceType: String) {
                _bridgeState.update { it.copy(isNsdDiscovering = false) }
            }
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "NSD discovery start failed: code=$errorCode")
                _bridgeState.update { it.copy(isNsdDiscovering = false) }
                if (currentRole == CompanionDeviceRole.PHONE_TRANSMITTER && nsdRetryJob?.isActive != true) {
                    nsdRetryJob = scope.launch {
                        delay(1800L)
                        if (currentRole == CompanionDeviceRole.PHONE_TRANSMITTER && !_bridgeState.value.isNsdDiscovering) {
                            startNsdDiscovery()
                        }
                    }
                }
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                _bridgeState.update { it.copy(isNsdDiscovering = false) }
            }
        }
        discoveryListener = listener
        runCatching {
            manager.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            Log.w(TAG, "discoverServices threw exception", it)
            _bridgeState.update { state -> state.copy(isNsdDiscovering = false) }
        }
    }

    private fun stopNsdDiscovery() {
        val manager = nsdManager ?: return
        val listener = discoveryListener ?: return
        discoveryListener = null
        nsdResolving.set(false)
        _bridgeState.update { it.copy(isNsdDiscovering = false) }
        runCatching { manager.stopServiceDiscovery(listener) }
    }

    private fun stopAllTransports() {
        wifiServerJob?.cancel()
        btServerJob?.cancel()
        wifiClientJob?.cancel()
        carHotspotClientJob?.cancel()
        hotspotBeaconJob?.cancel()
        btClientJob?.cancel()
        nsdRetryJob?.cancel()
        wifiServerJob = null
        btServerJob = null
        wifiClientJob = null
        carHotspotClientJob = null
        hotspotBeaconJob = null
        btClientJob = null
        nsdRetryJob = null
        confirmedHotspotGateway = null
        runCatching { hotspotBeaconSocket?.close() }
        hotspotBeaconSocket = null

        unregisterNsdService()
        stopNsdDiscovery()
        releaseMulticastLock()

        synchronized(serverSocketLock) {
            val wifiToClose = wifiServerSocket ?: activeGlobalWifiServerSocket
            if (wifiToClose != null) {
                if (activeGlobalWifiServerSocket === wifiToClose) {
                    activeGlobalWifiServerSocket = null
                }
                wifiServerSocket = null
                runCatching { wifiToClose.close() }
            }
            val btToClose = btServerSocket ?: activeGlobalBtServerSocket
            if (btToClose != null) {
                if (activeGlobalBtServerSocket === btToClose) {
                    activeGlobalBtServerSocket = null
                }
                btServerSocket = null
                runCatching { btToClose.close() }
            }
        }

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
                isNsdRegistered = false,
                isNsdDiscovering = false,
                discoveredCarHost = null,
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
                .flatMap { iface ->
                    val name = iface.name.orEmpty()
                    iface.inetAddresses.toList()
                        .filterIsInstance<Inet4Address>()
                        .mapNotNull { addr -> addr.hostAddress?.let { ip -> name to ip } }
                }
                .sortedBy { (ifaceName, ip) -> rankIpv4Interface(ifaceName, ip) }
                .map { it.second }
                .distinct()
                .take(3)
        }.getOrDefault(emptyList())
    }

    private fun readLocalHotspotIp(): String? {
        return runCatching {
            val interfaceIps = NetworkInterface.getNetworkInterfaces()
                ?.toList()
                .orEmpty()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { iface ->
                    val name = iface.name.orEmpty()
                    iface.inetAddresses.toList()
                        .filterIsInstance<Inet4Address>()
                        .mapNotNull { addr -> addr.hostAddress?.let { ip -> name to ip } }
                }
            pickLocalHotspotCandidateIp(interfaceIps)
        }.getOrNull()
    }

    /**
     * Connects to the car stereo's Wi-Fi hotspot exclusively for Velo Link using
     * WifiNetworkSpecifier (Android 10+ / API 29+) without NET_CAPABILITY_INTERNET.
     * Deliberately does NOT call bindProcessToNetwork(), so Android keeps 4G/5G
     * mobile data active as the default route for Spotify, WhatsApp, Maps, Chrome,
     * and Firebase Cloud Link while Velo Link routes its TCP socket over peerWifiNetwork.
     */
    fun connectToPeerHotspot(ssid: String, passphrase: String) {
        val cleanSsid = ssid.trim()
        val cleanPass = passphrase
        if (cleanSsid.isBlank()) {
            _bridgeState.update {
                it.copy(
                    peerWifiState = PeerWifiState.UNAVAILABLE,
                    peerWifiMessage = "Escribe el nombre (SSID) del hotspot del estéreo."
                )
            }
            return
        }
        if (cleanPass.isNotEmpty() && cleanPass.length < 8) {
            _bridgeState.update {
                it.copy(
                    peerWifiState = PeerWifiState.UNAVAILABLE,
                    peerWifiMessage = "La contraseña WPA2 debe tener al menos 8 caracteres (o déjala vacía si la red es abierta)."
                )
            }
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            _bridgeState.update {
                it.copy(
                    peerWifiState = PeerWifiState.UNSUPPORTED,
                    peerWifiSsid = cleanSsid,
                    peerWifiMessage = "La conexión directa sin cortar datos requiere Android 10 o superior."
                )
            }
            return
        }
        val cm = connectivityManager ?: run {
            _bridgeState.update {
                it.copy(
                    peerWifiState = PeerWifiState.UNAVAILABLE,
                    peerWifiMessage = "No se pudo acceder al administrador de red de Android."
                )
            }
            return
        }

        disconnectPeerHotspot(updateState = false)

        val specifierBuilder = WifiNetworkSpecifier.Builder().setSsid(cleanSsid)
        if (cleanPass.isNotEmpty()) {
            specifierBuilder.setWpa2Passphrase(cleanPass)
        }
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .setNetworkSpecifier(specifierBuilder.build())
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (peerWifiCallback !== this) return
                peerWifiNetwork = network
                val gateway = findWifiGatewayWithNetwork()?.second
                _bridgeState.update {
                    it.copy(
                        peerWifiState = PeerWifiState.CONNECTED,
                        peerWifiSsid = cleanSsid,
                        peerWifiMessage = "Conectado sin cortar tus datos 4G/5G.",
                        wifiGatewayIp = gateway ?: it.wifiGatewayIp,
                        lastWifiError = null
                    )
                }
                if (currentRole == CompanionDeviceRole.PHONE_TRANSMITTER && !_bridgeState.value.isWifiConnected) {
                    startWifiClientLoop()
                }
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                if (peerWifiCallback !== this) return
                peerWifiNetwork = network
                val gateway = findWifiGatewayWithNetwork()?.second
                if (!gateway.isNullOrBlank()) {
                    _bridgeState.update { it.copy(wifiGatewayIp = gateway) }
                }
                if (currentRole == CompanionDeviceRole.PHONE_TRANSMITTER && !_bridgeState.value.isWifiConnected) {
                    startWifiClientLoop()
                }
            }

            override fun onUnavailable() {
                if (peerWifiCallback !== this) return
                peerWifiNetwork = null
                peerWifiCallback = null
                _bridgeState.update {
                    it.copy(
                        peerWifiState = PeerWifiState.UNAVAILABLE,
                        peerWifiSsid = cleanSsid,
                        peerWifiMessage = "No se pudo conectar o se canceló. Revisa que el hotspot esté encendido en 2.4 GHz + WPA2."
                    )
                }
            }

            override fun onLost(network: Network) {
                if (peerWifiNetwork == network) {
                    peerWifiNetwork = null
                }
                if (peerWifiCallback !== this) return
                _bridgeState.update {
                    it.copy(
                        peerWifiState = PeerWifiState.IDLE,
                        peerWifiSsid = cleanSsid,
                        peerWifiMessage = "Se perdió la conexión con el hotspot del estéreo."
                    )
                }
            }
        }

        peerWifiCallback = callback
        _bridgeState.update {
            it.copy(
                peerWifiState = PeerWifiState.CONNECTING,
                peerWifiSsid = cleanSsid,
                peerWifiMessage = "Acepta la conexión en la ventana de Android…"
            )
        }
        val requested = runCatching {
            cm.requestNetwork(request, callback, 30_000)
        }
        if (requested.isFailure) {
            peerWifiCallback = null
            peerWifiNetwork = null
            val msg = requested.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "No se pudo solicitar la conexión Wi-Fi directa."
            _bridgeState.update {
                it.copy(
                    peerWifiState = PeerWifiState.UNAVAILABLE,
                    peerWifiSsid = cleanSsid,
                    peerWifiMessage = msg
                )
            }
        }
    }

    fun disconnectPeerHotspot(updateState: Boolean = true) {
        val cb = peerWifiCallback
        peerWifiCallback = null
        peerWifiNetwork = null
        if (cb != null) {
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        if (updateState) {
            _bridgeState.update {
                it.copy(
                    peerWifiState = PeerWifiState.IDLE,
                    peerWifiMessage = null
                )
            }
        }
    }

    private fun readWifiGatewayIpv4(): String? = findWifiGatewayWithNetwork()?.second

    private fun findWifiGatewayWithNetwork(): Pair<Network?, String>? {
        return runCatching {
            val cm = connectivityManager ?: return@runCatching null
            val candidates = buildList {
                peerWifiNetwork?.let { add(it) }
                cm.activeNetwork?.let { if (it !in this) add(it) }
                cm.allNetworks.forEach { if (it !in this) add(it) }
            }
            val ownIps = readLocalIpv4Addresses()
            for (network in candidates) {
                val isPeer = peerWifiNetwork != null && network == peerWifiNetwork
                if (!isPeer) {
                    val caps = cm.getNetworkCapabilities(network) ?: continue
                    if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue
                }
                val linkProps = cm.getLinkProperties(network) ?: continue
                val dhcpIp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    linkProps.dhcpServerAddress?.hostAddress
                        ?.takeIf { isPrivateLanIpv4(it) && it !in ownIps }
                } else {
                    null
                }
                val defaultRouteGateway = linkProps.routes
                    .firstOrNull { route ->
                        route.isDefaultRoute && route.gateway is Inet4Address
                    }
                    ?.gateway?.hostAddress
                    ?.takeIf { isPrivateLanIpv4(it) && it !in ownIps }
                val anyPrivateRouteGateway = linkProps.routes
                    .firstOrNull { route ->
                        route.gateway is Inet4Address &&
                            route.gateway?.hostAddress?.let { isPrivateLanIpv4(it) && it !in ownIps } == true
                    }
                    ?.gateway?.hostAddress
                val peerInferredGateway = if (isPeer) {
                    linkProps.linkAddresses
                        .mapNotNull { it.address as? Inet4Address }
                        .mapNotNull { it.hostAddress }
                        .firstNotNullOfOrNull { inferGatewayFromLocalIp(it) }
                        ?.takeIf { it !in ownIps }
                } else {
                    null
                }
                val targetIp = dhcpIp ?: defaultRouteGateway ?: anyPrivateRouteGateway ?: peerInferredGateway
                if (!targetIp.isNullOrBlank()) {
                    return@runCatching network to targetIp
                }
            }
            null
        }.getOrNull()
    }

    fun release() {
        currentRole = CompanionDeviceRole.OFF
        disconnectPeerHotspot(updateState = false)
        unregisterSystemMonitors()
        stopAllTransports()
        scope.cancel()
    }
}
