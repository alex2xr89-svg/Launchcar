package com.example.launcher

import android.service.notification.NotificationListenerService

/**
 * Enables MediaSessionManager.getActiveSessions() so the launcher can read
 * live track title, artist, album art, and playback state from YouTube Music
 * and Bluetooth AVRCP media sessions without background polling.
 */
class VeloMediaNotificationListener : NotificationListenerService()
