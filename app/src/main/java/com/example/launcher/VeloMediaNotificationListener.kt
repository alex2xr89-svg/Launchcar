package com.example.launcher

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Enables MediaSessionManager.getActiveSessions() for Bluetooth AVRCP / music metadata
 * AND relays WhatsApp & Messenger notifications to VeloNotificationBridge.
 */
class VeloMediaNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBar = sbn ?: return
        val chatApp = ChatAppType.fromPackage(statusBar.packageName) ?: return
        val notification = statusBar.notification ?: return
        val extras = notification.extras ?: return

        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val title = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()

        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        if (!VeloNotificationBridge.shouldAcceptMessage(title, text, isGroupSummary)) {
            return
        }

        val item = CarChatNotification(
            id = "${chatApp.key}_${statusBar.id}_${statusBar.postTime}",
            app = chatApp,
            sender = title.take(64),
            message = text.take(240),
            timestampMs = statusBar.postTime
        )
        VeloNotificationBridge.pushLocalCaptured(item)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val statusBar = sbn ?: return
        val chatApp = ChatAppType.fromPackage(statusBar.packageName) ?: return
        VeloNotificationBridge.removeByKey("${chatApp.key}_${statusBar.id}_${statusBar.postTime}")
    }
}
