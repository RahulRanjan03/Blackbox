package com.trace.blackbox.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.trace.blackbox.presentation.MainActivity

class TraceNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_MONITORING = "trace_monitoring_channel"
        const val CHANNEL_EMERGENCY = "trace_emergency_channel"
        const val CHANNEL_JOURNEY = "trace_journey_channel"

        const val NOTIFICATION_ID_FOREGROUND = 1001
        const val NOTIFICATION_ID_EMERGENCY = 1002
        const val NOTIFICATION_ID_JOURNEY = 1003
    }

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val monitoringChannel = NotificationChannel(
                CHANNEL_MONITORING,
                "TRACE Continuous Protection",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active background sensor monitoring and rolling buffer status"
                setShowBadge(false)
            }

            val emergencyChannel = NotificationChannel(
                CHANNEL_EMERGENCY,
                "Emergency Safety Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical SOS and accident detection alarms"
                enableVibration(true)
                setShowBadge(true)
            }

            val journeyChannel = NotificationChannel(
                CHANNEL_JOURNEY,
                "Journey Safety Check-ins",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Journey arrival and overdue check-in alerts"
            }

            notificationManager.createNotificationChannel(monitoringChannel)
            notificationManager.createNotificationChannel(emergencyChannel)
            notificationManager.createNotificationChannel(journeyChannel)
        }
    }

    fun buildForegroundNotification(eventCount: Int, isPaused: Boolean): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = if (isPaused) {
            "Protection paused by user"
        } else {
            "Active • 60-min Rolling Buffer ($eventCount events secured)"
        }

        return NotificationCompat.Builder(context, CHANNEL_MONITORING)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("TRACE — Digital Black Box")
            .setContentText(statusText)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    fun showEmergencyAlert(title: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_EMERGENCY_SCREEN", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_EMERGENCY)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_EMERGENCY, notification)
    }

    fun showJourneyCheckInAlert(destination: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("OPEN_JOURNEY_SCREEN", true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_JOURNEY)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Journey Check-in Reminder")
            .setContentText("Destination: $destination. Tap to confirm you are safe.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_JOURNEY, notification)
    }
}

