package com.trace.blackbox.domain.model

enum class SensorEventType {
    ACCELERATION,
    GYROSCOPE,
    ORIENTATION,
    LOCATION,
    BATTERY,
    CONNECTIVITY,
    IMPACT,
    INACTIVITY,
    FALL_SUSPECTED,
    CRASH_SUSPECTED,
    EMERGENCY_TRIGGER
}

enum class EventCategory {
    MOVEMENT,
    LOCATION,
    IMPACT,
    INACTIVITY,
    CONNECTIVITY,
    EMERGENCY
}

data class SensorObservation(
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: SensorEventType,
    val category: EventCategory,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val magnitude: Float = 0f,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val speed: Float? = null,
    val accuracy: Float? = null,
    val confidence: Float = 1.0f,
    val isObservation: Boolean = true,
    val isSimulated: Boolean = false,
    val source: String = "SensorManager",
    val detail: String = "",
    val sha256Hash: String = ""
)

data class IncidentTelemetry(
    val triggerType: String = "Manual SOS",
    val confidenceScore: Float = 1.0f,
    val peakAcceleration: Float = 0f,
    val peakGForce: Float = 0f,
    val peakAngularVelocity: Float = 0f,
    val freefallDetected: Boolean = false,
    val freefallDurationMs: Long = 0L,
    val postImpactImmobilityMs: Long = 0L,
    val immobilityVariance: Float = 0f,
    val detectedPosture: String = "Unknown",
    val contributingSignals: List<String> = emptyList(),
    val speedKmh: Float? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class Incident(
    val id: String,
    val timestamp: Long,
    val type: String,
    val status: String,
    val eventCount: Int,
    val startTime: Long,
    val endTime: Long,
    val latitude: Double?,
    val longitude: Double?,
    val locationAddress: String?,
    val manifestHash: String,
    val chainedRootHash: String,
    val encryptedData: String? = null,
    val isEncrypted: Boolean = true
)

data class MedicalId(
    val id: Int = 1,
    val fullName: String = "",
    val bloodGroup: String = "Unknown",
    val allergies: String = "",
    val medications: String = "",
    val conditions: String = "",
    val emergencyNotes: String = "",
    val organDonor: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class TrustedContact(
    val id: Long = 0,
    val name: String,
    val phone: String,
    val relationship: String,
    val notifyOnSos: Boolean = true,
    val notifyOnJourney: Boolean = true
)

data class Journey(
    val id: Long = 1,
    val destination: String = "",
    val etaTimestamp: Long = 0L,
    val checkInIntervalMinutes: Int = 15,
    val lastCheckInTimestamp: Long = 0L,
    val isActive: Boolean = false,
    val isOverdue: Boolean = false,
    val trustedContactPhones: String = ""
)

data class BlackBoxStatus(
    val isMonitoring: Boolean = false,
    val eventCountIn60Min: Int = 0,
    val oldestEventTimestamp: Long? = null,
    val newestEventTimestamp: Long? = null,
    val storageSizeBytes: Long = 0L,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val gpsActive: Boolean = false,
    val networkConnected: Boolean = true,
    val lastEventSummary: String = "No events recorded"
)

