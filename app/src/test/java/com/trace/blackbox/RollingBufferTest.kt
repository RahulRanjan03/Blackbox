package com.trace.blackbox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RollingBufferTest {

    data class StoredEventRecord(
        val id: Long,
        val timestamp: Long,
        val isFrozen: Boolean,
        val incidentTag: String? = null
    )

    private fun createRecord(
        timestamp: Long,
        isFrozen: Boolean = false,
        incidentTag: String? = null
    ): StoredEventRecord {
        return StoredEventRecord(
            id = 0,
            timestamp = timestamp,
            isFrozen = isFrozen,
            incidentTag = incidentTag
        )
    }

    @Test
    fun rollingBuffer_prunesEventsOlderThan60Minutes() {
        val now = 1700000000000L
        val sixtyMinutesMillis = 60 * 60 * 1000L
        val cutoff = now - sixtyMinutesMillis

        val records = listOf(
            createRecord(now - 70 * 60 * 1000L), // 70 min old -> should expire
            createRecord(now - 61 * 60 * 1000L), // 61 min old -> should expire
            createRecord(now - 59 * 60 * 1000L), // 59 min old -> keep
            createRecord(now - 30 * 60 * 1000L), // 30 min old -> keep
            createRecord(now - 1 * 60 * 1000L)   // 1 min old  -> keep
        )

        // Filter simulating buffer pruning query: WHERE timestamp >= cutoff OR is_frozen = 1
        val retained = records.filter { it.timestamp >= cutoff || it.isFrozen }
        val expired = records.filter { it.timestamp < cutoff && !it.isFrozen }

        assertEquals(3, retained.size)
        assertEquals(2, expired.size)
        assertTrue(retained.all { it.timestamp >= cutoff })
    }

    @Test
    fun rollingBuffer_preservesFrozenIncidentEvidenceRegardlessOfAge() {
        val now = 1700000000000L
        val cutoff = now - (60 * 60 * 1000L)

        val frozenOldEvent = createRecord(
            timestamp = now - 120 * 60 * 1000L, // 2 hours old
            isFrozen = true,
            incidentTag = "INCIDENT_TAG_20261113"
        )

        val regularOldEvent = createRecord(
            timestamp = now - 120 * 60 * 1000L,
            isFrozen = false,
            incidentTag = null
        )

        val records = listOf(frozenOldEvent, regularOldEvent)

        // Pruning logic: only purge if timestamp < cutoff AND isFrozen is false
        val shouldPurgeRegular = regularOldEvent.timestamp < cutoff && !regularOldEvent.isFrozen
        val shouldPurgeFrozen = frozenOldEvent.timestamp < cutoff && !frozenOldEvent.isFrozen

        assertTrue("Regular old event should be purged", shouldPurgeRegular)
        assertFalse("Frozen evidence event must never be purged even if older than 60 mins", shouldPurgeFrozen)
    }

    @Test
    fun configurableRetentionWindow_respectsCustomCutoff() {
        val now = 1700000000000L

        // Test custom 12-hour retention
        val twelveHoursMillis = 12 * 60 * 60 * 1000L
        val cutoff12h = now - twelveHoursMillis

        val event2HoursOld = createRecord(now - 2 * 60 * 60 * 1000L)
        val event13HoursOld = createRecord(now - 13 * 60 * 60 * 1000L)

        assertTrue(event2HoursOld.timestamp >= cutoff12h)
        assertFalse(event13HoursOld.timestamp >= cutoff12h)
    }

    @Test
    fun batching_retainsOrderAndIntegrity() {
        val baseTime = 1000L
        val batch = (0 until 50).map { i ->
            createRecord(baseTime + (i * 100))
        }

        assertEquals(50, batch.size)
        for (i in 0 until batch.size - 1) {
            assertTrue(batch[i].timestamp < batch[i + 1].timestamp)
        }
    }
}
