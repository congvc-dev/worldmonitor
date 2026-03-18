package app.worldmonitor.android.fcm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.worldmonitor.android.MainActivity
import app.worldmonitor.android.notifications.NotificationChannels
import co.touchlab.kermit.Logger
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class WorldMonitorFirebaseService : FirebaseMessagingService() {

    private val log = Logger.withTag("WM/FCM")

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        log.i { "FCM token refreshed: ${token.take(20)}…" }
        // TODO Phase 2: send token to backend for topic subscriptions
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        log.i { "FCM message received: messageId=${message.messageId} data=${message.data}" }

        val notificationType = message.data["type"] ?: "GENERAL"
        val title = message.notification?.title ?: message.data["title"] ?: "WorldMonitor Alert"
        val body  = message.notification?.body  ?: message.data["body"]  ?: ""
        val deepLink = message.data["deepLink"]

        when (notificationType) {
            "MILITARY_ESCALATION" -> {
                // Show immediately — bypass WorkManager for max-priority
                showNotification(
                    channelId      = NotificationChannels.MILITARY_ESCALATION,
                    title          = title,
                    body           = body,
                    notificationId = notificationId(message.messageId ?: notificationType),
                    deepLink       = deepLink
                )
            }
            else -> {
                showNotification(
                    channelId      = channelForType(notificationType),
                    title          = title,
                    body           = body,
                    notificationId = notificationId(message.messageId ?: notificationType),
                    deepLink       = deepLink
                )
            }
        }
    }

    /** Stable notification ID derived from message ID — avoids Long→Int overflow. */
    private fun notificationId(key: String): Int = key.hashCode().let {
        if (it == Int.MIN_VALUE) Int.MAX_VALUE else Math.abs(it)
    }

    private fun channelForType(type: String): String = when (type) {
        "BREAKING_NEWS"  -> NotificationChannels.BREAKING_NEWS
        "MARKET_ALERT"   -> NotificationChannels.MARKET_ALERT
        "DISASTER_ALERT" -> NotificationChannels.DISASTER_ALERT
        "CYBER_ALERT"    -> NotificationChannels.CYBER_ALERT
        else             -> NotificationChannels.BREAKING_NEWS
    }

    private fun showNotification(
        channelId: String,
        title: String,
        body: String,
        notificationId: Int,
        deepLink: String?
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            deepLink?.let { putExtra("deep_link", it) }
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(title)
            .setContentText(body)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(
                if (channelId == NotificationChannels.MILITARY_ESCALATION)
                    NotificationCompat.PRIORITY_MAX
                else
                    NotificationCompat.PRIORITY_HIGH
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(notificationId, notification)
        log.i { "notification shown: channel=$channelId title=$title" }
    }
}
