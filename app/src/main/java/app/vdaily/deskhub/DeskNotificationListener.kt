package app.vdaily.deskhub

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationBadgeStore {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

    private val _totalCount = MutableStateFlow(0)
    val totalCount: StateFlow<Int> = _totalCount.asStateFlow()

    fun update(notifications: Array<StatusBarNotification>?) {
        val map = mutableMapOf<String, Int>()
        var total = 0
        notifications?.forEach { sbn ->
            if (!sbn.isClearable || sbn.isOngoing) return@forEach
            val pkg = sbn.packageName ?: return@forEach
            map[pkg] = (map[pkg] ?: 0) + 1
            total++
        }
        _counts.value = map
        _totalCount.value = total
    }

    fun clear() {
        _counts.value = emptyMap()
        _totalCount.value = 0
    }

    fun isNotificationAccessEnabled(context: Context): Boolean = runCatching {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ) ?: return@runCatching false
        val target = ComponentName(context, DeskNotificationListener::class.java).flattenToString()
        val shortTarget = ComponentName(context, DeskNotificationListener::class.java).flattenToShortString()
        flat.split(':').any { it == target || it == shortTarget }
    }.getOrDefault(false)
}

class DeskNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching { NotificationBadgeStore.update(activeNotifications) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        runCatching { NotificationBadgeStore.update(activeNotifications) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        runCatching { NotificationBadgeStore.update(activeNotifications) }
    }

    override fun onListenerDisconnected() {
        NotificationBadgeStore.clear()
        super.onListenerDisconnected()
    }
}
