package com.trace.blackbox.di

import android.content.Context
import com.trace.blackbox.data.local.SettingsManager
import com.trace.blackbox.data.local.TraceDatabaseHelper
import com.trace.blackbox.data.repository.BlackBoxRepository
import com.trace.blackbox.data.repository.IncidentRepository
import com.trace.blackbox.data.repository.SafetyRepository
import com.trace.blackbox.emergency.DemoSimulator
import com.trace.blackbox.emergency.DetectionEngine
import com.trace.blackbox.emergency.EmergencyManager
import com.trace.blackbox.location.LocationTracker
import com.trace.blackbox.notifications.TraceNotificationManager
import com.trace.blackbox.security.EvidenceEncryptor
import com.trace.blackbox.sensors.SensorCollector

class AppContainer(val context: Context) {

    val dbHelper: TraceDatabaseHelper by lazy {
        TraceDatabaseHelper.getInstance(context)
    }

    val settingsManager: SettingsManager by lazy {
        SettingsManager.getInstance(context)
    }

    val locationTracker: LocationTracker by lazy {
        LocationTracker(context)
    }

    val evidenceEncryptor: EvidenceEncryptor by lazy {
        EvidenceEncryptor()
    }

    val detectionEngine: DetectionEngine by lazy {
        val sensitivity = when (settingsManager.detectionSensitivity) {
            "HIGH" -> DetectionEngine.Sensitivity.HIGH
            "LOW" -> DetectionEngine.Sensitivity.LOW
            else -> DetectionEngine.Sensitivity.MEDIUM
        }
        DetectionEngine(sensitivity)
    }

    val notificationManager: TraceNotificationManager by lazy {
        TraceNotificationManager(context)
    }

    val blackBoxRepository: BlackBoxRepository by lazy {
        BlackBoxRepository(dbHelper, settingsManager)
    }

    val incidentRepository: IncidentRepository by lazy {
        IncidentRepository(dbHelper, evidenceEncryptor)
    }

    val safetyRepository: SafetyRepository by lazy {
        SafetyRepository(dbHelper)
    }

    val emergencyManager: EmergencyManager by lazy {
        EmergencyManager(
            context = context,
            incidentRepository = incidentRepository,
            safetyRepository = safetyRepository,
            locationTracker = locationTracker,
            notificationManager = notificationManager,
            settings = settingsManager
        )
    }

    val sensorCollector: SensorCollector by lazy {
        SensorCollector(
            context = context,
            repository = blackBoxRepository,
            locationTracker = locationTracker,
            detectionEngine = detectionEngine,
            settings = settingsManager,
            onEmergencyDetected = { type, confidence, telemetry ->
                emergencyManager.triggerEmergencyCountdown(
                    reason = "Auto-Detected: $type (Confidence: ${(confidence * 100).toInt()}%)",
                    telemetry = telemetry
                )
            }
        )
    }

    val demoSimulator: DemoSimulator by lazy {
        DemoSimulator(
            blackBoxRepository = blackBoxRepository,
            detectionEngine = detectionEngine,
            onTriggerEmergency = { scenario, telemetry ->
                emergencyManager.triggerEmergencyCountdown(
                    reason = "SIMULATED SCENARIO: $scenario",
                    telemetry = telemetry
                )
            }
        )
    }
}

