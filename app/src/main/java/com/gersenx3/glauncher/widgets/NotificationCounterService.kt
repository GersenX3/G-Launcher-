package com.gersenx3.glauncher.widgets

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Servicio que el sistema mantiene vivo cuando el usuario da "Acceso a notificaciones".
 * Solo CUENTA las notificaciones; no lee su contenido ni lo guarda.
 */
class NotificationCounterService : NotificationListenerService() {

    companion object {
        private val _count = MutableStateFlow(0)

        /** Número de notificaciones pendientes. La UI lo observa con collectAsState(). */
        val count: StateFlow<Int> = _count.asStateFlow()

        fun hasAccess(context: Context): Boolean =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

        fun settingsIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    override fun onListenerConnected() = recount()
    override fun onNotificationPosted(sbn: StatusBarNotification?) = recount()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = recount()

    override fun onListenerDisconnected() {
        _count.value = 0
    }

    /**
     * Cuenta solo lo que el usuario puede descartar: ignoramos notificaciones fijas
     * (música, descargas en curso) y los "resúmenes de grupo" para no contar doble.
     */
    private fun recount() {
        _count.value = try {
            activeNotifications.orEmpty().count { sbn ->
                sbn.isClearable &&
                    !sbn.isOngoing &&
                    (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0
            }
        } catch (_: Exception) {
            0 // el servicio aún no estaba conectado
        }
    }
}
