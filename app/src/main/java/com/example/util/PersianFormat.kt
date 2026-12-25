package com.example.util

import java.util.Calendar

object PersianFormat {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(number: Int): String = toPersianDigits(number.toString())

    fun formatTime(hour: Int, minute: Int): String {
        val h = hour.toString().padStart(2, '0')
        val m = minute.toString().padStart(2, '0')
        return toPersianDigits("$h:$m")
    }

    fun formatTimeMinutes(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        return formatTime(normalized / 60, normalized % 60)
    }

    fun formatGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..11 -> "صبح بخیر"
            in 12..16 -> "ظهر بخیر"
            in 17..20 -> "عصر بخیر"
            else -> "شب بخیر"
        }
    }

    // Calendar day constants aligned with Iranian week starting Saturday
    data class PersianWeekday(
        val calendarDay: Int,
        val fullName: String,
        val shortName: String,
    )

    val weekdays: List<PersianWeekday> = listOf(
        PersianWeekday(Calendar.SATURDAY, "شنبه", "ش"),
        PersianWeekday(Calendar.SUNDAY, "یک‌شنبه", "ی"),
        PersianWeekday(Calendar.MONDAY, "دوشنبه", "د"),
        PersianWeekday(Calendar.TUESDAY, "سه‌شنبه", "س"),
        PersianWeekday(Calendar.WEDNESDAY, "چهارشنبه", "چ"),
        PersianWeekday(Calendar.THURSDAY, "پنج‌شنبه", "پ"),
        PersianWeekday(Calendar.FRIDAY, "جمعه", "ج"),
    )

    fun dayName(calendarDay: Int): String =
        weekdays.firstOrNull { it.calendarDay == calendarDay }?.fullName ?: ""

    fun formatDaysSummary(everyDay: Boolean, daysCsv: String): String {
        if (everyDay) return "هر روز هفته"
        val selected = parseDaysCsv(daysCsv)
        if (selected.isEmpty() || selected.size == 7) return "هر روز هفته"
        return weekdays
            .filter { it.calendarDay in selected }
            .joinToString("، ") { it.fullName }
    }

    fun parseDaysCsv(daysCsv: String): Set<Int> {
        if (daysCsv.isBlank()) return emptySet()
        return daysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in Calendar.SUNDAY..Calendar.SATURDAY }
            .toSet()
    }

    fun formatDateKey(calendar: Calendar = Calendar.getInstance()): String {
        val y = calendar.get(Calendar.YEAR)
        val m = calendar.get(Calendar.MONTH) + 1
        val d = calendar.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    fun currentWeekdayName(): String {
        return dayName(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }

    // Approximate Shamsi (Solar Hijri) date for friendly Persian header display
    fun todayPersianDateLabel(calendar: Calendar = Calendar.getInstance()): String {
        val gy = calendar.get(Calendar.YEAR)
        val gm = calendar.get(Calendar.MONTH) + 1
        val gd = calendar.get(Calendar.DAY_OF_MONTH)
        val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
        val monthNames = listOf(
            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
        )
        val weekday = dayName(calendar.get(Calendar.DAY_OF_WEEK))
        val monthName = monthNames.getOrElse(jm - 1) { "" }
        return "$weekday ${toPersianDigits(jd)} $monthName ${toPersianDigits(jy)}"
    }

    private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }
}
