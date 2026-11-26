package com.trace.blackbox.monitoring

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.trace.blackbox.TraceApplication
import com.trace.blackbox.notifications.TraceNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TraceMonitoringService : Service() {

    companion object {
        const val ACTION_START = "com.trace.blackbox.START_MONITORING"
        const val ACTION_STOP = "com.trace.blackbox.STOP_MONITORING"
        const val ACTION_PAUSE = "com.trace.blackbox.PAUSE_MONITORING"
        const val ACTION_RESUME = "com.trace.blackbox.RESUME_MONITORING"

        var isServiceRunning = false
            private set

        fun startService(context: Context) {
            val intent = Intent(context, TraceMonitoringService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, TraceMonitoringService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var bufferPruningJob: Job? = null
    private var journeyCheckJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        isServiceRunning = true
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Trace:SensorCollectorLock")?.apply {
                setReferenceCounted(false)
            }
        } catch (e: Exception) {}
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as TraceApplication
        val notificationManager = app.container.notificationManager
        val sensorCollector = app.container.sensorCollector
        val repository = app.container.blackBoxRepository
        val settings = app.container.settingsManager
        val safetyRepo = app.container.safetyRepository

        when (intent?.action) {
            ACTION_STOP -> {
                sensorCollector.stop()
                bufferPruningJob?.cancel()
                journeyCheckJob?.cancel()
                releaseWakeLockSafely()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                isServiceRunning = false
                return START_NOT_STICKY
            }

            ACTION_PAUSE -> {
                sensorCollector.stop()
                settings.isMonitoringActive = false
                releaseWakeLockSafely()
                val notif = notificationManager.buildForegroundNotification(0, isPaused = true)
                startForegroundCompat(notif)
            }

            ACTION_RESUME, ACTION_START -> {
                settings.isMonitoringActive = true
                sensorCollector.start()
                acquireWakeLockSafely()

                val notif = notificationManager.buildForegroundNotification(0, isPaused = false)
                startForegroundCompat(notif)

                // Start periodic 60-minute buffer expiration cleaner
                if (bufferPruningJob == null || !bufferPruningJob!!.isActive) {
                    bufferPruningJob = serviceScope.launch {
                        while (isActive) {
                            try {
                                repository.pruneOldEvents()
                            } catch (e: Exception) {}
                            delay(60_000L) // every 1 minute
                        }
                    }
                }

                // Periodic Journey Overdue checker
                if (journeyCheckJob == null || !journeyCheckJob!!.isActive) {
                    journeyCheckJob = serviceScope.launch {
                        while (isActive) {
                            try {
                                val changed = safetyRepo.updateJourneyOverdueStatus()
                                if (changed) {
                                    val journey = safetyRepo.getJourney()
                                    if (journey.isOverdue) {
                                        notificationManager.showEmergencyAlert(
                                            "Journey Overdue Alert",
                                            "Destination: ${journey.destination}. Expected arrival has elapsed without check-in."
                                        )
                                    }
                                }
                            } catch (e: Exception) {}
                            delay(30_000L) // check every 30 seconds
                        }
                    }
                }
            }
        }

        return START_STICKY
    }

    private fun startForegroundCompat(notification: android.app.Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    TraceNotificationManager.NOTIFICATION_ID_FOREGROUND,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    TraceNotificationManager.NOTIFICATION_ID_FOREGROUND,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(TraceNotificationManager.NOTIFICATION_ID_FOREGROUND, notification)
            }
        } catch (e: Exception) {
            // Defensive fallback across custom OEM Android versions (e.g. Samsung OneUI, MIUI)
            try {
                startForeground(TraceNotificationManager.NOTIFICATION_ID_FOREGROUND, notification)
            } catch (ignored: Exception) {
                android.util.Log.w("TraceService", "Failed to start in foreground: ${e.message}")
            }
        }
    }

    private fun acquireWakeLockSafely() {
        try {
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(2 * 60 * 60 * 1000L) // Safety 2-hour timeout
            }
        } catch (e: Exception) {}
    }

    private fun releaseWakeLockSafely() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (e: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        releaseWakeLockSafely()
        val app = application as? TraceApplication
        app?.container?.sensorCollector?.stop()
        serviceScope.cancel()
        isServiceRunning = false
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

