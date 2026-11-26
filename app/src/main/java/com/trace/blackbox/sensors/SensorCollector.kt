package com.trace.blackbox.sensors

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import com.trace.blackbox.data.local.SettingsManager
import com.trace.blackbox.data.repository.BlackBoxRepository
import com.trace.blackbox.domain.model.EventCategory
import com.trace.blackbox.domain.model.SensorEventType
import com.trace.blackbox.domain.model.SensorObservation
import com.trace.blackbox.emergency.DetectionEngine
import com.trace.blackbox.location.LocationTracker
import com.trace.blackbox.domain.model.IncidentTelemetry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class SensorCollector(
    private val context: Context,
    private val repository: BlackBoxRepository,
    private val locationTracker: LocationTracker,
    private val detectionEngine: DetectionEngine,
    private val settings: SettingsManager,
    private val onEmergencyDetected: ((String, Float, IncidentTelemetry?) -> Unit)? = null
) : SensorEventListener {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val orientationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private var isCollecting = false
    private var lastEmergencyTriggerTime = 0L

    // Batch buffer for energy-efficient I/O
    private val batchBuffer = mutableListOf<SensorObservation>()
    private val batchLock = Any()
    private var lastBatchFlushTime = System.currentTimeMillis()

    // Last recorded values
    private var lastAccelX = 0f
    private var lastAccelY = 0f
    private var lastAccelZ = 9.8f
    private var lastGyroX = 0f
    private var lastGyroY = 0f
    private var lastGyroZ = 0f

    // Battery Receiver
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else 100

                scope.launch {
                    repository.refreshStatus(battery = batteryPct, isCharging = isCharging)
                }
            }
        }
    }

    // Network Callback
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            recordConnectivityEvent(isConnected = true)
        }

        override fun onLost(network: Network) {
            recordConnectivityEvent(isConnected = false)
        }
    }

    fun start() {
        if (isCollecting || sensorManager == null) return

        // Respect user setting
        if (!settings.isMonitoringActive) return

        val delayUs = when (settings.samplingRateHz) {
            50 -> SensorManager.SENSOR_DELAY_FASTEST
            25 -> SensorManager.SENSOR_DELAY_GAME
            else -> SensorManager.SENSOR_DELAY_NORMAL // ~10Hz
        }

        accelSensor?.let { sensorManager.registerListener(this, it, delayUs) }
        gyroSensor?.let { sensorManager.registerListener(this, it, delayUs) }
        orientationSensor?.let { sensorManager.registerListener(this, it, delayUs) }

        try {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            context.registerReceiver(batteryReceiver, filter)
        } catch (e: Exception) {}

        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (e: Exception) {}

        locationTracker.startTracking()
        isCollecting = true
    }

    fun stop() {
        if (!isCollecting) return
        try {
            sensorManager?.unregisterListener(this)
            context.unregisterReceiver(batteryReceiver)
            connectivityManager?.unregisterNetworkCallback(networkCallback)
            locationTracker.stopTracking()
        } catch (e: Exception) {}

        flushBatch()
        isCollecting = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val now = System.currentTimeMillis()
        val loc = locationTracker.currentLocation.value

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                lastAccelX = event.values[0]
                lastAccelY = event.values[1]
                lastAccelZ = event.values[2]
                val mag = sqrt(lastAccelX * lastAccelX + lastAccelY * lastAccelY + lastAccelZ * lastAccelZ)

                val observation = SensorObservation(
                    timestamp = now,
                    type = SensorEventType.ACCELERATION,
                    category = EventCategory.MOVEMENT,
                    x = lastAccelX,
                    y = lastAccelY,
                    z = lastAccelZ,
                    magnitude = mag,
                    latitude = loc?.latitude,
                    longitude = loc?.longitude,
                    speed = loc?.speed,
                    accuracy = loc?.accuracy,
                    confidence = 1.0f,
                    isObservation = true,
                    isSimulated = false,
                    source = "Accelerometer (Hardware)",
                    detail = "Tri-axial acceleration"
                )
                queueObservation(observation)

                // Process in Detection Engine with speed telemetry
                val speedKmh = loc?.speed?.let { if (it >= 0f) it * 3.6f else null }
                val result = detectionEngine.processSensorSample(
                    timestamp = now,
                    accelX = lastAccelX,
                    accelY = lastAccelY,
                    accelZ = lastAccelZ,
                    gyroX = lastGyroX,
                    gyroY = lastGyroY,
                    gyroZ = lastGyroZ,
                    speedKmh = speedKmh,
                    isSimulated = false
                )

                if (result.isAnomaly && result.inferredType != null) {
                    val inferredObservation = SensorObservation(
                        timestamp = now,
                        type = result.inferredType,
                        category = EventCategory.IMPACT,
                        x = lastAccelX,
                        y = lastAccelY,
                        z = lastAccelZ,
                        magnitude = mag,
                        latitude = loc?.latitude,
                        longitude = loc?.longitude,
                        confidence = result.confidenceScore,
                        isObservation = false,
                        isSimulated = false,
                        source = "TRACE Detection Engine",
                        detail = result.description
                    )
                    queueObservation(inferredObservation)

                    // Trigger Emergency Alert with throttling to prevent spamming
                    if (now - lastEmergencyTriggerTime > 12_000L) {
                        lastEmergencyTriggerTime = now
                        onEmergencyDetected?.invoke(result.inferredType.name, result.confidenceScore, result.telemetry)
                    }
                }
            }

            Sensor.TYPE_GYROSCOPE -> {
                lastGyroX = event.values[0]
                lastGyroY = event.values[1]
                lastGyroZ = event.values[2]
                val mag = sqrt(lastGyroX * lastGyroX + lastGyroY * lastGyroY + lastGyroZ * lastGyroZ)

                // Only record significant rotational movement to conserve storage
                if (mag > 0.4f) {
                    val obs = SensorObservation(
                        timestamp = now,
                        type = SensorEventType.GYROSCOPE,
                        category = EventCategory.MOVEMENT,
                        x = lastGyroX,
                        y = lastGyroY,
                        z = lastGyroZ,
                        magnitude = mag,
                        latitude = loc?.latitude,
                        longitude = loc?.longitude,
                        confidence = 1.0f,
                        isObservation = true,
                        isSimulated = false,
                        source = "Gyroscope (Hardware)",
                        detail = "Angular velocity"
                    )
                    queueObservation(obs)
                }
            }

            Sensor.TYPE_ROTATION_VECTOR -> {
                val obs = SensorObservation(
                    timestamp = now,
                    type = SensorEventType.ORIENTATION,
                    category = EventCategory.MOVEMENT,
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2],
                    magnitude = 1.0f,
                    latitude = loc?.latitude,
                    longitude = loc?.longitude,
                    confidence = 1.0f,
                    isObservation = true,
                    isSimulated = false,
                    source = "Rotation Vector (Hardware)",
                    detail = "Device orientation posture"
                )
                queueObservation(obs)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun queueObservation(obs: SensorObservation) {
        synchronized(batchLock) {
            batchBuffer.add(obs)
            val elapsed = System.currentTimeMillis() - lastBatchFlushTime
            if (batchBuffer.size >= 10 || elapsed > 1500L) {
                flushBatch()
            }
        }
    }

    private fun flushBatch() {
        val toSave = synchronized(batchLock) {
            if (batchBuffer.isEmpty()) return
            val copy = ArrayList(batchBuffer)
            batchBuffer.clear()
            lastBatchFlushTime = System.currentTimeMillis()
            copy
        }
        scope.launch {
            repository.recordBatch(toSave)
        }
    }

    private fun recordConnectivityEvent(isConnected: Boolean) {
        val now = System.currentTimeMillis()
        val obs = SensorObservation(
            timestamp = now,
            type = SensorEventType.CONNECTIVITY,
            category = EventCategory.CONNECTIVITY,
            magnitude = if (isConnected) 1.0f else 0.0f,
            confidence = 1.0f,
            isObservation = true,
            isSimulated = false,
            source = "Network State Monitor",
            detail = if (isConnected) "Network link active" else "Network link lost (Offline Mode active)"
        )
        scope.launch {
            repository.recordObservation(obs)
        }
    }
}

