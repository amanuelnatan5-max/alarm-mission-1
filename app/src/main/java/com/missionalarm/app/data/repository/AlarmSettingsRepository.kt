package com.missionalarm.app.data.repository

import com.missionalarm.app.data.local.ActiveSessionSnapshot
import com.missionalarm.app.data.local.AlarmPreferencesDataStore
import com.missionalarm.app.domain.model.AlarmConfig
import kotlinx.coroutines.flow.Flow

class AlarmSettingsRepository(
    private val dataStore: AlarmPreferencesDataStore
) {
    val alarmConfig: Flow<AlarmConfig> = dataStore.alarmConfigFlow

    suspend fun getAlarmConfig(): AlarmConfig = dataStore.getAlarmConfigSnapshot()

    suspend fun setEnabled(enabled: Boolean) {
        dataStore.updateAlarmConfig { it.copy(enabled = enabled) }
    }

    suspend fun updateTime(hour: Int, minute: Int) {
        dataStore.updateAlarmConfig { it.copy(hour = hour, minute = minute) }
    }

    suspend fun updateDays(days: Set<java.time.DayOfWeek>) {
        dataStore.updateAlarmConfig { it.copy(enabledDays = days) }
    }

    suspend fun updateTargets(pushUpTarget: Int, squatTarget: Int) {
        dataStore.updateAlarmConfig {
            it.copy(
                pushUpTarget = pushUpTarget.coerceIn(1, 100),
                squatTarget = squatTarget.coerceIn(1, 150)
            )
        }
    }

    suspend fun updateStrictMode(strict: Boolean) {
        dataStore.updateAlarmConfig { it.copy(strictMode = strict) }
    }

    suspend fun updateSoundAndVibration(
        vibrationEnabled: Boolean,
        alarmToneUri: String?,
        alarmVolumePercent: Int
    ) {
        dataStore.updateAlarmConfig {
            it.copy(
                vibrationEnabled = vibrationEnabled,
                alarmToneUri = alarmToneUri,
                alarmVolumePercent = alarmVolumePercent.coerceIn(20, 100)
            )
        }
    }

    suspend fun saveActiveSession(snapshot: ActiveSessionSnapshot) = dataStore.saveActiveSession(snapshot)

    suspend fun clearActiveSession() = dataStore.clearActiveSession()

    suspend fun getActiveSession(): ActiveSessionSnapshot = dataStore.getActiveSessionSnapshot()

    suspend fun setLastScheduledTriggerMillis(millis: Long) = dataStore.setLastScheduledTriggerMillis(millis)

    suspend fun getLastScheduledTriggerMillis(): Long = dataStore.getLastScheduledTriggerMillis()
}
