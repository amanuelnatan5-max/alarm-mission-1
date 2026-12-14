package com.missionalarm.app.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.missionalarm.app.alarm.AlarmScheduleCalculator
import com.missionalarm.app.alarm.NotificationHelper
import com.missionalarm.app.app.MissionAlarmApplication
import com.missionalarm.app.data.repository.HistoryStats
import com.missionalarm.app.domain.model.AlarmConfig
import com.missionalarm.app.domain.model.DefaultMorningRoutine
import com.missionalarm.app.domain.model.MissionRecord
import com.missionalarm.app.domain.model.MissionStep
import com.missionalarm.app.services.AlarmForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatusSnapshot(
    val cameraGranted: Boolean = false,
    val notificationsGranted: Boolean = true,
    val exactAlarmGranted: Boolean = true,
    val fullScreenIntentGranted: Boolean = true,
    val batteryOptimizationIgnored: Boolean = false
) {
    val allCriticalGranted: Boolean
        get() = cameraGranted && notificationsGranted && exactAlarmGranted && fullScreenIntentGranted
}

data class HomeUiState(
    val config: AlarmConfig = AlarmConfig(),
    val nextScheduledLabel: String = "",
    val routineSteps: List<MissionStep> = DefaultMorningRoutine.buildSteps(),
    val stats: HistoryStats = HistoryStats(),
    val isAlarmRinging: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MissionAlarmApplication

    val uiState: StateFlow<HomeUiState> = combine(
        app.settingsRepository.alarmConfig,
        app.historyRepository.statsFlow,
        app.missionEngine.state
    ) { config, stats, missionState ->
        HomeUiState(
            config = config,
            nextScheduledLabel = AlarmScheduleCalculator.formatNextDayLabel(config),
            routineSteps = DefaultMorningRoutine.buildSteps(config.pushUpTarget, config.squatTarget),
            stats = stats,
            isAlarmRinging = missionState.isAlarmRinging
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun toggleAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            app.settingsRepository.setEnabled(enabled)
            val updated = app.settingsRepository.getAlarmConfig()
            app.alarmScheduler.scheduleFromConfig(updated)
        }
    }

    fun launchTestAlarm() {
        AlarmForegroundService.startTestAlarm(app)
    }
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MissionAlarmApplication

    val config: StateFlow<AlarmConfig> = app.settingsRepository.alarmConfig.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmConfig()
    )

    fun updateTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            app.settingsRepository.updateTime(hour, minute)
            reschedule()
        }
    }

    fun toggleDay(day: java.time.DayOfWeek) {
        viewModelScope.launch {
            val current = app.settingsRepository.getAlarmConfig().enabledDays.toMutableSet()
            if (day in current) {
                if (current.size > 1) current.remove(day)
            } else {
                current.add(day)
            }
            app.settingsRepository.updateDays(current)
            reschedule()
        }
    }

    fun selectAllDays() {
        viewModelScope.launch {
            app.settingsRepository.updateDays(java.time.DayOfWeek.entries.toSet())
            reschedule()
        }
    }

    fun updateTargets(pushUpTarget: Int, squatTarget: Int) {
        viewModelScope.launch {
            app.settingsRepository.updateTargets(pushUpTarget, squatTarget)
        }
    }

    fun updateStrictMode(strict: Boolean) {
        viewModelScope.launch {
            app.settingsRepository.updateStrictMode(strict)
        }
    }

    fun updateSoundAndVibration(vibrationEnabled: Boolean, toneUri: String?, volumePercent: Int) {
        viewModelScope.launch {
            app.settingsRepository.updateSoundAndVibration(vibrationEnabled, toneUri, volumePercent)
        }
    }

    private suspend fun reschedule() {
        val updated = app.settingsRepository.getAlarmConfig()
        app.alarmScheduler.scheduleFromConfig(updated)
    }
}

data class HistoryUiState(
    val records: List<MissionRecord> = emptyList(),
    val stats: HistoryStats = HistoryStats()
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MissionAlarmApplication

    val uiState: StateFlow<HistoryUiState> = combine(
        app.historyRepository.recordsFlow,
        app.historyRepository.statsFlow
    ) { records, stats ->
        HistoryUiState(records = records, stats = stats)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )
}

class PermissionsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MissionAlarmApplication

    private val _status = MutableStateFlow(readStatus())
    val status: StateFlow<PermissionStatusSnapshot> = _status.asStateFlow()

    fun refresh() {
        _status.value = readStatus()
    }

    private fun readStatus(): PermissionStatusSnapshot {
        val cameraGranted = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                app,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val exactAlarmGranted = app.alarmScheduler.canScheduleExactAlarms()
        val fullScreenGranted = NotificationHelper.canUseFullScreenIntent(app)
        val pm = app.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryIgnored = pm.isIgnoringBatteryOptimizations(app.packageName)

        return PermissionStatusSnapshot(
            cameraGranted = cameraGranted,
            notificationsGranted = notificationsGranted,
            exactAlarmGranted = exactAlarmGranted,
            fullScreenIntentGranted = fullScreenGranted,
            batteryOptimizationIgnored = batteryIgnored
        )
    }
}
