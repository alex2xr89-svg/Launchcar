package com.example.launcher

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ChatAppType(val key: String, val displayName: String) {
    WHATSAPP("whatsapp", "WhatsApp"),
    MESSENGER("messenger", "Messenger");

    companion object {
        fun fromPackage(packageName: String?): ChatAppType? = when (packageName) {
            "com.whatsapp", "com.whatsapp.w4b" -> WHATSAPP
            "com.facebook.orca", "com.facebook.mlite" -> MESSENGER
            else -> null
        }

        fun fromKey(key: String?): ChatAppType =
            entries.firstOrNull { it.key == key } ?: WHATSAPP
    }
}

data class CarChatNotification(
    val id: String,
    val app: ChatAppType,
    val sender: String,
    val message: String,
    val timestampMs: Long,
    val isFromPhoneBridge: Boolean = false
)

/**
 * Memory-bounded singleton bridge (max 12 messages in RAM) connecting
 * VeloMediaNotificationListener and CompanionBridgeRepository to the UI.
 */
object VeloNotificationBridge {

    private const val MAX_NOTIFICATIONS_IN_RAM = 12

    private val _notifications = MutableStateFlow<List<CarChatNotification>>(emptyList())
    val notifications: StateFlow<List<CarChatNotification>> = _notifications.asStateFlow()

    private val _activeBanner = MutableStateFlow<CarChatNotification?>(null)
    val activeBanner: StateFlow<CarChatNotification?> = _activeBanner.asStateFlow()

    private val _localCapturedEvents = MutableSharedFlow<CarChatNotification>(extraBufferCapacity = 8)
    val localCapturedEvents: SharedFlow<CarChatNotification> = _localCapturedEvents.asSharedFlow()

    fun buildDedupKey(app: ChatAppType, sender: String, message: String): String {
        return "${app.key}|${sender.trim()}|${message.trim()}"
    }

    fun shouldAcceptMessage(
        sender: String,
        message: String,
        isGroupSummary: Boolean
    ): Boolean {
        if (isGroupSummary) return false
        val cleanMsg = message.trim()
        if (cleanMsg.isEmpty() || sender.isBlank()) return false
        // Ignore noisy OS/sync placeholder summaries
        val lower = cleanMsg.lowercase()
        if (lower.contains("buscando mensajes") ||
            lower.contains("checking for new messages") ||
            lower.contains("chat heads active") ||
            lower.contains("burbujas activas")
        ) {
            return false
        }
        return true
    }

    fun pushLocalCaptured(notification: CarChatNotification) {
        if (isDuplicateRecent(notification)) return
        appendBounded(notification)
        _activeBanner.value = notification
        _localCapturedEvents.tryEmit(notification)
    }

    fun pushFromPhoneBridge(notification: CarChatNotification) {
        if (isDuplicateRecent(notification)) return
        val bridged = notification.copy(isFromPhoneBridge = true)
        appendBounded(bridged)
        _activeBanner.value = bridged
    }

    fun removeByKey(id: String) {
        _notifications.update { list -> list.filterNot { it.id == id } }
        if (_activeBanner.value?.id == id) {
            _activeBanner.value = null
        }
    }

    fun dismissBanner() {
        _activeBanner.value = null
    }

    fun clearAll() {
        _notifications.value = emptyList()
        _activeBanner.value = null
    }

    private fun isDuplicateRecent(candidate: CarChatNotification): Boolean {
        val current = _notifications.value
        val candidateDedup = buildDedupKey(candidate.app, candidate.sender, candidate.message)
        return current.take(4).any { existing ->
            buildDedupKey(existing.app, existing.sender, existing.message) == candidateDedup &&
                kotlin.math.abs(candidate.timestampMs - existing.timestampMs) < 3_000L
        }
    }

    private fun appendBounded(item: CarChatNotification) {
        _notifications.update { list ->
            (listOf(item) + list.filterNot { it.id == item.id }).take(MAX_NOTIFICATIONS_IN_RAM)
        }
    }
}
