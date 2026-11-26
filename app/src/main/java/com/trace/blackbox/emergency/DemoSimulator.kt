package com.trace.blackbox.emergency

import com.trace.blackbox.data.repository.BlackBoxRepository
import com.trace.blackbox.domain.model.EventCategory
import com.trace.blackbox.domain.model.IncidentTelemetry
import com.trace.blackbox.domain.model.SensorEventType
import com.trace.blackbox.domain.model.SensorObservation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

class DemoSimulator(
    private val blackBoxRepository: BlackBoxRepository,
    private val detectionEngine: DetectionEngine,
    private val onTriggerEmergency: ((String, IncidentTelemetry?) -> Unit)? = null
) {
    enum class Scenario {
        WALKING,
        VEHICLE_TRANSIT,
        SEVERE_CRASH,
        SLIP_AND_FALL
    }

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _currentScenario = MutableStateFlow<Scenario?>(null)
    val currentScenario: StateFlow<Scenario?> = _currentScenario.asStateFlow()

    @Volatile
    private var stopRequested = false

    fun stopScenario() {
        stopRequested = true
        _isRunning.value = false
        _currentScenario.value = null
    }

    /** New interface used by DemoSimulatorScreen */
    suspend fun runScenario(
        scenario: Scenario,
        onProgress: (String) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isRunning.value) {
            onError("A scenario is already running")
            return
        }
        stopRequested = false
        _isRunning.value = true
        _currentScenario.value = scenario
        try {
            runSimulationScenario(scenario, durationSeconds = 10, stepCallback = onProgress)
            onComplete()
        } catch (e: Exception) {
            onError(e.message ?: "Unknown error")
        } finally {
            _isRunning.value = false
            _currentScenario.value = null
        }
    }

    suspend fun runSimulationScenario(scenario: Scenario, durationSeconds: Int = 10, stepCallback: ((String) -> Unit)? = null) {
        val baseTime = System.currentTimeMillis()
        val baseLat = 28.6139 // New Delhi coordinates
        val baseLon = 77.2090

        when (scenario) {
            Scenario.WALKING -> {
                stepCallback?.invoke("Simulating normal pedestrian cadence (1.8 Hz)...")
                for (i in 0 until durationSeconds * 5) {
                    if (stopRequested) return
                    val t = baseTime + (i * 200)
                    val stepAcc = 9.8f + (1.2f * kotlin.math.sin(i * 0.8).toFloat())
                    val event = SensorObservation(
                        timestamp = t,
                        type = SensorEventType.ACCELERATION,
                        category = EventCategory.MOVEMENT,
                        x = 0.5f + Random.nextFloat() * 0.2f,
                        y = 1.0f + Random.nextFloat() * 0.3f,
                        z = stepAcc,
                        magnitude = stepAcc,
                        latitude = baseLat + (i * 0.00001),
                        longitude = baseLon + (i * 0.00001),
                        speed = 1.3f,
                        accuracy = 4.0f,
                        confidence = 1.0f,
                        isObservation = true,
                        isSimulated = true,
                        source = "Demo Simulator (Pedestrian)",
                        detail = "Walking step rhythm — event $i"
                    )
                    blackBoxRepository.recordObservation(event)
                    detectionEngine.processSensorSample(t, event.x, event.y, event.z, isSimulated = true)
                    if (i % 10 == 0) stepCallback?.invoke("Walking step ${i + 1} of ${durationSeconds * 5} recorded")
                    delay(50)
                }
                stepCallback?.invoke("Walking simulation completed. ${durationSeconds * 5} events written to buffer.")
            }

            Scenario.VEHICLE_TRANSIT -> {
                stepCallback?.invoke("Simulating vehicle movement (smooth acceleration & turning)...")
                for (i in 0 until durationSeconds * 5) {
                    if (stopRequested) return
                    val t = baseTime + (i * 200)
                    val forwardAcc = 9.8f + (2.0f * kotlin.math.cos(i * 0.2).toFloat())
                    val turnGyro = 0.8f * kotlin.math.sin(i * 0.3).toFloat()
                    val event = SensorObservation(
                        timestamp = t,
                        type = SensorEventType.ACCELERATION,
                        category = EventCategory.MOVEMENT,
                        x = turnGyro * 2f,
                        y = 3.5f,
                        z = forwardAcc,
                        magnitude = forwardAcc,
                        latitude = baseLat + (i * 0.0001),
                        longitude = baseLon + (i * 0.00015),
                        speed = 14.5f,
                        accuracy = 3.0f,
                        confidence = 1.0f,
                        isObservation = true,
                        isSimulated = true,
                        source = "Demo Simulator (Vehicle)",
                        detail = "Vehicle cruising at ~52 km/h"
                    )
                    blackBoxRepository.recordObservation(event)
                    detectionEngine.processSensorSample(t, event.x, event.y, event.z, 0f, 0f, turnGyro, isSimulated = true)
                    if (i % 10 == 0) stepCallback?.invoke("Vehicle frame ${i + 1}: speed=14.5 m/s gyro=${String.format("%.2f", turnGyro)} rad/s")
                    delay(50)
                }
                stepCallback?.invoke("Vehicle transit simulation completed.")
            }

            Scenario.SEVERE_CRASH -> {
                stepCallback?.invoke("Phase 1: Pre-crash vehicle motion...")
                for (i in 0 until 5) {
                    if (stopRequested) return
                    val t = baseTime + (i * 200)
                    val ev = SensorObservation(
                        timestamp = t,
                        type = SensorEventType.ACCELERATION,
                        category = EventCategory.MOVEMENT,
                        x = 1.0f, y = 4.0f, z = 9.8f, magnitude = 10.6f,
                        latitude = baseLat, longitude = baseLon, speed = 18.0f,
                        isObservation = true, isSimulated = true, source = "Demo Simulator (Crash)",
                        detail = "Vehicle cruising before deceleration"
                    )
                    blackBoxRepository.recordObservation(ev)
                    delay(30)
                }

                stepCallback?.invoke("Phase 2: HIGH-G IMPACT (43.8 m/s² = ~4.5G)...")
                val impactTime = baseTime + 1200
                val impactEv = SensorObservation(
                    timestamp = impactTime,
                    type = SensorEventType.IMPACT,
                    category = EventCategory.IMPACT,
                    x = 24.0f, y = -32.0f, z = 18.0f,
                    magnitude = 43.8f,
                    latitude = baseLat + 0.0003, longitude = baseLon + 0.0004, speed = 0.0f,
                    confidence = 0.95f,
                    isObservation = true, isSimulated = true, source = "Demo Simulator (Crash)",
                    detail = "Sudden deceleration spike: 43.8 m/s²"
                )
                blackBoxRepository.recordObservation(impactEv)

                val gyroEv = SensorObservation(
                    timestamp = impactTime + 50,
                    type = SensorEventType.GYROSCOPE,
                    category = EventCategory.MOVEMENT,
                    x = 5.2f, y = 7.1f, z = 3.8f,
                    magnitude = 9.5f,
                    confidence = 0.95f,
                    isObservation = true, isSimulated = true, source = "Demo Simulator (Crash)",
                    detail = "Rotational spin: 9.5 rad/s"
                )
                blackBoxRepository.recordObservation(gyroEv)

                stepCallback?.invoke("Phase 3: Post-impact immobility (6 samples)...")
                for (i in 0 until 6) {
                    if (stopRequested) return
                    val t = impactTime + 300 + (i * 300)
                    val stillEv = SensorObservation(
                        timestamp = t,
                        type = SensorEventType.INACTIVITY,
                        category = EventCategory.INACTIVITY,
                        x = 0.05f, y = 0.02f, z = 9.8f,
                        magnitude = 9.8f,
                        latitude = baseLat + 0.0003, longitude = baseLon + 0.0004, speed = 0f,
                        confidence = 0.95f,
                        isObservation = false, isSimulated = true, source = "Demo Simulator (Crash)",
                        detail = "Zero motion post-impact (variance: 0.002)"
                    )
                    blackBoxRepository.recordObservation(stillEv)
                    delay(30)
                }

                val detection = detectionEngine.processSensorSample(
                    impactTime + 2000,
                    accelX = 24.0f, accelY = -32.0f, accelZ = 18.0f,
                    gyroX = 5.2f, gyroY = 7.1f, gyroZ = 3.8f,
                    isSimulated = true
                )

                stepCallback?.invoke("Detection result: ${detection.description} (confidence=${String.format("%.0f", detection.confidenceScore * 100)}%)")
                onTriggerEmergency?.invoke("SIMULATED_VEHICLE_CRASH", detection.telemetry)
                stepCallback?.invoke("Emergency countdown triggered — this is a DEMO.")
            }

            Scenario.SLIP_AND_FALL -> {
                stepCallback?.invoke("Simulating free-fall → floor impact sequence...")
                val impactTime = baseTime + 1000

                val freeFall = SensorObservation(
                    timestamp = impactTime - 200,
                    type = SensorEventType.ACCELERATION,
                    category = EventCategory.MOVEMENT,
                    x = 0.2f, y = 0.1f, z = 1.5f, magnitude = 1.5f,
                    isObservation = true, isSimulated = true, source = "Demo Simulator (Fall)",
                    detail = "Free-fall: near-zero acceleration"
                )
                blackBoxRepository.recordObservation(freeFall)
                stepCallback?.invoke("Free-fall detected: accel dropped to 1.5 m/s²")

                val floorImpact = SensorObservation(
                    timestamp = impactTime,
                    type = SensorEventType.IMPACT,
                    category = EventCategory.IMPACT,
                    x = 12.0f, y = 18.0f, z = 16.0f, magnitude = 27.0f,
                    confidence = 0.85f,
                    isObservation = true, isSimulated = true, source = "Demo Simulator (Fall)",
                    detail = "Floor impact spike: 27.0 m/s²"
                )
                blackBoxRepository.recordObservation(floorImpact)
                stepCallback?.invoke("Floor impact: 27.0 m/s² spike recorded")

                val orientation = SensorObservation(
                    timestamp = impactTime + 200,
                    type = SensorEventType.ORIENTATION,
                    category = EventCategory.MOVEMENT,
                    x = 8.5f, y = 4.0f, z = 0.8f, magnitude = 9.8f,
                    confidence = 0.85f,
                    isObservation = true, isSimulated = true, source = "Demo Simulator (Fall)",
                    detail = "Prone orientation detected on floor"
                )
                blackBoxRepository.recordObservation(orientation)
                stepCallback?.invoke("Prone orientation confirmed. Anomaly recorded in buffer.")
                
                val fallDetection = detectionEngine.processSensorSample(
                    impactTime + 500,
                    accelX = 12.0f, accelY = 18.0f, accelZ = 16.0f,
                    gyroX = 3.5f, gyroY = 2.0f, gyroZ = 1.0f,
                    isSimulated = true
                )
                onTriggerEmergency?.invoke("SIMULATED_SLIP_AND_FALL", fallDetection.telemetry)
                stepCallback?.invoke("Emergency countdown triggered — this is a DEMO.")
            }
        }
    }
}
