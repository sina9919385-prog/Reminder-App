package com.example.data

import kotlinx.coroutines.flow.Flow

class MedicationRepository(
    private val medicationDao: MedicationDao,
    private val logDao: MedicationLogDao,
) {
    val allMedications: Flow<List<Medication>> = medicationDao.observeAll()

    val recentLogs: Flow<List<MedicationLog>> = logDao.observeRecentLogs()

    fun observeLogsForDate(dateKey: String): Flow<List<MedicationLog>> =
        logDao.observeLogsForDate(dateKey)

    suspend fun getAllActive(): List<Medication> = medicationDao.getAllActive()

    suspend fun getById(id: Long): Medication? = medicationDao.getById(id)

    suspend fun save(medication: Medication): Long {
        return if (medication.id == 0L) {
            medicationDao.insert(medication)
        } else {
            medicationDao.update(medication)
            medication.id
        }
    }

    suspend fun setActive(medication: Medication, active: Boolean) {
        medicationDao.update(medication.copy(isActive = active))
    }

    suspend fun delete(medication: Medication) {
        logDao.deleteForMedication(medication.id)
        medicationDao.delete(medication)
    }

    suspend fun markTaken(
        medicationId: Long,
        medicationName: String,
        dateKey: String,
        scheduledTimeMinutes: Int,
    ) {
        logDao.insert(
            MedicationLog(
                medicationId = medicationId,
                medicationName = medicationName,
                dateKey = dateKey,
                scheduledTimeMinutes = scheduledTimeMinutes,
            )
        )
    }

    suspend fun unmarkTaken(
        medicationId: Long,
        dateKey: String,
        scheduledTimeMinutes: Int,
    ) {
        logDao.deleteForSlot(medicationId, dateKey, scheduledTimeMinutes)
    }
}
