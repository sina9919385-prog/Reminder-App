package com.example.data

import com.example.util.PersianFormat
import java.util.Calendar

data class ScheduledDose(
    val medication: Medication,
    val timeMinutes: Int,
    val isTakenToday: Boolean,
)

object ScheduleCalculator {

    fun isScheduledOnDay(medication: Medication, calendarDayOfWeek: Int): Boolean {
        if (medication.everyDay) return true
        val days = PersianFormat.parseDaysCsv(medication.daysOfWeekCsv)
        if (days.isEmpty()) return true
        return calendarDayOfWeek in days
    }

    /**
     * Returns sorted, unique minute-of-day values (0..1439) for this medication.
     */
    fun getDailyTimesMinutes(medication: Medication): List<Int> {
        return if (medication.timeMode == TimeModes.INTERVAL_HOURS) {
            val stepMinutes = (medication.intervalHours.coerceIn(1, 24)) * 60
            val startTotal = (medication.startHour.coerceIn(0, 23)) * 60 +
                (medication.startMinute.coerceIn(0, 59))
            val result = linkedSetOf<Int>()
            var offset = 0
            while (offset < 1440) {
                result.add((startTotal + offset) % 1440)
                offset += stepMinutes
            }
            result.sorted()
        } else {
            val parsed = parseFixedTimes(medication.fixedTimesCsv)
            if (parsed.isEmpty()) {
                listOf(medication.startHour.coerceIn(0, 23) * 60 + medication.startMinute.coerceIn(0, 59))
            } else {
                parsed
            }
        }
    }

    fun parseFixedTimes(csv: String): List<Int> {
        if (csv.isBlank()) return emptyList()
        return csv.split(",")
            .mapNotNull { token ->
                val parts = token.trim().split(":")
                if (parts.size != 2) return@mapNotNull null
                val h = parts[0].toIntOrNull() ?: return@mapNotNull null
                val m = parts[1].toIntOrNull() ?: return@mapNotNull null
                if (h in 0..23 && m in 0..59) h * 60 + m else null
            }
            .distinct()
            .sorted()
    }

    fun formatFixedTimesCsv(timesMinutes: List<Int>): String {
        return timesMinutes.distinct().sorted().joinToString(",") { total ->
            val h = (total / 60).toString().padStart(2, '0')
            val m = (total % 60).toString().padStart(2, '0')
            "$h:$m"
        }
    }

    fun formatTimeSummary(medication: Medication): String {
        val times = getDailyTimesMinutes(medication)
        return if (medication.timeMode == TimeModes.INTERVAL_HOURS) {
            val hoursPersian = PersianFormat.toPersianDigits(medication.intervalHours.coerceIn(1, 24))
            val timesText = times.joinToString("، ") { PersianFormat.formatTimeMinutes(it) }
            "هر $hoursPersian ساعت ($timesText)"
        } else {
            if (times.size == 1) {
                "ساعت ${PersianFormat.formatTimeMinutes(times.first())}"
            } else {
                "ساعت‌های " + times.joinToString("، ") { PersianFormat.formatTimeMinutes(it) }
            }
        }
    }

    /**
     * Computes the exact next future alarm trigger time in millis for this medication.
     * Returns pair of (triggerMillis, scheduledTimeMinutes).
     */
    fun computeNextTrigger(
        medication: Medication,
        nowMillis: Long = System.currentTimeMillis(),
    ): Pair<Long, Int>? {
        if (!medication.isActive) return null
        val times = getDailyTimesMinutes(medication)
        if (times.isEmpty()) return null

        val probe = Calendar.getInstance().apply { timeInMillis = nowMillis }
        // Search up to 8 days ahead so every weekday schedule is guaranteed to match
        for (dayOffset in 0..7) {
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = probe.timeInMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            if (!isScheduledOnDay(medication, dayCal.get(Calendar.DAY_OF_WEEK))) continue

            for (timeMinutes in times) {
                val candidate = Calendar.getInstance().apply {
                    timeInMillis = dayCal.timeInMillis
                    set(Calendar.HOUR_OF_DAY, timeMinutes / 60)
                    set(Calendar.MINUTE, timeMinutes % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (candidate.timeInMillis > nowMillis + 2_000L) {
                    return candidate.timeInMillis to timeMinutes
                }
            }
        }
        return null
    }
}
