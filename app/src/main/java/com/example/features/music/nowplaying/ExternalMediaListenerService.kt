package com.example.features.music.nowplaying

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Required NotificationListenerService declaration so MediaSessionManager.getActiveSessions(...)
 * can inspect and control active external media players when the user grants Notification Access.
 */
class ExternalMediaListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        NowPlayingBridge.notifyUpdated()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        NowPlayingBridge.notifyUpdated()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        NowPlayingBridge.notifyUpdated()
    }
}
