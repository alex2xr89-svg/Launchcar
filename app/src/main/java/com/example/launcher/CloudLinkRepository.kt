package com.example.launcher

import android.content.Context
import android.os.Build
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicLong

class CloudLinkRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val sequenceCounter = AtomicLong(System.currentTimeMillis())

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Inicia sesión con Google para usar el enlace en la nube.")
        }
        return uid
    }

    private fun sessionDocRef(userId: String, pin: String) =
        db.collection("users").document(userId).collection("linkSessions").document(pin)

    fun observeSession(userId: String, pin: String): Flow<CloudLinkSession?> = flow {
        val cleanPin = pin.trim()
        require(userId.isNotBlank()) { "UID requerido para escuchar la sesión." }
        require(CloudLinkValidator.isValidPin(cleanPin)) { "El PIN debe tener 6 dígitos." }
        val docRef = sessionDocRef(userId, cleanPin)
        val docPath = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CloudLinkSession::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docPath)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrEnsureStereoSession(
        pin: String,
        stereoName: String,
        wifiIp: String,
        wifiPort: Int,
        btName: String,
        btAddress: String = ""
    ): Result<Unit> {
        val cleanPin = pin.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/linkSessions/$cleanPin"
        return try {
            val uid = requireUserId()
            require(CloudLinkValidator.isValidPin(cleanPin)) { "El PIN debe tener 6 dígitos." }
            val docRef = sessionDocRef(uid, cleanPin)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            val safeStereo = stereoName.trim().ifBlank { "Velo Estéreo" }.take(100)
            val safeIp = wifiIp.trim().take(64)
            val safePort = wifiPort.takeIf { it in 1..65535 } ?: CompanionBridgeRepository.WIFI_PORT
            val safeBtName = btName.trim().take(100)
            val safeBtAddr = btAddress.trim().take(32)
            val btUuid = CompanionBridgeRepository.VELO_BT_UUID.toString()

            if (!existingSnap.exists()) {
                val createPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "pin" to cleanPin,
                    "stereoName" to safeStereo,
                    "wifiIp" to safeIp.takeIf { it.isNotEmpty() },
                    "wifiPort" to safePort,
                    "btName" to safeBtName.takeIf { it.isNotEmpty() },
                    "btAddress" to safeBtAddr.takeIf { it.isNotEmpty() },
                    "btUuid" to btUuid,
                    "phoneActive" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "stereoName" to safeStereo,
                    "wifiPort" to safePort,
                    "btUuid" to btUuid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeIp.isNotEmpty()) updatePayload["wifiIp"] = safeIp
                if (safeBtName.isNotEmpty()) updatePayload["btName"] = safeBtName
                if (safeBtAddr.isNotEmpty()) updatePayload["btAddress"] = safeBtAddr
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinPhoneSession(
        pin: String,
        phoneName: String = Build.MODEL.orEmpty().ifBlank { "Teléfono" }
    ): Result<CloudLinkSession> {
        val cleanPin = pin.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/linkSessions/$cleanPin"
        return try {
            val uid = requireUserId()
            require(CloudLinkValidator.isValidPin(cleanPin)) { "El PIN debe tener 6 dígitos." }
            val docRef = sessionDocRef(uid, cleanPin)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No se encontró una sesión con el PIN $cleanPin en tu cuenta."))
            }
            val safeName = phoneName.trim().ifBlank { "Teléfono" }.take(100)
            docRef.update(
                mapOf(
                    "phoneActive" to true,
                    "phoneName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val session = snap.toObject(
                CloudLinkSession::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.copy(phoneActive = true, phoneName = safeName)
                ?: CloudLinkSession(id = cleanPin, userId = uid, pin = cleanPin, phoneActive = true, phoneName = safeName)
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishCommand(pin: String, action: String, valueMs: Long = 0L): Result<Unit> =
        updateFields(
            pin = pin,
            fields = mapOf(
                "command" to mapOf(
                    "seq" to sequenceCounter.incrementAndGet(),
                    "action" to action.take(64),
                    "valueMs" to valueMs.coerceIn(-864000000L, 864000000L),
                    "timestampMs" to System.currentTimeMillis()
                )
            )
        )

    suspend fun publishMedia(pin: String, media: MediaPlayerUiState): Result<Unit> =
        updateFields(
            pin = pin,
            fields = mapOf(
                "media" to mapOf(
                    "title" to media.trackTitle.orEmpty().take(300),
                    "artist" to media.trackArtist.orEmpty().take(300),
                    "album" to media.trackAlbum.orEmpty().take(300),
                    "positionMs" to media.currentEstimatedPositionMs().coerceIn(0L, 864000000L),
                    "durationMs" to media.durationMs.coerceIn(0L, 864000000L),
                    "playing" to media.isPlaying,
                    "speed" to media.playbackSpeed.toDouble().coerceIn(0.0, 10.0),
                    "sourceApp" to (media.sourceAppLabel ?: "Teléfono").take(120),
                    "timestampMs" to System.currentTimeMillis()
                )
            )
        )

    suspend fun publishGps(pin: String, sample: GpsSpeedSample): Result<Unit> =
        updateFields(
            pin = pin,
            fields = mapOf(
                "gps" to mapOf(
                    "latitude" to sample.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to sample.longitude.coerceIn(-180.0, 180.0),
                    "speedKmh" to sample.speedKmh.toDouble().coerceIn(0.0, 400.0),
                    "accuracyMeters" to (sample.accuracyMeters ?: 15).coerceIn(0, 10000),
                    "timestampMs" to System.currentTimeMillis()
                )
            )
        )

    suspend fun publishBattery(
        pin: String,
        percent: Int,
        isCharging: Boolean,
        pluggedSource: String,
        temperatureC: Float
    ): Result<Unit> =
        updateFields(
            pin = pin,
            fields = mapOf(
                "battery" to mapOf(
                    "percent" to percent.coerceIn(0, 100),
                    "charging" to isCharging,
                    "pluggedSource" to pluggedSource.take(32),
                    "temperatureC" to temperatureC.toDouble().coerceIn(-20.0, 120.0),
                    "timestampMs" to System.currentTimeMillis()
                )
            )
        )

    suspend fun publishRoute(pin: String, route: VeloLinkPacket.RouteUpdate): Result<Unit> {
        val routeMap = mutableMapOf<String, Any>(
            "destinationName" to route.destinationName.take(250),
            "destLat" to route.destLat.coerceIn(-90.0, 90.0),
            "destLon" to route.destLon.coerceIn(-180.0, 180.0),
            "originName" to route.originName.take(250),
            "distanceMeters" to route.distanceMeters.coerceIn(0.0, 50000000.0),
            "durationSeconds" to route.durationSeconds.coerceIn(0.0, 50000000.0),
            "routeIndex" to route.routeIndex.coerceIn(0, 20),
            "label" to route.label.take(120),
            "polyline" to route.polyline.take(60000),
            "clear" to route.clear,
            "timestampMs" to System.currentTimeMillis()
        )
        if (route.originLat != null && route.originLon != null) {
            routeMap["originLat"] = route.originLat.coerceIn(-90.0, 90.0)
            routeMap["originLon"] = route.originLon.coerceIn(-180.0, 180.0)
        }
        return updateFields(pin = pin, fields = mapOf("route" to routeMap))
    }

    suspend fun deleteSession(pin: String): Result<Unit> {
        val cleanPin = pin.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/linkSessions/$cleanPin"
        return try {
            val uid = requireUserId()
            if (!CloudLinkValidator.isValidPin(cleanPin)) return Result.success(Unit)
            val docRef = sessionDocRef(uid, cleanPin)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun updateFields(pin: String, fields: Map<String, Any>): Result<Unit> {
        val cleanPin = pin.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/linkSessions/$cleanPin"
        return try {
            val uid = requireUserId()
            require(CloudLinkValidator.isValidPin(cleanPin)) { "El PIN debe tener 6 dígitos." }
            val docRef = sessionDocRef(uid, cleanPin)
            docPath = docRef.path
            val payload = fields.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
