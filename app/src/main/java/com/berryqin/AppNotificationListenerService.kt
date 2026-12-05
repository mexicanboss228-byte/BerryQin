package com.berryqin

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class AppNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        current = this
        activeNotifications?.forEach { saveNotification(it) }
    }

    override fun onListenerDisconnected() {
        if (current === this) current = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        saveNotification(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        NotificationHistory(this).markInactive(sbn.key)
    }

    private fun saveNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val appName = runCatching {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(sbn.packageName)
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            )?.toString().orEmpty()
        NotificationHistory(this).upsert(
            AppNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title,
                text = text,
                postedAt = sbn.postTime,
                active = true
            )
        )
    }

    private fun openNotification(key: String): Boolean {
        val item = activeNotifications?.firstOrNull { it.key == key } ?: return false
        return try {
            item.notification.contentIntent?.send()
            if (item.notification.flags and Notification.FLAG_AUTO_CANCEL != 0) {
                cancelNotification(key)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        @Volatile private var current: AppNotificationListenerService? = null

        fun dismiss(key: String): Boolean {
            val service = current ?: return false
            return runCatching {
                if (service.activeNotifications?.any { it.key == key } != true) return false
                service.cancelNotification(key)
                true
            }.getOrDefault(false)
        }

        fun open(key: String): Boolean = current?.openNotification(key) ?: false

        fun isConnected(): Boolean = current != null

        fun component(context: android.content.Context): ComponentName =
            ComponentName(context, AppNotificationListenerService::class.java)
    }
}
