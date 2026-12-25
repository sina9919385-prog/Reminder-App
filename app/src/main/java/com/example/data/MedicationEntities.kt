package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object TimeModes {
    const val FIXED_TIME = "FIXED_TIME"
    const val INTERVAL_HOURS = "INTERVAL_HOURS"
}

@Entity(tableName = "medications")
data class Medication(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val dosage: String = "",
    val colorArgb: Long = 0xFF0F6B5E,
    val everyDay: Boolean = true,
    val daysOfWeekCsv: String = "",
    val timeMode: String = TimeModes.FIXED_TIME,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val intervalHours: Int = 8,
    val fixedTimesCsv: String = "08:00",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "medication_logs")
data class MedicationLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val medicationId: Long,
    val medicationName: String,
    val dateKey: String,
    val scheduledTimeMinutes: Int,
    val takenAtMillis: Long = System.currentTimeMillis(),
)
