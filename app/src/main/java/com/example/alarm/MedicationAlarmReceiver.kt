package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.YousefPillsApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MedicationAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val medId = intent.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_ID, -1L)
        val medName = intent.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_NAME).orEmpty()
            .ifBlank { "قرص روزانه" }
        val medDosage = intent.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE).orEmpty()
        val medColor = intent.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, 0xFF0F6B5E)
        val scheduledMinutes = intent.getIntExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, 0)
        val isSnooze = intent.getBooleanExtra(MedicationAlarmScheduler.EXTRA_IS_SNOOZE, false)
        val isTest = intent.getBooleanExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, false)

        val serviceIntent = Intent(context, MedicationAlarmService::class.java).apply {
            action = MedicationAlarmService.ACTION_START
            putExtra(MedicationAlarmScheduler.EXTRA_MED_ID, medId)
            putExtra(MedicationAlarmScheduler.EXTRA_MED_NAME, medName)
            putExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE, medDosage)
            putExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, medColor)
            putExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, scheduledMinutes)
            putExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, isTest)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        // Immediately schedule the next regular occurrence so the chain never breaks
        if (!isSnooze && !isTest && medId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as YousefPillsApplication
                    val med = app.repository.getById(medId)
                    if (med != null && med.isActive) {
                        MedicationAlarmScheduler.scheduleNextAlarm(context.applicationContext, med)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
