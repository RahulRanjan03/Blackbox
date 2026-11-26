package com.trace.blackbox

import com.trace.blackbox.security.IntegrityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntegrityManagerTest {

    @Test
    fun sha256_producesExpectedLengthAndConsistency() {
        val hash1 = IntegrityManager.sha256("test_sensor_payload_sample")
        val hash2 = IntegrityManager.sha256("test_sensor_payload_sample")
        val hash3 = IntegrityManager.sha256("different_sensor_payload")

        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hash3)
    }

    @Test
    fun computeEventHash_differsOnAlteredField() {
        val originalHash = IntegrityManager.computeEventHash(
            id = 1L,
            timestamp = 1700000000000L,
            type = "ACCELERATION",
            magnitude = 9.8f,
            lat = 28.6139,
            lon = 77.2090,
            isSimulated = false
        )

        // Altering timestamp must change hash
        val tamperedTimestamp = IntegrityManager.computeEventHash(
            id = 1L,
            timestamp = 1700000000001L,
            type = "ACCELERATION",
            magnitude = 9.8f,
            lat = 28.6139,
            lon = 77.2090,
            isSimulated = false
        )
        assertNotEquals(originalHash, tamperedTimestamp)

        // Altering magnitude must change hash
        val tamperedMagnitude = IntegrityManager.computeEventHash(
            id = 1L,
            timestamp = 1700000000000L,
            type = "ACCELERATION",
            magnitude = 9.9f,
            lat = 28.6139,
            lon = 77.2090,
            isSimulated = false
        )
        assertNotEquals(originalHash, tamperedMagnitude)

        // Altering simulated flag must change hash
        val tamperedSimulated = IntegrityManager.computeEventHash(
            id = 1L,
            timestamp = 1700000000000L,
            type = "ACCELERATION",
            magnitude = 9.8f,
            lat = 28.6139,
            lon = 77.2090,
            isSimulated = true
        )
        assertNotEquals(originalHash, tamperedSimulated)
    }

    @Test
    fun chainedHashing_detectsOrderTampering() {
        val hashA = IntegrityManager.sha256("event_A")
        val hashB = IntegrityManager.sha256("event_B")

        // Chain A -> B
        val chainAB = IntegrityManager.computeChainedHash(
            IntegrityManager.computeChainedHash(null, hashA),
            hashB
        )

        // Chain B -> A (inverted order)
        val chainBA = IntegrityManager.computeChainedHash(
            IntegrityManager.computeChainedHash(null, hashB),
            hashA
        )

        assertNotEquals(chainAB, chainBA)
    }

    @Test
    fun manifestGenerationAndVerification_succeedsForIntactEvidence() {
        val eventHashes = listOf(
            IntegrityManager.sha256("event_1"),
            IntegrityManager.sha256("event_2"),
            IntegrityManager.sha256("event_3")
        )

        val manifest = IntegrityManager.generateManifest(
            incidentId = "INC-2026-TEST-001",
            incidentType = "CRASH",
            startTime = 1000L,
            endTime = 5000L,
            eventCount = 3,
            eventHashes = eventHashes,
            deviceInfo = "TestDevice Pixel 8"
        )

        val isValid = IntegrityManager.verifyEvidenceChain(manifest, eventHashes)
        assertTrue("Evidence chain should verify for untampered hashes", isValid)
    }

    @Test
    fun manifestVerification_failsWhenSingleEventIsTampered() {
        val eventHashes = listOf(
            IntegrityManager.sha256("event_1"),
            IntegrityManager.sha256("event_2"),
            IntegrityManager.sha256("event_3")
        )

        val manifest = IntegrityManager.generateManifest(
            incidentId = "INC-2026-TEST-002",
            incidentType = "CRASH",
            startTime = 1000L,
            endTime = 5000L,
            eventCount = 3,
            eventHashes = eventHashes,
            deviceInfo = "TestDevice"
        )

        // Tamper with middle event
        val tamperedHashes = listOf(
            eventHashes[0],
            IntegrityManager.sha256("event_2_TAMPERED"),
            eventHashes[2]
        )

        val isValid = IntegrityManager.verifyEvidenceChain(manifest, tamperedHashes)
        assertFalse("Evidence chain verification must fail when an event hash is altered", isValid)
    }

    @Test
    fun manifestVerification_failsWhenEventCountDiffers() {
        val eventHashes = listOf(
            IntegrityManager.sha256("event_1"),
            IntegrityManager.sha256("event_2")
        )

        val manifest = IntegrityManager.generateManifest(
            incidentId = "INC-2026-TEST-003",
            incidentType = "FALL",
            startTime = 1000L,
            endTime = 3000L,
            eventCount = 2,
            eventHashes = eventHashes,
            deviceInfo = "TestDevice"
        )

        // Drop one event
        val truncatedHashes = listOf(eventHashes[0])
        val isValid = IntegrityManager.verifyEvidenceChain(manifest, truncatedHashes)
        assertFalse("Evidence chain verification must fail when event count does not match", isValid)
    }
}

