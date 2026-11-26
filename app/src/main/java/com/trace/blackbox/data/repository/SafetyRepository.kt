package com.trace.blackbox.data.repository

import com.trace.blackbox.data.local.TraceDatabaseHelper
import com.trace.blackbox.domain.model.Journey
import com.trace.blackbox.domain.model.MedicalId
import com.trace.blackbox.domain.model.TrustedContact

class SafetyRepository(private val dbHelper: TraceDatabaseHelper) {

    suspend fun getMedicalId(): MedicalId = dbHelper.getMedicalId()

    suspend fun saveMedicalId(medicalId: MedicalId): Boolean = dbHelper.saveMedicalId(medicalId)

    suspend fun getTrustedContacts(): List<TrustedContact> = dbHelper.getTrustedContacts()

    suspend fun addContact(contact: TrustedContact): Long = dbHelper.insertContact(contact)

    suspend fun updateContact(contact: TrustedContact): Boolean = dbHelper.updateContact(contact)

    suspend fun deleteContact(id: Long): Boolean = dbHelper.deleteContact(id)

    suspend fun getJourney(): Journey = dbHelper.getJourney()

    suspend fun startJourney(destination: String, etaTimestamp: Long, checkInIntervalMinutes: Int, contactPhones: String): Boolean {
        val journey = Journey(
            id = 1,
            destination = destination,
            etaTimestamp = etaTimestamp,
            checkInIntervalMinutes = checkInIntervalMinutes,
            lastCheckInTimestamp = System.currentTimeMillis(),
            isActive = true,
            isOverdue = false,
            trustedContactPhones = contactPhones
        )
        return dbHelper.saveJourney(journey)
    }

    suspend fun checkInJourney(): Boolean {
        val current = dbHelper.getJourney()
        if (!current.isActive) return false
        val updated = current.copy(
            lastCheckInTimestamp = System.currentTimeMillis(),
            isOverdue = false
        )
        return dbHelper.saveJourney(updated)
    }

    suspend fun stopJourney(): Boolean {
        val current = dbHelper.getJourney()
        val stopped = current.copy(isActive = false, isOverdue = false)
        return dbHelper.saveJourney(stopped)
    }

    suspend fun updateJourneyOverdueStatus(): Boolean {
        val current = dbHelper.getJourney()
        if (!current.isActive) return false

        val now = System.currentTimeMillis()
        val intervalMillis = current.checkInIntervalMinutes * 60 * 1000L
        val isIntervalOverdue = (now - current.lastCheckInTimestamp) > intervalMillis
        val isEtaOverdue = now > current.etaTimestamp

        val isOverdue = isIntervalOverdue || isEtaOverdue
        if (isOverdue != current.isOverdue) {
            val updated = current.copy(isOverdue = isOverdue)
            dbHelper.saveJourney(updated)
            return true
        }
        return false
    }
}

