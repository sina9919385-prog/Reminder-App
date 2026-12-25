package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Medication>>

    @Query("SELECT * FROM medications WHERE isActive = 1")
    suspend fun getAllActive(): List<Medication>

    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): Medication?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(medication: Medication): Long

    @Update
    suspend fun update(medication: Medication)

    @Delete
    suspend fun delete(medication: Medication)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MedicationLogDao {
    @Query("SELECT * FROM medication_logs WHERE dateKey = :dateKey ORDER BY takenAtMillis DESC")
    fun observeLogsForDate(dateKey: String): Flow<List<MedicationLog>>

    @Query("SELECT * FROM medication_logs ORDER BY takenAtMillis DESC LIMIT 50")
    fun observeRecentLogs(): Flow<List<MedicationLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: MedicationLog)

    @Query(
        "DELETE FROM medication_logs WHERE medicationId = :medicationId AND dateKey = :dateKey AND scheduledTimeMinutes = :scheduledTimeMinutes"
    )
    suspend fun deleteForSlot(medicationId: Long, dateKey: String, scheduledTimeMinutes: Int)

    @Query("DELETE FROM medication_logs WHERE medicationId = :medicationId")
    suspend fun deleteForMedication(medicationId: Long)
}
