package com.example.launcher

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface LiveNotificationEvent {
    data class Posted(val activity: IslandActivity) : LiveNotificationEvent
    data class Removed(val id: String) : LiveNotificationEvent
}

object LiveNotificationBus {
    private val _events = MutableSharedFlow<LiveNotificationEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<LiveNotificationEvent> = _events.asSharedFlow()

    fun emitPosted(activity: IslandActivity) {
        _events.tryEmit(LiveNotificationEvent.Posted(activity))
    }

    fun emitRemoved(id: String) {
        _events.tryEmit(LiveNotificationEvent.Removed(id))
    }
}

class IsolaNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return
        if (sbn.isOngoing && sbn.notification.category == Notification.CATEGORY_SERVICE) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        if (title.isEmpty() && text.isEmpty()) return

        val appLabel = try {
            val info = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            sbn.packageName.substringAfterLast('.')
        }

        val isCall = sbn.notification.category == Notification.CATEGORY_CALL
        val isMsg = sbn.notification.category == Notification.CATEGORY_MESSAGE

        val activity = IslandActivity(
            id = "notif_${sbn.key}",
            type = when {
                isCall -> IslandType.INCOMING_CALL
                isMsg -> IslandType.MESSAGE
                else -> IslandType.REAL_NOTIFICATION
            },
            title = title.ifEmpty { appLabel },
            subtitle = text.ifEmpty { "Nuova notifica da $appLabel" },
            badgeText = appLabel,
            packageName = sbn.packageName,
            contentIntent = sbn.notification.contentIntent,
            supportsReply = isMsg,
            timestampMs = sbn.postTime,
        )
        LiveNotificationBus.emitPosted(activity)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        LiveNotificationBus.emitRemoved("notif_${sbn.key}")
    }

    companion object {
        fun isAccessEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val target = ComponentName(context, IsolaNotificationListener::class.java).flattenToString()
            return flat.contains(target)
        }

        fun openAccessSettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                // Ignored if unavailable on restricted build
            }
        }
    }
}
