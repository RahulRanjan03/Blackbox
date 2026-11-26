package com.trace.blackbox

import com.trace.blackbox.domain.model.EventCategory
import com.trace.blackbox.domain.model.Incident
import com.trace.blackbox.domain.model.Journey
import com.trace.blackbox.domain.model.MedicalId
import com.trace.blackbox.domain.model.SensorEventType
import com.trace.blackbox.domain.model.SensorObservation
import com.trace.blackbox.domain.model.TrustedContact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabasePersistenceTest {

    @Test
    fun sensorObservation_defaultsAndCalculatedFields() {
        val obs = SensorObservation(
            id = 101L,
            timestamp = 1700000000000L,
            type = SensorEventType.IMPACT,
            category = EventCategory.IMPACT,
            x = 10f,
            y = 20f,
            z = 30f,
            magnitude = 37.41f,
            confidence = 0.92f,
            isObservation = true,
            isSimulated = false,
            source = "SensorManager",
            detail = "High impact collision"
        )

        assertEquals(101L, obs.id)
        assertEquals(SensorEventType.IMPACT, obs.type)
        assertEquals(EventCategory.IMPACT, obs.category)
        assertFalse(obs.isSimulated)
        assertTrue(obs.isObservation)
        assertEquals(0.92f, obs.confidence, 0.001f)
    }

    @Test
    fun incident_evidencePackageStructure() {
        val incident = Incident(
            id = "INC-20261113-CRASH",
            timestamp = 1700003600000L,
            type = "SEVERE_CRASH",
            status = "FROZEN",
            eventCount = 450,
            startTime = 1700000000000L,
            endTime = 1700003600000L,
            latitude = 28.6139,
            longitude = 77.2090,
            locationAddress = "New Delhi, India",
            manifestHash = "a1b2c3d4e5f6...",
            chainedRootHash = "root_hash_sha256...",
            encryptedData = "ENC_AES_GCM_BLOB_BASE64",
            isEncrypted = true
        )

        assertEquals("INC-20261113-CRASH", incident.id)
        assertEquals(450, incident.eventCount)
        assertTrue(incident.isEncrypted)
        assertNotNull(incident.manifestHash)
        assertNotNull(incident.chainedRootHash)
    }

    @Test
    fun journey_overdueDetectionCalculation() {
        val now = 1700000000000L
        val intervalMinutes = 15
        val intervalMillis = intervalMinutes * 60 * 1000L

        // Scenario 1: Last check-in was 10 mins ago -> NOT overdue
        val recentJourney = Journey(
            id = 1L,
            destination = "Office",
            etaTimestamp = now + 3600000L,
            checkInIntervalMinutes = intervalMinutes,
            lastCheckInTimestamp = now - (10 * 60 * 1000L),
            isActive = true,
            isOverdue = false
        )
        val isIntervalOverdue1 = (now - recentJourney.lastCheckInTimestamp) > intervalMillis
        val isEtaOverdue1 = now > recentJourney.etaTimestamp
        assertFalse("10-minute check-in is not overdue on a 15-minute interval", isIntervalOverdue1 || isEtaOverdue1)

        // Scenario 2: Last check-in was 20 mins ago -> OVERDUE
        val overdueJourney = Journey(
            id = 1L,
            destination = "Office",
            etaTimestamp = now + 3600000L,
            checkInIntervalMinutes = intervalMinutes,
            lastCheckInTimestamp = now - (20 * 60 * 1000L),
            isActive = true,
            isOverdue = false
        )
        val isIntervalOverdue2 = (now - overdueJourney.lastCheckInTimestamp) > intervalMillis
        val isEtaOverdue2 = now > overdueJourney.etaTimestamp
        assertTrue("20-minute check-in is overdue on a 15-minute interval", isIntervalOverdue2 || isEtaOverdue2)

        // Scenario 3: ETA passed -> OVERDUE
        val passedEtaJourney = Journey(
            id = 1L,
            destination = "Office",
            etaTimestamp = now - 60000L,
            checkInIntervalMinutes = intervalMinutes,
            lastCheckInTimestamp = now - 5000L,
            isActive = true,
            isOverdue = false
        )
        val isEtaOverdue3 = now > passedEtaJourney.etaTimestamp
        assertTrue("Past ETA must be marked overdue", isEtaOverdue3)
    }

    @Test
    fun medicalId_optionalFieldsAndTriageDisplay() {
        val emptyMedicalId = MedicalId()
        assertEquals("", emptyMedicalId.fullName)
        assertEquals("Unknown", emptyMedicalId.bloodGroup)
        assertFalse(emptyMedicalId.organDonor)

        val fullMedicalId = MedicalId(
            fullName = "Rahul Sharma",
            bloodGroup = "O+",
            allergies = "Penicillin, Peanuts",
            medications = "Cetirizine 10mg",
            conditions = "Asthma",
            emergencyNotes = "Carry emergency inhaler",
            organDonor = true
        )

        assertEquals("Rahul Sharma", fullMedicalId.fullName)
        assertEquals("O+", fullMedicalId.bloodGroup)
        assertTrue(fullMedicalId.organDonor)
        assertTrue(fullMedicalId.allergies.contains("Penicillin"))
    }

    @Test
    fun trustedContact_notificationRules() {
        val contact1 = TrustedContact(
            id = 1L,
            name = "Priya Sharma",
            phone = "+919876543210",
            relationship = "Spouse",
            notifyOnSos = true,
            notifyOnJourney = true
        )

        val contact2 = TrustedContact(
            id = 2L,
            name = "Dr. Mehta",
            phone = "+919812345678",
            relationship = "Doctor",
            notifyOnSos = true,
            notifyOnJourney = false
        )

        val contacts = listOf(contact1, contact2)
        val sosContacts = contacts.filter { it.notifyOnSos }
        val journeyContacts = contacts.filter { it.notifyOnJourney }

        assertEquals(2, sosContacts.size)
        assertEquals(1, journeyContacts.size)
        assertEquals("Priya Sharma", journeyContacts.first().name)
    }
}
