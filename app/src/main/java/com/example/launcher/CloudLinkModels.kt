package com.example.launcher

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONObject
import kotlin.random.Random

@Keep
@IgnoreExtraProperties
data class CloudLinkSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pin: String = "",
    val stereoName: String = "",
    val wifiIp: String = "",
    val wifiPort: Long = CompanionBridgeRepository.WIFI_PORT.toLong(),
    val btName: String = "",
    val btAddress: String = "",
    val btUuid: String = CompanionBridgeRepository.VELO_BT_UUID.toString(),
    val phoneName: String = "",
    val phoneActive: Boolean = false,
    val media: Map<String, Any>? = null,
    val gps: Map<String, Any>? = null,
    val battery: Map<String, Any>? = null,
    val route: Map<String, Any>? = null,
    val command: Map<String, Any>? = null,
    val chat: Map<String, Any>? = null,
    val setting: Map<String, Any>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudLinkUiState(
    val isSignedIn: Boolean = false,
    val userEmail: String? = null,
    val userId: String? = null,
    val pin: String = "",
    val isSyncing: Boolean = false,
    val isSessionActive: Boolean = false,
    val isPhoneJoined: Boolean = false,
    val phoneName: String? = null,
    val lastSyncedLabel: String? = null,
    val errorMessage: String? = null
)

data class QrPairingPayload(
    val version: Int = 1,
    val pin: String,
    val wifiIp: String = "",
    val wifiPort: Int = CompanionBridgeRepository.WIFI_PORT,
    val btName: String = "",
    val btAddress: String = "",
    val btUuid: String = CompanionBridgeRepository.VELO_BT_UUID.toString(),
    val projectId: String = "",
    val databaseId: String = ""
) {
    fun toCompactJson(): String = JSONObject().apply {
        put("v", version)
        put("pin", pin)
        if (wifiIp.isNotBlank()) put("ip", wifiIp)
        put("port", wifiPort)
        if (btName.isNotBlank()) put("bt", btName)
        if (btAddress.isNotBlank()) put("btAddr", btAddress)
        put("uuid", btUuid)
        if (projectId.isNotBlank()) put("project", projectId)
        if (databaseId.isNotBlank()) put("db", databaseId)
    }.toString()

    companion object {
        fun parse(raw: String): QrPairingPayload? = runCatching {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("{")) return null
            val json = JSONObject(trimmed)
            val pin = json.optString("pin", "").trim()
            if (!CloudLinkValidator.isValidPin(pin)) return null
            QrPairingPayload(
                version = json.optInt("v", 1),
                pin = pin,
                wifiIp = json.optString("ip", "").trim(),
                wifiPort = json.optInt("port", CompanionBridgeRepository.WIFI_PORT)
                    .takeIf { it in 1..65535 } ?: CompanionBridgeRepository.WIFI_PORT,
                btName = json.optString("bt", "").trim(),
                btAddress = json.optString("btAddr", "").trim(),
                btUuid = json.optString("uuid", CompanionBridgeRepository.VELO_BT_UUID.toString()).trim(),
                projectId = json.optString("project", "").trim(),
                databaseId = json.optString("db", "").trim()
            )
        }.getOrNull()
    }
}

object CloudLinkValidator {
    private val PIN_REGEX = Regex("^[0-9]{6}$")

    fun isValidPin(pin: String): Boolean = PIN_REGEX.matches(pin.trim())

    fun sanitizePinInput(raw: String): String =
        raw.filter { it in '0'..'9' }.take(6)

    fun generateSixDigitPin(): String =
        Random.nextInt(100000, 1000000).toString()

    fun formatPinSpaced(pin: String): String =
        if (pin.length == 6) "${pin.substring(0, 3)}  ${pin.substring(3, 6)}" else pin
}
