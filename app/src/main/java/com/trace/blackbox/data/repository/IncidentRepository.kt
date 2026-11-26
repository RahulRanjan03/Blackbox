package com.trace.blackbox.data.repository

import android.os.Build
import com.trace.blackbox.data.local.TraceDatabaseHelper
import com.trace.blackbox.domain.model.Incident
import com.trace.blackbox.domain.model.SensorObservation
import com.trace.blackbox.security.EvidenceEncryptor
import com.trace.blackbox.security.IncidentManifest
import com.trace.blackbox.security.IntegrityManager
import java.util.UUID

class IncidentRepository(
    private val dbHelper: TraceDatabaseHelper,
    private val encryptor: EvidenceEncryptor = EvidenceEncryptor()
) {
    suspend fun freezeIncident(
        type: String,
        latitude: Double? = null,
        longitude: Double? = null,
        address: String? = null
    ): Incident {
        val now = System.currentTimeMillis()
        val windowDurationMillis = 60 * 60 * 1000L // 60 minutes rolling evidence
        val startTime = now - windowDurationMillis
        val endTime = now

        // 1. Fetch all events in this 60m window
        val events = dbHelper.getEventsInTimeWindow(startTime, endTime)
        val eventHashes = events.map { it.sha256Hash.ifBlank { "00000000000000000000000000000000" } }

        // 2. Build Cryptographic Manifest
        val incidentId = "INC-" + UUID.randomUUID().toString().substring(0, 8).uppercase()
        val deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})"
        val manifest = IntegrityManager.generateManifest(
            incidentId = incidentId,
            incidentType = type,
            startTime = startTime,
            endTime = endTime,
            eventCount = events.size,
            eventHashes = eventHashes,
            deviceInfo = deviceInfo
        )

        // 3. Encrypt Sensitive Evidence Payload (AES-256-GCM)
        val plainSummary = buildString {
            append("TRACE EVIDENCE DUMP\n")
            append("Incident ID: $incidentId\n")
            append("Type: $type\n")
            append("Window: $startTime -> $endTime\n")
            append("Events count: ${events.size}\n")
            append("Location: ${latitude ?: "N/A"}, ${longitude ?: "N/A"}\n")
            append("Device: $deviceInfo\n")
            append("Manifest Hash: ${manifest.manifestHash}\n")
            append("Root Chain Hash: ${manifest.chainedRootHash}\n")
        }
        val encryptedData = encryptor.encryptString(plainSummary)

        val incident = Incident(
            id = incidentId,
            timestamp = now,
            type = type,
            status = "FROZEN",
            eventCount = events.size,
            startTime = startTime,
            endTime = endTime,
            latitude = latitude,
            longitude = longitude,
            locationAddress = address ?: if (latitude != null) "Lat: $latitude, Lon: $longitude" else "Location unavailable",
            manifestHash = manifest.manifestHash,
            chainedRootHash = manifest.chainedRootHash,
            encryptedData = encryptedData,
            isEncrypted = true
        )

        dbHelper.freezeIncident(incident, startTime, endTime)
        return incident
    }

    suspend fun getAllIncidents(): List<Incident> {
        return dbHelper.getAllIncidents()
    }

    suspend fun getIncidentById(id: String): Incident? {
        return dbHelper.getIncidentById(id)
    }

    suspend fun getEventsForIncident(id: String): List<SensorObservation> {
        return dbHelper.getEventsForIncident(id)
    }

    suspend fun verifyIncidentIntegrity(id: String): IntegrityVerificationResult {
        val incident = dbHelper.getIncidentById(id) ?: return IntegrityVerificationResult(
            isValid = false,
            message = "Incident record not found"
        )
        val events = dbHelper.getEventsForIncident(id)
        val eventHashes = events.map { it.sha256Hash }

        val manifest = IncidentManifest(
            incidentId = incident.id,
            incidentType = incident.type,
            startTime = incident.startTime,
            endTime = incident.endTime,
            eventCount = incident.eventCount,
            chainedRootHash = incident.chainedRootHash,
            manifestHash = incident.manifestHash,
            algorithm = "SHA-256/CHAINED-AES-GCM",
            createdAt = incident.timestamp
        )

        val verified = IntegrityManager.verifyEvidenceChain(manifest, eventHashes)
        return IntegrityVerificationResult(
            isValid = verified,
            calculatedHash = incident.chainedRootHash,
            eventCount = events.size,
            message = if (verified) "Evidence chain verified. No tampering detected." else "Hash mismatch! Evidence chain may have been altered."
        )
    }

    suspend fun exportIncidentJson(id: String): String {
        val incident = dbHelper.getIncidentById(id) ?: return "{ \"error\": \"Not found\" }"
        val events = dbHelper.getEventsForIncident(id)

        val eventsJson = events.joinToString(separator = ",", prefix = "[", postfix = "]") { ev ->
            """{"t":${ev.timestamp},"type":"${ev.type.name}","cat":"${ev.category.name}","mag":${ev.magnitude},"hash":"${ev.sha256Hash}","sim":${ev.isSimulated}}"""
        }

        return """
        {
          "trace_evidence_version": "1.0",
          "incident_id": "${incident.id}",
          "timestamp": ${incident.timestamp},
          "type": "${incident.type}",
          "status": "${incident.status}",
          "location": {
            "latitude": ${incident.latitude ?: "null"},
            "longitude": ${incident.longitude ?: "null"},
            "address": "${incident.locationAddress ?: "Unknown"}"
          },
          "manifest": {
            "event_count": ${incident.eventCount},
            "start_time": ${incident.startTime},
            "end_time": ${incident.endTime},
            "chained_root_hash": "${incident.chainedRootHash}",
            "manifest_hash": "${incident.manifestHash}",
            "algorithm": "SHA-256/AES-256-GCM"
          },
          "events_chain": $eventsJson
        }
        """.trimIndent()
    }
}

data class IntegrityVerificationResult(
    val isValid: Boolean,
    val calculatedHash: String = "",
    val eventCount: Int = 0,
    val message: String = ""
)

