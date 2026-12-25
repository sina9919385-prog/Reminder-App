package com.example.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.YousefPillsApplication
import com.example.util.PersianFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MedicationAlarmService : Service() {

    companion object {
        const val CHANNEL_ID = "yousef_medication_alarm_channel"
        const val NOTIFICATION_ID = 4401

        const val ACTION_START = "com.example.alarm.ACTION_START"
        const val ACTION_TAKEN = "com.example.alarm.ACTION_TAKEN"
        const val ACTION_SNOOZE = "com.example.alarm.ACTION_SNOOZE"
        const val ACTION_STOP = "com.example.alarm.ACTION_STOP"

        fun triggerTestAlarm(context: Context) {
            val intent = Intent(context, MedicationAlarmService::class.java).apply {
                action = ACTION_START
                putExtra(MedicationAlarmScheduler.EXTRA_MED_ID, -1L)
                putExtra(MedicationAlarmScheduler.EXTRA_MED_NAME, "قرص آزمایشی فشار")
                putExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE, "یک عدد همراه با یک لیوان آب")
                putExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, 0xFF0F6B5E)
                putExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, 0)
                putExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var currentMedId: Long = -1L
    private var currentMedName: String = ""
    private var currentMedDosage: String = ""
    private var currentMedColor: Long = 0xFF0F6B5E
    private var currentScheduledMinutes: Int = 0
    private var currentIsTest: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TAKEN -> {
                val medId = intent.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_ID, currentMedId)
                val medName = intent.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_NAME) ?: currentMedName
                val scheduledMinutes = intent.getIntExtra(
                    MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES,
                    currentScheduledMinutes,
                )
                val isTest = intent.getBooleanExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, currentIsTest)
                handleTakenAndStop(medId, medName, scheduledMinutes, isTest)
            }
            ACTION_SNOOZE -> {
                val medId = intent.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_ID, currentMedId)
                val medName = intent.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_NAME) ?: currentMedName
                val medDosage = intent.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE) ?: currentMedDosage
                val medColor = intent.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, currentMedColor)
                val scheduledMinutes = intent.getIntExtra(
                    MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES,
                    currentScheduledMinutes,
                )
                MedicationAlarmScheduler.scheduleSnoozeAlarm(
                    context = applicationContext,
                    medicationId = medId,
                    medicationName = medName,
                    medicationDosage = medDosage,
                    colorArgb = medColor,
                    scheduledMinutes = scheduledMinutes,
                    delayMinutes = 10,
                )
                stopAlarmAndService()
            }
            ACTION_STOP -> {
                stopAlarmAndService()
            }
            else -> {
                currentMedId = intent?.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_ID, -1L) ?: -1L
                currentMedName = intent?.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_NAME)
                    .orEmpty().ifBlank { "قرص روزانه" }
                currentMedDosage = intent?.getStringExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE).orEmpty()
                currentMedColor = intent?.getLongExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, 0xFF0F6B5E)
                    ?: 0xFF0F6B5E
                currentScheduledMinutes = intent?.getIntExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, 0) ?: 0
                currentIsTest = intent?.getBooleanExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, false) ?: false

                acquireWakeLock()
                startForegroundCompat(buildNotification())
                openAlarmActivity()

                serviceScope.launch {
                    val app = applicationContext as YousefPillsApplication
                    val settings = app.settingsStore.getSnapshot()
                    startAlarmSound(settings.alarmRingtoneUri)
                    if (settings.vibrateEnabled) {
                        startVibration()
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(): Notification {
        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MedicationAlarmScheduler.EXTRA_MED_ID, currentMedId)
            putExtra(MedicationAlarmScheduler.EXTRA_MED_NAME, currentMedName)
            putExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE, currentMedDosage)
            putExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, currentMedColor)
            putExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, currentScheduledMinutes)
            putExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, currentIsTest)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            5101,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val takenIntent = Intent(this, MedicationAlarmService::class.java).apply {
            action = ACTION_TAKEN
            putExtra(MedicationAlarmScheduler.EXTRA_MED_ID, currentMedId)
            putExtra(MedicationAlarmScheduler.EXTRA_MED_NAME, currentMedName)
            putExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, currentScheduledMinutes)
            putExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, currentIsTest)
        }
        val takenPi = PendingIntent.getService(
            this,
            5102,
            takenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val contentText = buildString {
            append("زمان خوردن $currentMedName است")
            if (currentMedDosage.isNotBlank()) {
                append(" • ")
                append(currentMedDosage)
            }
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("زمان مصرف دارو")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, "خوردم ✓", takenPi)
            .build()
    }

    private fun openAlarmActivity() {
        runCatching {
            val activityIntent = Intent(this, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MedicationAlarmScheduler.EXTRA_MED_ID, currentMedId)
                putExtra(MedicationAlarmScheduler.EXTRA_MED_NAME, currentMedName)
                putExtra(MedicationAlarmScheduler.EXTRA_MED_DOSAGE, currentMedDosage)
                putExtra(MedicationAlarmScheduler.EXTRA_MED_COLOR, currentMedColor)
                putExtra(MedicationAlarmScheduler.EXTRA_SCHEDULED_MINUTES, currentScheduledMinutes)
                putExtra(MedicationAlarmScheduler.EXTRA_IS_TEST, currentIsTest)
            }
            startActivity(activityIntent)
        }
    }

    private fun startAlarmSound(customUriString: String?) {
        stopAlarmSound()
        val candidateUris = buildList {
            if (!customUriString.isNullOrBlank()) {
                runCatching { Uri.parse(customUriString) }.getOrNull()?.let { add(it) }
            }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { add(it) }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { add(it) }
        }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        for (uri in candidateUris) {
            val started = runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(audioAttrs)
                    setDataSource(applicationContext, uri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                true
            }.getOrDefault(false)
            if (started) return
        }
    }

    private fun stopAlarmSound() {
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        mediaPlayer = null
    }

    private fun startVibration() {
        stopVibration()
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        vibrator = vib
        val pattern = longArrayOf(0, 600, 450, 600, 800)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(pattern, 0)
        }
    }

    private fun stopVibration() {
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "YousefPills:MedicationAlarmLock",
        ).apply {
            acquire(5 * 60_000L) // Safety auto-release after 5 minutes
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun handleTakenAndStop(
        medId: Long,
        medName: String,
        scheduledMinutes: Int,
        isTest: Boolean,
    ) {
        stopAlarmSound()
        stopVibration()
        if (!isTest && medId > 0L) {
            serviceScope.launch(Dispatchers.IO) {
                val app = applicationContext as YousefPillsApplication
                app.repository.markTaken(
                    medicationId = medId,
                    medicationName = medName,
                    dateKey = PersianFormat.formatDateKey(),
                    scheduledTimeMinutes = scheduledMinutes,
                )
            }
        }
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopAlarmAndService() {
        stopAlarmSound()
        stopVibration()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAlarmSound()
        stopVibration()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }
}
