package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.Medication
import com.example.data.ScheduleCalculator

object MedicationAlarmScheduler {

    const val EXTRA_MED_ID = "extra_med_id"
    const val EXTRA_MED_NAME = "extra_med_name"
    const val EXTRA_MED_DOSAGE = "extra_med_dosage"
    const val EXTRA_MED_COLOR = "extra_med_color"
    const val EXTRA_SCHEDULED_MINUTES = "extra_scheduled_minutes"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_IS_TEST = "extra_is_test"

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(AlarmManager::class.java)
            am?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun scheduleNextAlarm(context: Context, medication: Medication) {
        cancelMedicationAlarm(context, medication.id)
        if (!medication.isActive) return

        val next = ScheduleCalculator.computeNextTrigger(medication) ?: return
        val (triggerMillis, scheduledMinutes) = next

        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            putExtra(EXTRA_MED_ID, medication.id)
            putExtra(EXTRA_MED_NAME, medication.name)
            putExtra(EXTRA_MED_DOSAGE, medication.dosage)
            putExtra(EXTRA_MED_COLOR, medication.colorArgb)
            putExtra(EXTRA_SCHEDULED_MINUTES, scheduledMinutes)
            putExtra(EXTRA_IS_SNOOZE, false)
            putExtra(EXTRA_IS_TEST, false)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeForMedication(medication.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        scheduleAt(context, triggerMillis, pendingIntent)
    }

    fun scheduleSnoozeAlarm(
        context: Context,
        medicationId: Long,
        medicationName: String,
        medicationDosage: String,
        colorArgb: Long,
        scheduledMinutes: Int,
        delayMinutes: Int = 10,
    ) {
        val triggerMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            putExtra(EXTRA_MED_ID, medicationId)
            putExtra(EXTRA_MED_NAME, medicationName)
            putExtra(EXTRA_MED_DOSAGE, medicationDosage)
            putExtra(EXTRA_MED_COLOR, colorArgb)
            putExtra(EXTRA_SCHEDULED_MINUTES, scheduledMinutes)
            putExtra(EXTRA_IS_SNOOZE, true)
            putExtra(EXTRA_IS_TEST, medicationId <= 0L)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            snoozeRequestCodeForMedication(medicationId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        scheduleAt(context, triggerMillis, pendingIntent)
    }

    fun cancelMedicationAlarm(context: Context, medicationId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val baseIntent = Intent(context, MedicationAlarmReceiver::class.java)

        val mainPi = PendingIntent.getBroadcast(
            context,
            requestCodeForMedication(medicationId),
            baseIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (mainPi != null) {
            am.cancel(mainPi)
            mainPi.cancel()
        }

        val snoozePi = PendingIntent.getBroadcast(
            context,
            snoozeRequestCodeForMedication(medicationId),
            baseIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (snoozePi != null) {
            am.cancel(snoozePi)
            snoozePi.cancel()
        }
    }

    private fun scheduleAt(context: Context, triggerMillis: Long, pendingIntent: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        try {
            if (canScheduleExactAlarms(context)) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    90001,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val info = AlarmManager.AlarmClockInfo(triggerMillis, showIntent)
                am.setAlarmClock(info, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    private fun requestCodeForMedication(medicationId: Long): Int =
        (medicationId.toInt() and 0x0FFFFFFF) + 1000

    private fun snoozeRequestCodeForMedication(medicationId: Long): Int =
        (medicationId.toInt() and 0x0FFFFFFF) + 20000
}
