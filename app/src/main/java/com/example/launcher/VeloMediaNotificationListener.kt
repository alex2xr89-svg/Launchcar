package com.example.launcher

import android.app.Notification
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Enables MediaSessionManager.getActiveSessions() for Bluetooth AVRCP / music metadata
 * AND relays WhatsApp, Messenger, Facebook & Facebook Lite notifications to VeloNotificationBridge.
 */
class VeloMediaNotificationListener : NotificationListenerService() {

    companion object {
        data class ExtractedNotificationFields(
            val sender: String,
            val message: String,
            val hasDetailedSummaryLines: Boolean
        )

        fun extractNotificationFields(
            chatApp: ChatAppType,
            extras: Bundle
        ): ExtractedNotificationFields? {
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

            return ExtractedNotificationFields(
                sender = sender.take(64),
                message = message.take(240),
                hasDetailedSummaryLines = textLines.isNotEmpty() || messagingPair != null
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
                bundle.getParcelable("sender_person", android.app.Person::class.java)
            } else {
                bundle.getParcelable("sender_person")
            }
            return person?.name?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            activeNotifications
                ?.sortedBy { it.postTime }
                ?.forEach { sbn -> processPostedNotification(sbn, triggerBanner = false) }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        processPostedNotification(sbn, triggerBanner = true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val statusBar = sbn ?: return
        val chatApp = ChatAppType.fromPackage(statusBar.packageName) ?: return
        val sbKey = statusBar.key ?: ""
        if (sbKey.isNotEmpty()) {
            VeloNotificationBridge.removeByKey(sbKey)
        }
        VeloNotificationBridge.removeByKey("${chatApp.key}_${statusBar.id}_${statusBar.postTime}")
    }

    private fun processPostedNotification(sbn: StatusBarNotification?, triggerBanner: Boolean) {
        val statusBar = sbn ?: return
        val chatApp = ChatAppType.fromPackage(statusBar.packageName) ?: return
        val notification = statusBar.notification ?: return
        val extras = notification.extras ?: return

        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
            (notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val extracted = extractNotificationFields(chatApp, extras) ?: return

        if (!VeloNotificationBridge.shouldAcceptNotification(
                sender = extracted.sender,
                message = extracted.message,
                isGroupSummary = isGroupSummary,
                hasDetailedSummaryLines = extracted.hasDetailedSummaryLines,
                isOngoing = isOngoing
            )
        ) {
            return
        }

        val item = CarChatNotification(
            id = "${chatApp.key}_${statusBar.id}_${statusBar.postTime}",
            app = chatApp,
            sender = extracted.sender,
            message = extracted.message,
            timestampMs = statusBar.postTime,
            statusBarKey = statusBar.key.orEmpty()
        )
        VeloNotificationBridge.pushLocalCaptured(item, triggerBanner = triggerBanner)
    }
}
