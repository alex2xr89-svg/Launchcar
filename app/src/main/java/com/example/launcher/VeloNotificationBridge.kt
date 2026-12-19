package com.example.launcher

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ChatAppType(val key: String, val displayName: String, val primaryPackageName: String) {
    WHATSAPP("whatsapp", "WhatsApp", "com.whatsapp"),
    MESSENGER("messenger", "Messenger", "com.facebook.orca"),
    FACEBOOK("facebook", "Facebook", "com.facebook.katana"),
    FACEBOOK_LITE("facebook_lite", "Facebook Lite", "com.facebook.lite");

    companion object {
        fun fromPackage(packageName: String?): ChatAppType? {
            if (packageName.isNullOrBlank()) return null
            val pkg = packageName.lowercase()
            return when (pkg) {
                "com.whatsapp", "com.whatsapp.w4b" -> WHATSAPP
                "com.facebook.orca", "com.facebook.mlite" -> MESSENGER
                "com.facebook.katana", "com.facebook.wakizashi", "com.facebook.pages.app" -> FACEBOOK
                "com.facebook.lite" -> FACEBOOK_LITE
                else -> when {
                    pkg.contains("whatsapp") -> WHATSAPP
                    pkg.contains("facebook.orca") || pkg.contains("facebook.mlite") || pkg.contains("messenger.lite") -> MESSENGER
                    pkg.contains("facebook.lite") || pkg.contains("fblite") -> FACEBOOK_LITE
                    pkg.contains("facebook.katana") || pkg.contains("facebook.wakizashi") -> FACEBOOK
                    else -> null
                }
            }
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
    val isFromPhoneBridge: Boolean = false,
    val statusBarKey: String = ""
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

    private val _localCapturedEvents = MutableSharedFlow<CarChatNotification>(extraBufferCapacity = 16)
    val localCapturedEvents: SharedFlow<CarChatNotification> = _localCapturedEvents.asSharedFlow()

    fun buildDedupKey(app: ChatAppType, sender: String, message: String): String {
        return "${app.key}|${sender.trim()}|${message.trim()}"
    }

    fun shouldAcceptMessage(
        sender: String,
        message: String,
        isGroupSummary: Boolean
    ): Boolean {
        return shouldAcceptNotification(
            sender = sender,
            message = message,
            isGroupSummary = isGroupSummary,
            hasDetailedSummaryLines = false,
            isOngoing = false
        )
    }

    fun shouldAcceptNotification(
        sender: String,
        message: String,
        isGroupSummary: Boolean,
        hasDetailedSummaryLines: Boolean = false,
        isOngoing: Boolean = false
    ): Boolean {
        if (isOngoing) return false
        if (isGroupSummary && !hasDetailedSummaryLines) return false
        val cleanMsg = message.trim()
        if (cleanMsg.isEmpty() || sender.isBlank()) return false

        val lower = cleanMsg.lowercase()
        if (lower.contains("buscando mensajes") ||
            lower.contains("checking for new messages") ||
            lower.contains("chat heads active") ||
            lower.contains("burbujas activas") ||
            lower.contains("facebook está ejecutándose") ||
            lower.contains("facebook is running") ||
            lower.contains("cargando historial") ||
            lower.contains("copia de seguridad")
        ) {
            return false
        }

        // Skip bare group count placeholders when a real child notification already represents them
        if (isGroupSummary && isGenericCountPlaceholder(lower)) {
            return false
        }
        return true
    }

    private fun isGenericCountPlaceholder(lower: String): Boolean {
        return Regex("^\\d+\\s+(nuevos?\\s+)?(mensajes?|notificaciones?|chats?|new\\s+messages?|notifications?)\\.?$").matches(lower)
    }

    fun pushLocalCaptured(notification: CarChatNotification, triggerBanner: Boolean = true) {
        if (isDuplicateRecent(notification)) return
        appendBounded(notification)
        if (triggerBanner) {
            _activeBanner.value = notification
        }
        _localCapturedEvents.tryEmit(notification)
    }

    fun pushFromPhoneBridge(notification: CarChatNotification, triggerBanner: Boolean = true) {
        if (isDuplicateRecent(notification)) return
        val bridged = notification.copy(isFromPhoneBridge = true)
        appendBounded(bridged)
        if (triggerBanner) {
            _activeBanner.value = bridged
        }
    }

    fun removeByKey(idOrStatusBarKey: String) {
        _notifications.update { list ->
            list.filterNot { it.id == idOrStatusBarKey || (it.statusBarKey.isNotEmpty() && it.statusBarKey == idOrStatusBarKey) }
        }
        val active = _activeBanner.value
        if (active != null && (active.id == idOrStatusBarKey || (active.statusBarKey.isNotEmpty() && active.statusBarKey == idOrStatusBarKey))) {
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
        return current.take(6).any { existing ->
            (existing.id == candidate.id) ||
                (buildDedupKey(existing.app, existing.sender, existing.message) == candidateDedup &&
                    kotlin.math.abs(candidate.timestampMs - existing.timestampMs) < 10_000L)
        }
    }

    private fun appendBounded(item: CarChatNotification) {
        _notifications.update { list ->
            (listOf(item) + list.filterNot { it.id == item.id }).take(MAX_NOTIFICATIONS_IN_RAM)
        }
    }
}
