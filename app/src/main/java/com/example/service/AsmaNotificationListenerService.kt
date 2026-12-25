package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.AsmaApplication
import com.example.engine.OnDeviceMlKitEngine
import kotlinx.coroutines.launch

/**
 * Real NotificationListenerService that captures incoming app notifications
 * locally into Room and generates on-device ML Kit Smart Replies.
 */
class AsmaNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        val extras = n.extras ?: return
        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (text.isBlank()) return

        val app = application as? AsmaApplication ?: return
        val appLabel = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) {
            pkg
        }

        app.appScope.launch {
            val replies = OnDeviceMlKitEngine.suggestSmartReplies(text)
            app.repository.addNotificationLog(
                appName = appLabel,
                sender = sender.ifBlank { appLabel },
                content = text,
                smartReply = replies.joinToString(" | ")
            )
        }
    }
}
