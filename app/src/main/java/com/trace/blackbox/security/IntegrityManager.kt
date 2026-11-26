package com.trace.blackbox.security

import java.security.MessageDigest

object IntegrityManager {
    private const val GENESIS_SEED = "TRACE_BLACKBOX_INTEGRITY_GENESIS_ROOT_V1"

    fun sha256(data: String): String {
        return sha256(data.toByteArray(Charsets.UTF_8))
    }

    fun sha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(bytes)
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun computeEventHash(
        id: Long,
        timestamp: Long,
        type: String,
        magnitude: Float,
        lat: Double?,
        lon: Double?,
        isSimulated: Boolean
    ): String {
        val raw = "$id|$timestamp|$type|$magnitude|${lat ?: "null"}|${lon ?: "null"}|$isSimulated"
        return sha256(raw)
    }

    fun computeChainedHash(previousHash: String?, currentEventHash: String): String {
        val prev = previousHash ?: sha256(GENESIS_SEED)
        return sha256("$prev->$currentEventHash")
    }

    fun generateManifest(
        incidentId: String,
        incidentType: String,
        startTime: Long,
        endTime: Long,
        eventCount: Int,
        eventHashes: List<String>,
        deviceInfo: String
    ): IncidentManifest {
        var rollingHash = sha256(GENESIS_SEED)
        for (eventHash in eventHashes) {
            rollingHash = computeChainedHash(rollingHash, eventHash)
        }

        val manifestContent = "$incidentId|$incidentType|$startTime|$endTime|$eventCount|$rollingHash|$deviceInfo"
        val manifestSignature = sha256("TRACE_MANIFEST_SIG:$manifestContent")

        return IncidentManifest(
            incidentId = incidentId,
            incidentType = incidentType,
            startTime = startTime,
            endTime = endTime,
            eventCount = eventCount,
            chainedRootHash = rollingHash,
            manifestHash = manifestSignature,
            algorithm = "SHA-256/CHAINED-AES-GCM",
            createdAt = System.currentTimeMillis()
        )
    }

    fun verifyEvidenceChain(manifest: IncidentManifest, eventHashes: List<String>): Boolean {
        if (eventHashes.size != manifest.eventCount) return false

        var rollingHash = sha256(GENESIS_SEED)
        for (eventHash in eventHashes) {
            rollingHash = computeChainedHash(rollingHash, eventHash)
        }

        return rollingHash.equals(manifest.chainedRootHash, ignoreCase = true)
    }
}

data class IncidentManifest(
    val incidentId: String,
    val incidentType: String,
    val startTime: Long,
    val endTime: Long,
    val eventCount: Int,
    val chainedRootHash: String,
    val manifestHash: String,
    val algorithm: String,
    val createdAt: Long
)

