package com.velo.companion

import android.app.Notification
import android.app.Person
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class CompanionNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            activeNotifications
                ?.sortedBy { it.postTime }
                ?.forEach { sbn -> handlePosted(sbn, emitLive = false) }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        handlePosted(sbn, emitLive = true)
    }

    private fun handlePosted(sbn: StatusBarNotification?, emitLive: Boolean) {
        val statusBar = sbn ?: return
        val chatApp = ChatAppType.fromPackage(statusBar.packageName) ?: return
        val notification = statusBar.notification ?: return
        val extras = notification.extras ?: return

        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0

        val extracted = extractNotificationFields(chatApp, extras) ?: return
        if (!CompanionChatBridge.shouldAcceptNotification(
                sender = extracted.first,
                message = extracted.second,
                isGroupSummary = isGroupSummary,
                hasDetailedSummaryLines = extracted.third,
                isOngoing = isOngoing
            )
        ) {
            return
        }

        CompanionChatBridge.pushCaptured(
            item = VeloLinkPacket.ChatNotification(
                id = "${chatApp.key}_${statusBar.id}_${statusBar.postTime}",
                app = chatApp,
                sender = extracted.first,
                message = extracted.second,
                timestampMs = statusBar.postTime
            ),
            emitLive = emitLive
        )
    }

    private fun extractNotificationFields(
        chatApp: ChatAppType,
        extras: Bundle
    ): Triple<String, String, Boolean>? {
        val messagingPair = extractLatestMessagingStyleEntry(extras)

        val titleBig = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()
        val regularTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()

        val sender = conversationTitle?.takeIf { it.isNotEmpty() }
            ?: messagingPair?.first?.takeIf { it.isNotEmpty() }
            ?: titleBig?.takeIf { it.isNotEmpty() }
            ?: regularTitle?.takeIf { it.isNotEmpty() }
            ?: chatApp.displayName

        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val regularText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotEmpty() } }
            .orEmpty()

        val message = messagingPair?.second?.takeIf { it.isNotEmpty() }
            ?: bigText?.takeIf { it.isNotEmpty() }
            ?: regularText?.takeIf { it.isNotEmpty() }
            ?: textLines.lastOrNull()
            ?: subText?.takeIf { it.isNotEmpty() }
            ?: return null

        return Triple(
            sender.take(64),
            message.take(240),
            textLines.isNotEmpty() || messagingPair != null
        )
    }

    @Suppress("DEPRECATION")
    private fun extractLatestMessagingStyleEntry(extras: Bundle): Pair<String, String>? {
        val rawMessages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Bundle::class.java)
        } else {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        } ?: return null

        for (idx in rawMessages.indices.reversed()) {
            val bundle = rawMessages[idx] as? Bundle ?: continue
            val msgText = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
            if (msgText.isEmpty()) continue
            val senderName = bundle.getCharSequence("sender")?.toString()?.trim()
                ?: extractPersonName(bundle)
                ?: ""
            return senderName to msgText
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun extractPersonName(bundle: Bundle): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bundle.getParcelable("sender_person", Person::class.java)
        } else {
            bundle.getParcelable("sender_person")
        }
        return person?.name?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }
}
