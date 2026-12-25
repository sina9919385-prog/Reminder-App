package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.YousefPillsApplication
import com.example.alarm.MedicationAlarmScheduler
import com.example.data.AppSettings
import com.example.data.Medication
import com.example.data.MedicationLog
import com.example.data.ScheduleCalculator
import com.example.data.ScheduledDose
import com.example.data.ThemeMode
import com.example.util.PersianFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class TodayUiState(
    val dateKey: String = PersianFormat.formatDateKey(),
    val dateLabel: String = PersianFormat.todayPersianDateLabel(),
    val greeting: String = PersianFormat.formatGreeting(),
    val doses: List<ScheduledDose> = emptyList(),
    val takenCount: Int = 0,
    val totalCount: Int = 0,
    val nextDose: ScheduledDose? = null,
    val hasAnyMedications: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as YousefPillsApplication
    private val repository = app.repository
    private val settingsStore = app.settingsStore

    // Tick every 30 seconds so date rollover and "next dose" stay accurate while open
    private val clockTick = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
        }
    }

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings(),
    )

    val medications: StateFlow<List<Medication>> = repository.allMedications.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val currentDateKey = MutableStateFlow(PersianFormat.formatDateKey())

    private val todayLogs: StateFlow<List<MedicationLog>> = currentDateKey
        .flatMapLatest { dateKey -> repository.observeLogsForDate(dateKey) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val todayState: StateFlow<TodayUiState> = combine(
        medications,
        todayLogs,
        clockTick,
    ) { meds, logs, nowMillis ->
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dateKey = PersianFormat.formatDateKey(cal)
        if (currentDateKey.value != dateKey) {
            currentDateKey.value = dateKey
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val takenKeys = logs.map { it.medicationId to it.scheduledTimeMinutes }.toSet()

        val doses = meds
            .filter { it.isActive && ScheduleCalculator.isScheduledOnDay(it, dayOfWeek) }
            .flatMap { med ->
                ScheduleCalculator.getDailyTimesMinutes(med).map { minutes ->
                    ScheduledDose(
                        medication = med,
                        timeMinutes = minutes,
                        isTakenToday = (med.id to minutes) in takenKeys,
                    )
                }
            }
            .sortedWith(compareBy<ScheduledDose> { it.timeMinutes }.thenBy { it.medication.name })

        val nextDose = doses.firstOrNull { !it.isTakenToday && it.timeMinutes >= nowMinutes }
            ?: doses.firstOrNull { !it.isTakenToday }

        TodayUiState(
            dateKey = dateKey,
            dateLabel = PersianFormat.todayPersianDateLabel(cal),
            greeting = PersianFormat.formatGreeting(),
            doses = doses,
            takenCount = doses.count { it.isTakenToday },
            totalCount = doses.size,
            nextDose = nextDose,
            hasAnyMedications = meds.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    fun saveMedication(medication: Medication) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedId = repository.save(medication)
            val savedMed = medication.copy(id = savedId)
            MedicationAlarmScheduler.scheduleNextAlarm(app, savedMed)
        }
    }

    fun toggleMedicationActive(medication: Medication, active: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setActive(medication, active)
            if (active) {
                MedicationAlarmScheduler.scheduleNextAlarm(app, medication.copy(isActive = true))
            } else {
                MedicationAlarmScheduler.cancelMedicationAlarm(app, medication.id)
            }
        }
    }

    fun deleteMedication(medication: Medication) {
        viewModelScope.launch(Dispatchers.IO) {
            MedicationAlarmScheduler.cancelMedicationAlarm(app, medication.id)
            repository.delete(medication)
        }
    }

    fun toggleDoseTaken(dose: ScheduledDose) {
        val dateKey = todayState.value.dateKey
        viewModelScope.launch(Dispatchers.IO) {
            if (dose.isTakenToday) {
                repository.unmarkTaken(
                    medicationId = dose.medication.id,
                    dateKey = dateKey,
                    scheduledTimeMinutes = dose.timeMinutes,
                )
            } else {
                repository.markTaken(
                    medicationId = dose.medication.id,
                    medicationName = dose.medication.name,
                    dateKey = dateKey,
                    scheduledTimeMinutes = dose.timeMinutes,
                )
            }
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { settingsStore.setFontScale(scale) }
    }

    fun setRingtone(uri: String?, displayName: String) {
        viewModelScope.launch { settingsStore.setRingtone(uri, displayName) }
    }

    fun setVibrateEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setVibrateEnabled(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }
}
