package app.worldmonitor.android.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import co.touchlab.kermit.Logger

object NotificationChannels {
    const val BREAKING_NEWS        = "breaking_news"
    const val MILITARY_ESCALATION  = "military_escalation"
    const val MARKET_ALERT         = "market_alert"
    const val DISASTER_ALERT       = "disaster_alert"
    const val CYBER_ALERT          = "cyber_alert"

    private val log = Logger.withTag("WM/Notifications")

    fun createAll(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                BREAKING_NEWS,
                "Breaking News",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Breaking global news alerts"
            },
            NotificationChannel(
                MILITARY_ESCALATION,
                "Military Escalation",
                NotificationManager.IMPORTANCE_MAX
            ).apply {
                description = "Critical military and conflict escalation alerts"
                // Bypass DND for military escalation
                setBypassDnd(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 500)
            },
            NotificationChannel(
                MARKET_ALERT,
                "Market Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Market move threshold alerts"
            },
            NotificationChannel(
                DISASTER_ALERT,
                "Disaster Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Natural disaster and emergency alerts"
                enableVibration(true)
            },
            NotificationChannel(
                CYBER_ALERT,
                "Cyber Threats",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Cybersecurity threat intelligence alerts"
            }
        )

        channels.forEach { channel ->
            manager.createNotificationChannel(channel)
        }
        log.i { "Created ${channels.size} notification channels" }
    }
}
