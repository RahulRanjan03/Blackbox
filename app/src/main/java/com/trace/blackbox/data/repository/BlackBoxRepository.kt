package com.trace.blackbox.data.repository

import android.content.Context
import com.trace.blackbox.data.local.SettingsManager
import com.trace.blackbox.data.local.TraceDatabaseHelper
import com.trace.blackbox.domain.model.BlackBoxStatus
import com.trace.blackbox.domain.model.SensorObservation
import com.trace.blackbox.security.IntegrityManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class BlackBoxRepository(
    private val dbHelper: TraceDatabaseHelper,
    private val settings: SettingsManager
) {
    private val _currentStatus = MutableStateFlow(BlackBoxStatus())
    val currentStatus: Flow<BlackBoxStatus> = _currentStatus.asStateFlow()

    suspend fun recordObservation(observation: SensorObservation): Long {
        val eventWithHash = if (observation.sha256Hash.isBlank()) {
            val hash = IntegrityManager.computeEventHash(
                id = 0,
                timestamp = observation.timestamp,
                type = observation.type.name,
                magnitude = observation.magnitude,
                lat = observation.latitude,
                lon = observation.longitude,
                isSimulated = observation.isSimulated
            )
            observation.copy(sha256Hash = hash)
        } else {
            observation
        }

        val id = dbHelper.insertSensorEvent(eventWithHash)
        refreshStatus(lastEvent = "${observation.type.name} (Mag: ${String.format("%.2f", observation.magnitude)} m/s²)")
        return id
    }

    suspend fun recordBatch(events: List<SensorObservation>) {
        if (events.isEmpty()) return
        val hashedEvents = events.map { ev ->
            if (ev.sha256Hash.isBlank()) {
                val h = IntegrityManager.computeEventHash(
                    id = 0,
                    timestamp = ev.timestamp,
                    type = ev.type.name,
                    magnitude = ev.magnitude,
                    lat = ev.latitude,
                    lon = ev.longitude,
                    isSimulated = ev.isSimulated
                )
                ev.copy(sha256Hash = h)
            } else ev
        }
        dbHelper.insertSensorEventBatch(hashedEvents)
        refreshStatus(lastEvent = "Batch recorded (${events.size} events)")
    }

    suspend fun pruneOldEvents(): Int {
        val retentionMillis = settings.retentionWindowMinutes * 60 * 1000L
        val cutoff = System.currentTimeMillis() - retentionMillis
        val count = dbHelper.pruneEventsOlderThan(cutoff)
        refreshStatus()
        return count
    }

    suspend fun clearBuffer(includeSimulatedOnly: Boolean = false): Int {
        val count = dbHelper.clearBuffer(includeSimulatedOnly)
        refreshStatus(lastEvent = "Buffer cleared")
        return count
    }

    suspend fun purgeAllData(): Boolean {
        val success = dbHelper.purgeAllData()
        refreshStatus(lastEvent = "All data permanently wiped")
        return success
    }

    suspend fun getRecentEvents(limit: Int = 100): List<SensorObservation> {
        return dbHelper.getRecentEvents(limit)
    }

    suspend fun getEventsInWindow(start: Long, end: Long): List<SensorObservation> {
        return dbHelper.getEventsInTimeWindow(start, end)
    }

    suspend fun refreshStatus(
        battery: Int? = null,
        isCharging: Boolean? = null,
        gpsActive: Boolean? = null,
        lastEvent: String? = null
    ) {
        val (count, oldest, newest) = dbHelper.getBufferStats()
        val size = dbHelper.getDatabaseSizeBytes()
        val current = _currentStatus.value

        _currentStatus.value = current.copy(
            isMonitoring = settings.isMonitoringActive,
            eventCountIn60Min = count,
            oldestEventTimestamp = oldest,
            newestEventTimestamp = newest,
            storageSizeBytes = size,
            batteryPercent = battery ?: current.batteryPercent,
            isCharging = isCharging ?: current.isCharging,
            gpsActive = gpsActive ?: current.gpsActive,
            lastEventSummary = lastEvent ?: current.lastEventSummary
        )
    }
}

