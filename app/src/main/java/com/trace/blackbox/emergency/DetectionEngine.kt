package com.trace.blackbox.emergency

import com.trace.blackbox.domain.model.EventCategory
import com.trace.blackbox.domain.model.IncidentTelemetry
import com.trace.blackbox.domain.model.SensorEventType
import com.trace.blackbox.domain.model.SensorObservation
import kotlin.math.sqrt

class DetectionEngine(
    private var sensitivity: Sensitivity = Sensitivity.MEDIUM
) {
    enum class Sensitivity(val accelThreshold: Float, val gyroThreshold: Float) {
        LOW(32.0f, 6.0f),       // ~3.2g (severe vehicle crash only)
        MEDIUM(26.0f, 4.5f),    // ~2.65g (hard fall or crash)
        HIGH(20.0f, 3.2f)       // ~2.0g (sensitive fall)
    }

    fun setSensitivity(s: Sensitivity) {
        this.sensitivity = s
    }

    // Sliding window of recent magnitudes for immobility/inactivity analysis
    private val recentMagnitudes = ArrayDeque<Float>(30)
    private var lastPeakTimestamp = 0L
    private var peakAcceleration = 0f
    private var peakAngularVelocity = 0f
    private var hadOrientationFlip = false
    private var lastFreefallTimestamp = 0L
    private var freefallDetected = false
    private var detectedPosture = "Upright"

    data class DetectionResult(
        val isAnomaly: Boolean,
        val inferredType: SensorEventType?,
        val confidenceScore: Float,
        val description: String,
        val contributingSignals: List<String>,
        val telemetry: IncidentTelemetry? = null
    )

    fun processSensorSample(
        timestamp: Long,
        accelX: Float,
        accelY: Float,
        accelZ: Float,
        gyroX: Float = 0f,
        gyroY: Float = 0f,
        gyroZ: Float = 0f,
        speedKmh: Float? = null,
        isSimulated: Boolean = false
    ): DetectionResult {
        val accelMag = sqrt(accelX * accelX + accelY * accelY + accelZ * accelZ)
        val gyroMag = sqrt(gyroX * gyroX + gyroY * gyroY + gyroZ * gyroZ)

        // Track weightlessness / pre-fall phase (accelerometer magnitude drops < 5.8 m/s²)
        if (accelMag < 5.8f) {
            lastFreefallTimestamp = timestamp
        }

        // Maintain rolling window for inactivity variance
        if (recentMagnitudes.size >= 25) {
            recentMagnitudes.removeFirst()
        }
        recentMagnitudes.addLast(accelMag)

        val signals = mutableListOf<String>()
        var signalPoints = 0

        // Signal 0: Free-Fall Phase prior to Impact (hallmark of a human fall)
        val hadRecentFreefall = lastFreefallTimestamp > 0 && (timestamp - lastFreefallTimestamp) in 50L..1200L
        if (hadRecentFreefall && accelMag >= sensitivity.accelThreshold) {
            freefallDetected = true
            val freefallDelta = timestamp - lastFreefallTimestamp
            signals.add("Pre-impact free-fall weightlessness (${freefallDelta}ms prior)")
            signalPoints += 2
        }

        // Signal 1: High Acceleration Impact Spike
        if (accelMag >= sensitivity.accelThreshold) {
            signals.add("High acceleration spike: ${String.format("%.1f", accelMag)} m/s²")
            signalPoints += 2
            peakAcceleration = accelMag
            lastPeakTimestamp = timestamp
            recentMagnitudes.clear() // Reset immobility window to measure pure post-impact stillness
        } else if (lastPeakTimestamp > 0 && (timestamp - lastPeakTimestamp) <= 8000L) {
            // Carry forward preceding recent impact in current temporal window
            signals.add("Recent impact spike: ${String.format("%.1f", peakAcceleration)} m/s²")
            signalPoints += 2
            if (peakAngularVelocity >= sensitivity.gyroThreshold) {
                signalPoints += 1
            }
            if (freefallDetected) {
                signals.add("Pre-impact free-fall confirmed")
                signalPoints += 1
            }
        }

        // Signal 2: High Angular Velocity (Tumbling / Roll)
        if (gyroMag >= sensitivity.gyroThreshold) {
            signals.add("Violent rotational tumbling: ${String.format("%.2f", gyroMag)} rad/s")
            signalPoints += 1
            peakAngularVelocity = gyroMag
        }

        // Signal 3: Sudden Tilt / Posture Change (Device lying flat/prone)
        if (Math.abs(accelZ) < 3.0f && Math.abs(accelX) + Math.abs(accelY) > 8.0f) {
            signals.add("Horizontal orientation shift (prone position)")
            hadOrientationFlip = true
            detectedPosture = "Prone (Horizontal on ground)"
            signalPoints += 1
        } else if (hadOrientationFlip && lastPeakTimestamp > 0 && (timestamp - lastPeakTimestamp) <= 8000L) {
            signalPoints += 1
        } else if (Math.abs(accelZ) > 8.0f) {
            detectedPosture = "Upright"
        } else {
            detectedPosture = "Tilted / Irregular"
        }

        // Signal 4: Subsequent Inactivity / Immobility Window
        val timeSincePeak = timestamp - lastPeakTimestamp
        val isInactivityPeriod = lastPeakTimestamp > 0 && timeSincePeak in 1500L..8000L
        var immobilityVariance = 0f
        if (isInactivityPeriod && recentMagnitudes.size >= 15) {
            immobilityVariance = calculateVariance(recentMagnitudes)
            if (immobilityVariance < 0.25f) { // almost zero motion
                signals.add("Post-impact prolonged inactivity (variance: ${String.format("%.3f", immobilityVariance)})")
                signalPoints += 2
            } else if (immobilityVariance > 1.2f) {
                // False-alarm mitigation: active walking or picking up device negates fall posture
                hadOrientationFlip = false
            }
        }

        // Signal 5: Sudden Speed Drop (if GPS telemetry is available)
        if (speedKmh != null && speedKmh < 5.0f && lastPeakTimestamp > 0 && (timestamp - lastPeakTimestamp) <= 8000L) {
            signals.add("Post-impact vehicle standstill (< 5 km/h)")
            signalPoints += 1
        }

        // Multi-signal fusion confidence evaluation
        val confidence = when {
            signalPoints >= 4 -> 0.95f // High confidence crash or fall
            signalPoints == 3 -> 0.75f // Probable fall
            signalPoints == 2 -> 0.50f // Moderate impact
            signalPoints == 1 -> 0.30f // Isolated jerk
            else -> 0.0f
        }

        val isIncident = confidence >= 0.75f
        val inferredType = when {
            confidence >= 0.85f && peakAcceleration > 35f -> SensorEventType.CRASH_SUSPECTED
            confidence >= 0.75f -> SensorEventType.FALL_SUSPECTED
            confidence >= 0.50f -> SensorEventType.IMPACT
            else -> null
        }

        val telemetry = if (isIncident || signalPoints >= 2) {
            IncidentTelemetry(
                triggerType = inferredType?.name ?: "IMPACT_ANOMALY",
                confidenceScore = confidence,
                peakAcceleration = peakAcceleration,
                peakGForce = peakAcceleration / 9.80665f,
                peakAngularVelocity = peakAngularVelocity,
                freefallDetected = freefallDetected,
                freefallDurationMs = if (freefallDetected) (lastPeakTimestamp - lastFreefallTimestamp).coerceAtLeast(0L) else 0L,
                postImpactImmobilityMs = if (isInactivityPeriod) timeSincePeak else 0L,
                immobilityVariance = immobilityVariance,
                detectedPosture = detectedPosture,
                contributingSignals = signals,
                speedKmh = speedKmh,
                timestamp = timestamp
            )
        } else null

        return DetectionResult(
            isAnomaly = isIncident,
            inferredType = inferredType,
            confidenceScore = confidence,
            description = if (isIncident) {
                "Multi-signal anomaly detected ($signalPoints signals matched, confidence: ${(confidence * 100).toInt()}%)"
            } else "Normal motion pattern",
            contributingSignals = signals,
            telemetry = telemetry
        )
    }

    private fun calculateVariance(samples: Collection<Float>): Float {
        if (samples.isEmpty()) return 0f
        val mean = samples.average().toFloat()
        var sumSquares = 0f
        for (num in samples) {
            val diff = num - mean
            sumSquares += diff * diff
        }
        return sumSquares / samples.size
    }

    fun reset() {
        recentMagnitudes.clear()
        lastPeakTimestamp = 0L
        peakAcceleration = 0f
        peakAngularVelocity = 0f
        hadOrientationFlip = false
        lastFreefallTimestamp = 0L
        freefallDetected = false
        detectedPosture = "Upright"
    }
}


