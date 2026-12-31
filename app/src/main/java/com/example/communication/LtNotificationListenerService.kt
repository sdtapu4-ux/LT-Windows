package com.example.communication

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CapturedMessageNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTimeMillis: Long,
)

/**
 * Opt-in NotificationListenerService for LT Message Center.
 * Android only binds this service after the user explicitly enables Notification Access in System Settings.
 */
class LtNotificationListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshActive()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActive()
    }

    private fun refreshActive() {
        val list = runCatching {
            activeNotifications.orEmpty()
                .mapNotNull { sbn ->
                    val extras = sbn.notification?.extras ?: return@mapNotNull null
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                    if (title.isBlank() && text.isBlank()) return@mapNotNull null
                    CapturedMessageNotification(
                        key = sbn.key,
                        packageName = sbn.packageName,
                        title = title,
                        text = text,
                        postTimeMillis = sbn.postTime,
                    )
                }
                .sortedByDescending { it.postTimeMillis }
                .take(40)
        }.getOrDefault(emptyList())
        _notifications.value = list
    }

    companion object {
        private val _notifications = MutableStateFlow<List<CapturedMessageNotification>>(emptyList())
        val notifications: StateFlow<List<CapturedMessageNotification>> = _notifications.asStateFlow()
    }
}
