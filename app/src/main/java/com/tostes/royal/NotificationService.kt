package com.tostes.royal

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Lê as notificações (com a permissão do usuário) para mostrar na central do Royal,
 * nas bolinhas dos ícones e para controlar a música que está tocando.
 */
class NotificationService : NotificationListenerService() {

    companion object {
        val items = MutableStateFlow<List<StatusBarNotification>>(emptyList())
        var instance: NotificationService? = null
            private set

        fun isEnabled(context: Context): Boolean =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

        fun component(context: Context) = ComponentName(context, NotificationService::class.java)
    }

    override fun onListenerConnected() {
        instance = this
        refresh()
    }

    override fun onListenerDisconnected() {
        instance = null
        items.value = emptyList()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    fun refresh() {
        items.value = try {
            (activeNotifications ?: emptyArray())
                .filter { !it.isOngoing && (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 }
                .sortedByDescending { it.postTime }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun dismiss(key: String) {
        try {
            cancelNotification(key)
        } catch (e: Exception) {
        }
    }

    fun dismissAll() {
        try {
            cancelAllNotifications()
        } catch (e: Exception) {
        }
    }
}
