package com.velo.companion

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

object CompanionChatBridge {

    private const val MAX_RECENT = 12

    private val _recent = MutableStateFlow<List<VeloLinkPacket.ChatNotification>>(emptyList())
    val recent: StateFlow<List<VeloLinkPacket.ChatNotification>> = _recent.asStateFlow()

    private val _events = MutableSharedFlow<VeloLinkPacket.ChatNotification>(extraBufferCapacity = 16)
    val events: SharedFlow<VeloLinkPacket.ChatNotification> = _events.asSharedFlow()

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

        if (isGroupSummary && Regex("^\\d+\\s+(nuevos?\\s+)?(mensajes?|notificaciones?|chats?|new\\s+messages?|notifications?)\\.?$").matches(lower)) {
            return false
        }
        return true
    }

    fun pushCaptured(item: VeloLinkPacket.ChatNotification, emitLive: Boolean = true) {
        val dedup = "${item.app.key}|${item.sender.trim()}|${item.message.trim()}"
        val duplicate = _recent.value.take(6).any { existing ->
            existing.id == item.id ||
                ("${existing.app.key}|${existing.sender.trim()}|${existing.message.trim()}" == dedup &&
                    abs(item.timestampMs - existing.timestampMs) < 10_000L)
        }
        if (duplicate) return

        _recent.update { list ->
            (listOf(item) + list.filterNot { it.id == item.id }).take(MAX_RECENT)
        }
        if (emitLive) {
            _events.tryEmit(item)
        }
    }
}
