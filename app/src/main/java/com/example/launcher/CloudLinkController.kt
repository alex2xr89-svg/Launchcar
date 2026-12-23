package com.example.launcher

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates Google-authenticated Firestore 6-digit PIN pairing and cloud relay
 * without blocking Velo's offline launcher dashboard.
 */
class CloudLinkController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val preferences: LauncherPreferences,
    private val bridgeRepository: CompanionBridgeRepository,
    private val onAuthStateChanged: () -> Unit = {}
) {
    private val _state = MutableStateFlow(CloudLinkUiState())
    val state: StateFlow<CloudLinkUiState> = _state.asStateFlow()

    private var repo: CloudLinkRepository? = null
    private var authListener: FirebaseAuth.AuthStateListener? = null
    private var sessionJob: Job? = null
    private var activeListeningKey: String = ""

    private var lastCommandSeq: Long = -1L
    private var lastCommandSignature: String = ""
    private var lastSettingSeq: Long = -1L
    private var lastSettingSignature: String = ""
    private var lastChatId: String = ""
    private var lastRouteTs: Long = -1L
    private var lastMediaTs: Long = -1L
    private var lastGpsTs: Long = -1L
    private var lastBatteryTs: Long = -1L

    private var lastPublishedGpsElapsedMs: Long = 0L
    private var lastPublishedMediaElapsedMs: Long = 0L
    private var lastPublishedMediaKey: String = ""
    private var lastPublishedBatteryElapsedMs: Long = 0L
    private var lastPublishedBatteryPct: Int = -1

    private var currentRole: CompanionDeviceRole = CompanionDeviceRole.CAR_RECEIVER
    private var currentPin: String = ""

    fun start() {
        val app = ensureFirebaseInitialized(context.applicationContext) ?: return
        val auth = FirebaseAuth.getInstance(app)
        if (authListener != null) return
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user == null || user.uid.isBlank()) {
                stopSessionListener()
                _state.update {
                    CloudLinkUiState(
                        isSignedIn = false,
                        pin = currentPin
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        isSignedIn = true,
                        userEmail = user.email,
                        userId = user.uid,
                        errorMessage = null
                    )
                }
                syncWithPreferences(currentRole, currentPin)
            }
            onAuthStateChanged()
        }
        authListener = listener
        auth.addAuthStateListener(listener)
    }

    fun onRoleAndPinChanged(role: CompanionDeviceRole, storedPin: String) {
        currentRole = role
        currentPin = CloudLinkValidator.sanitizePinInput(storedPin)
        syncWithPreferences(currentRole, currentPin)
    }

    fun refreshNow() {
        start()
        val user = currentAuthUser() ?: return
        if (!_state.value.isSignedIn || _state.value.userId != user.uid) {
            _state.update {
                it.copy(
                    isSignedIn = true,
                    userEmail = user.email,
                    userId = user.uid,
                    errorMessage = null
                )
            }
        }
        val role = currentRole
        val pin = currentPin
        if (role == CompanionDeviceRole.OFF) return
        if (!CloudLinkValidator.isValidPin(pin)) {
            syncWithPreferences(role, pin)
            return
        }
        scope.launch {
            ensureSessionSynced(user.uid, role, pin)
        }
    }

    fun onAuthCompleted() {
        start()
        val user = currentAuthUser()
        if (user == null) {
            _state.update {
                it.copy(
                    isSignedIn = false,
                    errorMessage = "Google devolvió la cuenta pero Firebase Auth no guardó la sesión."
                )
            }
            return
        }
        _state.update {
            it.copy(
                isSignedIn = true,
                userEmail = user.email,
                userId = user.uid,
                errorMessage = null
            )
        }
        syncWithPreferences(currentRole, currentPin)
    }

    fun regeneratePin() {
        val newPin = CloudLinkValidator.generateSixDigitPin()
        val oldPin = currentPin
        currentPin = newPin
        resetRelayWatermarks()
        scope.launch {
            preferences.setCompanionCloudPin(newPin)
            val uid = currentAuthUserId()
            if (uid != null && CloudLinkValidator.isValidPin(oldPin) && oldPin != newPin) {
                getOrCreateRepository()?.deleteSession(oldPin)
            }
            if (uid != null && currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                ensureSessionSynced(uid, currentRole, newPin)
            }
        }
    }

    fun joinPin(rawPin: String) {
        val clean = CloudLinkValidator.sanitizePinInput(rawPin)
        if (!CloudLinkValidator.isValidPin(clean)) {
            _state.update { it.copy(errorMessage = "El PIN debe tener exactamente 6 dígitos.") }
            return
        }
        val uid = currentAuthUserId()
        if (uid == null) {
            _state.update { it.copy(errorMessage = "Inicia sesión con Google primero.") }
            return
        }
        scope.launch {
            _state.update { it.copy(isSyncing = true, errorMessage = null) }
            val r = getOrCreateRepository()
            if (r == null) {
                _state.update { it.copy(isSyncing = false, errorMessage = "Firebase no está inicializado.") }
                return@launch
            }
            val result = r.joinPhoneSession(clean)
            result.onSuccess {
                currentPin = clean
                preferences.setCompanionCloudPin(clean)
                _state.update {
                    it.copy(
                        pin = clean,
                        isSyncing = false,
                        isSessionActive = true,
                        errorMessage = null
                    )
                }
                startObserving(uid, clean)
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isSyncing = false,
                        errorMessage = err.localizedMessage ?: "No se pudo enlazar con el PIN $clean."
                    )
                }
            }
        }
    }

    suspend fun prepareSignOut() {
        stopSessionListener()
        _state.update {
            it.copy(
                isSignedIn = false,
                isSessionActive = false,
                isPhoneJoined = false,
                isSyncing = false,
                userEmail = null,
                userId = null,
                errorMessage = null
            )
        }
    }

    fun publishCommandIfNeeded(action: String, valueMs: Long = 0L): Boolean {
        val uid = currentAuthUserId() ?: return false
        if (currentRole != CompanionDeviceRole.CAR_RECEIVER) return false
        if (!CloudLinkValidator.isValidPin(currentPin)) return false
        if (!_state.value.isPhoneJoined && !bridgeRepository.bridgeState.value.isCloudConnected) return false
        val r = getOrCreateRepository() ?: return false
        scope.launch {
            r.publishCommand(currentPin, action, valueMs)
        }
        return uid.isNotBlank()
    }

    fun publishMediaIfNeeded(media: MediaPlayerUiState) {
        if (currentAuthUserId() == null) return
        if (currentRole != CompanionDeviceRole.PHONE_TRANSMITTER) return
        if (!CloudLinkValidator.isValidPin(currentPin) || !_state.value.isSessionActive) return
        if (bridgeRepository.bridgeState.value.isWifiConnected || bridgeRepository.bridgeState.value.isBluetoothConnected) return
        val now = System.currentTimeMillis()
        val key = "${media.trackArtist}|${media.trackTitle}|${media.isPlaying}"
        if (key == lastPublishedMediaKey && now - lastPublishedMediaElapsedMs < 5000L) return
        lastPublishedMediaKey = key
        lastPublishedMediaElapsedMs = now
        val r = getOrCreateRepository() ?: return
        scope.launch { r.publishMedia(currentPin, media) }
    }

    fun publishGpsIfNeeded(sample: GpsSpeedSample) {
        if (currentAuthUserId() == null) return
        if (currentRole != CompanionDeviceRole.PHONE_TRANSMITTER) return
        if (!CloudLinkValidator.isValidPin(currentPin) || !_state.value.isSessionActive) return
        if (bridgeRepository.bridgeState.value.isWifiConnected || bridgeRepository.bridgeState.value.isBluetoothConnected) return
        val now = System.currentTimeMillis()
        if (now - lastPublishedGpsElapsedMs < 2500L) return
        lastPublishedGpsElapsedMs = now
        val r = getOrCreateRepository() ?: return
        scope.launch { r.publishGps(currentPin, sample) }
    }

    fun publishBatteryIfNeeded(
        percent: Int,
        isCharging: Boolean,
        pluggedSource: String,
        temperatureC: Float
    ) {
        if (currentAuthUserId() == null) return
        if (currentRole != CompanionDeviceRole.PHONE_TRANSMITTER) return
        if (!CloudLinkValidator.isValidPin(currentPin) || !_state.value.isSessionActive) return
        if (bridgeRepository.bridgeState.value.isWifiConnected || bridgeRepository.bridgeState.value.isBluetoothConnected) return
        val now = System.currentTimeMillis()
        if (percent == lastPublishedBatteryPct && now - lastPublishedBatteryElapsedMs < 30_000L) return
        lastPublishedBatteryPct = percent
        lastPublishedBatteryElapsedMs = now
        val r = getOrCreateRepository() ?: return
        scope.launch { r.publishBattery(currentPin, percent, isCharging, pluggedSource, temperatureC) }
    }

    fun publishRouteIfNeeded(route: VeloLinkPacket.RouteUpdate) {
        if (currentAuthUserId() == null) return
        if (!CloudLinkValidator.isValidPin(currentPin) || !_state.value.isSessionActive) return
        val r = getOrCreateRepository() ?: return
        scope.launch { r.publishRoute(currentPin, route) }
    }

    private fun syncWithPreferences(role: CompanionDeviceRole, pin: String) {
        val uid = currentAuthUserId()
        if (uid == null || role == CompanionDeviceRole.OFF) {
            stopSessionListener()
            _state.update { it.copy(pin = pin, isSessionActive = false, isPhoneJoined = false) }
            return
        }
        val activePin = if (role == CompanionDeviceRole.CAR_RECEIVER && !CloudLinkValidator.isValidPin(pin)) {
            val generated = CloudLinkValidator.generateSixDigitPin()
            currentPin = generated
            scope.launch { preferences.setCompanionCloudPin(generated) }
            generated
        } else {
            pin
        }
        _state.update { it.copy(pin = activePin) }
        if (!CloudLinkValidator.isValidPin(activePin)) {
            stopSessionListener()
            return
        }
        val key = "$uid|$role|$activePin"
        if (key == activeListeningKey && sessionJob?.isActive == true) return
        activeListeningKey = key
        scope.launch {
            ensureSessionSynced(uid, role, activePin)
        }
        startObserving(uid, activePin)
    }

    private suspend fun ensureSessionSynced(uid: String, role: CompanionDeviceRole, pin: String) {
        val r = getOrCreateRepository() ?: return
        _state.update { it.copy(isSyncing = true, errorMessage = null) }
        val bridge = bridgeRepository.bridgeState.value
        val result = when (role) {
            CompanionDeviceRole.CAR_RECEIVER -> r.createOrEnsureStereoSession(
                pin = pin,
                stereoName = Build.MODEL.orEmpty().ifBlank { "Velo Estéreo" },
                wifiIp = bridge.localIpAddresses.firstOrNull().orEmpty(),
                wifiPort = CompanionBridgeRepository.WIFI_PORT,
                btName = bridge.localBluetoothName.orEmpty()
            )
            CompanionDeviceRole.PHONE_TRANSMITTER -> r.joinPhoneSession(pin).map { Unit }
            CompanionDeviceRole.OFF -> Result.success(Unit)
        }
        result.onSuccess {
            _state.update {
                it.copy(
                    isSyncing = false,
                    isSessionActive = true,
                    errorMessage = null
                )
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isSyncing = false,
                    isSessionActive = false,
                    errorMessage = err.localizedMessage ?: "No se pudo sincronizar con la nube."
                )
            }
        }
        if (role == CompanionDeviceRole.CAR_RECEIVER && currentAuthUserId() == uid && sessionJob?.isActive != true) {
            startObserving(uid, pin)
        }
    }

    private fun startObserving(uid: String, pin: String) {
        val r = getOrCreateRepository() ?: return
        sessionJob?.cancel()
        sessionJob = scope.launch {
            r.observeSession(uid, pin)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing cloud session $pin", rootError)
                    bridgeRepository.setCloudConnected(false)
                    _state.update {
                        it.copy(
                            isSessionActive = false,
                            isPhoneJoined = false,
                            errorMessage = rootError.localizedMessage ?: "Error en enlace en la nube."
                        )
                    }
                }
                .collect { session ->
                    if (session == null) {
                        bridgeRepository.setCloudConnected(false)
                        _state.update {
                            it.copy(
                                isSessionActive = false,
                                isPhoneJoined = false
                            )
                        }
                        return@collect
                    }
                    val peerConnected = when (currentRole) {
                        CompanionDeviceRole.CAR_RECEIVER -> session.phoneActive
                        CompanionDeviceRole.PHONE_TRANSMITTER -> true
                        CompanionDeviceRole.OFF -> false
                    }
                    bridgeRepository.setCloudConnected(
                        connected = peerConnected,
                        peerName = if (currentRole == CompanionDeviceRole.CAR_RECEIVER) {
                            session.phoneName.takeIf { it.isNotBlank() } ?: "Velo Link"
                        } else {
                            session.stereoName.takeIf { it.isNotBlank() } ?: "Velo Estéreo"
                        }
                    )
                    _state.update {
                        it.copy(
                            isSessionActive = true,
                            isPhoneJoined = session.phoneActive,
                            phoneName = session.phoneName.takeIf { n -> n.isNotBlank() },
                            errorMessage = null
                        )
                    }
                    dispatchIncomingSessionData(session)
                }
        }
    }

    private fun dispatchIncomingSessionData(session: CloudLinkSession) {
        val localConnected = bridgeRepository.bridgeState.value.isWifiConnected ||
            bridgeRepository.bridgeState.value.isBluetoothConnected

        if (currentRole == CompanionDeviceRole.CAR_RECEIVER) {
            if (!localConnected) {
                session.media?.let { m ->
                    val ts = (m["timestampMs"] as? Number)?.toLong() ?: 0L
                    if (ts > 0L && ts != lastMediaTs) {
                        lastMediaTs = ts
                        bridgeRepository.ingestCloudPacket(
                            VeloLinkPacket.MediaUpdate(
                                title = m["title"] as? String ?: "",
                                artist = m["artist"] as? String ?: "",
                                album = m["album"] as? String ?: "",
                                positionMs = (m["positionMs"] as? Number)?.toLong() ?: 0L,
                                durationMs = (m["durationMs"] as? Number)?.toLong() ?: 0L,
                                isPlaying = m["playing"] as? Boolean ?: false,
                                playbackSpeed = (m["speed"] as? Number)?.toFloat() ?: 1f,
                                sourceApp = m["sourceApp"] as? String ?: "Velo Link"
                            )
                        )
                    }
                }
                session.gps?.let { g ->
                    val ts = (g["timestampMs"] as? Number)?.toLong() ?: 0L
                    val lat = (g["latitude"] as? Number)?.toDouble()
                    val lon = (g["longitude"] as? Number)?.toDouble()
                    if (ts > 0L && ts != lastGpsTs && lat != null && lon != null) {
                        lastGpsTs = ts
                        bridgeRepository.ingestCloudPacket(
                            VeloLinkPacket.GpsUpdate(
                                latitude = lat,
                                longitude = lon,
                                speedKmh = (g["speedKmh"] as? Number)?.toFloat() ?: 0f,
                                accuracyMeters = (g["accuracyMeters"] as? Number)?.toInt() ?: 15,
                                timestampMs = ts
                            )
                        )
                    }
                }
                session.battery?.let { b ->
                    val ts = (b["timestampMs"] as? Number)?.toLong() ?: 0L
                    val pct = (b["percent"] as? Number)?.toInt()
                    if (ts > 0L && ts != lastBatteryTs && pct != null && pct in 0..100) {
                        lastBatteryTs = ts
                        bridgeRepository.ingestCloudPacket(
                            VeloLinkPacket.BatteryUpdate(
                                percent = pct,
                                isCharging = b["charging"] as? Boolean ?: false,
                                pluggedSource = b["pluggedSource"] as? String ?: "none",
                                temperatureC = (b["temperatureC"] as? Number)?.toFloat() ?: 0f,
                                timestampMs = ts
                            )
                        )
                    }
                }
            }
            session.chat?.let { c ->
                val id = c["id"] as? String ?: ""
                val sender = c["sender"] as? String ?: ""
                val message = c["message"] as? String ?: ""
                if (id.isNotBlank() && id != lastChatId && sender.isNotBlank() && message.isNotBlank()) {
                    lastChatId = id
                    bridgeRepository.ingestCloudPacket(
                        VeloLinkPacket.ChatNotification(
                            id = id,
                            app = ChatAppType.fromKey(c["app"] as? String),
                            sender = sender,
                            message = message,
                            timestampMs = (c["timestampMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                        )
                    )
                }
            }
            session.setting?.let { s ->
                val seq = parseCloudSeq(s)
                val key = s["key"] as? String ?: ""
                val value = s["value"] as? String ?: ""
                val signature = "$key|$value"
                if (key.isNotBlank() && shouldAcceptCloudSeq(seq, lastSettingSeq, signature, lastSettingSignature)) {
                    lastSettingSeq = seq
                    lastSettingSignature = signature
                    bridgeRepository.ingestCloudPacket(VeloLinkPacket.SettingUpdate(key = key, value = value))
                }
            }
            session.route?.let { rt ->
                val ts = (rt["timestampMs"] as? Number)?.toLong() ?: 0L
                val destLat = (rt["destLat"] as? Number)?.toDouble()
                val destLon = (rt["destLon"] as? Number)?.toDouble()
                if (ts > 0L && ts != lastRouteTs && destLat != null && destLon != null) {
                    lastRouteTs = ts
                    bridgeRepository.ingestCloudPacket(
                        VeloLinkPacket.RouteUpdate(
                            destinationName = rt["destinationName"] as? String ?: "",
                            destLat = destLat,
                            destLon = destLon,
                            originLat = (rt["originLat"] as? Number)?.toDouble(),
                            originLon = (rt["originLon"] as? Number)?.toDouble(),
                            originName = rt["originName"] as? String ?: "",
                            distanceMeters = (rt["distanceMeters"] as? Number)?.toDouble() ?: 0.0,
                            durationSeconds = (rt["durationSeconds"] as? Number)?.toDouble() ?: 0.0,
                            routeIndex = (rt["routeIndex"] as? Number)?.toInt() ?: 0,
                            label = rt["label"] as? String ?: "",
                            polyline = rt["polyline"] as? String ?: "",
                            clear = rt["clear"] as? Boolean ?: false
                        )
                    )
                }
            }
        } else if (currentRole == CompanionDeviceRole.PHONE_TRANSMITTER) {
            session.command?.let { cmd ->
                val seq = parseCloudSeq(cmd)
                val action = cmd["action"] as? String ?: ""
                val valueMs = (cmd["valueMs"] as? Number)?.toLong() ?: 0L
                val signature = "$action|$valueMs"
                if (action.isNotBlank() && shouldAcceptCloudSeq(seq, lastCommandSeq, signature, lastCommandSignature)) {
                    lastCommandSeq = seq
                    lastCommandSignature = signature
                    bridgeRepository.ingestCloudPacket(
                        VeloLinkPacket.RemoteCommand(action = action, valueMs = valueMs)
                    )
                }
            }
        }
    }

    private fun stopSessionListener() {
        sessionJob?.cancel()
        sessionJob = null
        activeListeningKey = ""
        bridgeRepository.setCloudConnected(false)
    }

    private fun resetRelayWatermarks() {
        lastCommandSeq = -1L
        lastCommandSignature = ""
        lastSettingSeq = -1L
        lastSettingSignature = ""
        lastChatId = ""
        lastRouteTs = -1L
        lastMediaTs = -1L
        lastGpsTs = -1L
        lastBatteryTs = -1L
    }

    private fun currentAuthUser() =
        ensureFirebaseInitialized(context.applicationContext)?.let { app ->
            runCatching { FirebaseAuth.getInstance(app).currentUser }
                .getOrNull()
                ?.takeIf { it.uid.isNotBlank() }
        }

    private fun currentAuthUserId(): String? = currentAuthUser()?.uid

    private fun getOrCreateRepository(): CloudLinkRepository? {
        repo?.let { return it }
        if (ensureFirebaseInitialized(context.applicationContext) == null) return null
        return runCatching { CloudLinkRepository(context.applicationContext) }
            .getOrNull()
            ?.also { repo = it }
    }

    fun release() {
        stopSessionListener()
        val listener = authListener ?: return
        authListener = null
        runCatching { Firebase.auth.removeAuthStateListener(listener) }
    }

    private companion object {
        const val TAG = "CloudLinkController"
    }
}

internal const val MILLIS_EPOCH_SEQ_THRESHOLD = 1_000_000_000_000L

internal fun parseCloudSeq(map: Map<String, Any>): Long {
    fun coerceSeq(raw: Any?): Long? = when (raw) {
        is Number -> raw.toLong()
        is String -> raw.trim().toLongOrNull()
        is com.google.firebase.Timestamp -> raw.toDate().time
        else -> null
    }
    return coerceSeq(map["seq"])?.takeIf { it > 0L }
        ?: coerceSeq(map["timestampMs"])?.takeIf { it > 0L }
        ?: -1L
}

internal fun shouldAcceptCloudSeq(
    seq: Long,
    lastSeq: Long,
    signature: String,
    lastSignature: String
): Boolean {
    if (seq <= 0L) return false
    if (lastSeq < 0L) return true
    if (seq > lastSeq) return true
    // Handle switching between monotonic counter (< 1e12) and epoch millis (>= 1e12)
    val seqIsMillis = seq >= MILLIS_EPOCH_SEQ_THRESHOLD
    val lastIsMillis = lastSeq >= MILLIS_EPOCH_SEQ_THRESHOLD
    if (seqIsMillis != lastIsMillis) return true
    // Accept two distinct updates arriving within the exact same millisecond
    return seq == lastSeq && signature.isNotBlank() && signature != lastSignature
}
