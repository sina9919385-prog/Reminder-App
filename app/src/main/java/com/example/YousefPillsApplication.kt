package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.alarm.MedicationAlarmService
import com.example.data.AppDatabase
import com.example.data.MedicationRepository
import com.example.data.SettingsStore

class YousefPillsApplication : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var repository: MedicationRepository
        private set

    lateinit var settingsStore: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        repository = MedicationRepository(
            medicationDao = database.medicationDao(),
            logDao = database.medicationLogDao(),
        )
        settingsStore = SettingsStore(this)
        createAlarmNotificationChannel()
    }

    private fun createAlarmNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                MedicationAlarmService.CHANNEL_ID,
                getString(R.string.alarm_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = getString(R.string.alarm_channel_description)
                setSound(null, null) // Sound is looped by MedicationAlarmService on USAGE_ALARM
                enableVibration(false) // Vibration is controlled by service per user preference
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            manager?.createNotificationChannel(channel)
        }
    }
}
