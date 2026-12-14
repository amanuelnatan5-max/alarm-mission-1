package com.missionalarm.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.missionalarm.app.domain.model.AlarmConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek

private val Context.alarmDataStore: DataStore<Preferences> by preferencesDataStore(name = "mission_alarm_prefs")

data class ActiveSessionSnapshot(
    val active: Boolean = false,
    val isTestRun: Boolean = false,
    val stepIndex: Int = 0,
    val currentReps: Int = 0,
    val startedAtMillis: Long = 0L
)

class AlarmPreferencesDataStore(private val context: Context) {

    private object Keys {
        val ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
        val ALARM_HOUR = intPreferencesKey("alarm_hour")
        val ALARM_MINUTE = intPreferencesKey("alarm_minute")
        val ENABLED_DAYS = stringSetPreferencesKey("enabled_days")
        val STRICT_MODE = booleanPreferencesKey("strict_mode")
        val PUSH_UP_TARGET = intPreferencesKey("push_up_target")
        val SQUAT_TARGET = intPreferencesKey("squat_target")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ALARM_TONE_URI = stringPreferencesKey("alarm_tone_uri")
        val ALARM_VOLUME_PERCENT = intPreferencesKey("alarm_volume_percent")

        // Persisted active alarm session for process recreation resilience
        val SESSION_ACTIVE = booleanPreferencesKey("session_active")
        val SESSION_IS_TEST = booleanPreferencesKey("session_is_test")
        val SESSION_STEP_INDEX = intPreferencesKey("session_step_index")
        val SESSION_CURRENT_REPS = intPreferencesKey("session_current_reps")
        val SESSION_STARTED_AT = longPreferencesKey("session_started_at")
        val LAST_SCHEDULED_TRIGGER_MILLIS = longPreferencesKey("last_scheduled_trigger_millis")
    }

    val alarmConfigFlow: Flow<AlarmConfig> = context.alarmDataStore.data.map { prefs ->
        val dayNames = prefs[Keys.ENABLED_DAYS]
        val parsedDays = if (dayNames == null) {
            DayOfWeek.entries.toSet()
        } else {
            dayNames.mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }.toSet()
        }

        AlarmConfig(
            enabled = prefs[Keys.ALARM_ENABLED] ?: true,
            hour = (prefs[Keys.ALARM_HOUR] ?: 6).coerceIn(0, 23),
            minute = (prefs[Keys.ALARM_MINUTE] ?: 30).coerceIn(0, 59),
            enabledDays = parsedDays,
            strictMode = prefs[Keys.STRICT_MODE] ?: true,
            pushUpTarget = (prefs[Keys.PUSH_UP_TARGET] ?: 10).coerceIn(1, 100),
            squatTarget = (prefs[Keys.SQUAT_TARGET] ?: 20).coerceIn(1, 150),
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            alarmToneUri = prefs[Keys.ALARM_TONE_URI],
            alarmVolumePercent = (prefs[Keys.ALARM_VOLUME_PERCENT] ?: 95).coerceIn(20, 100)
        )
    }

    suspend fun getAlarmConfigSnapshot(): AlarmConfig = alarmConfigFlow.first()

    suspend fun updateAlarmConfig(transform: (AlarmConfig) -> AlarmConfig) {
        val current = getAlarmConfigSnapshot()
        val updated = transform(current)
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.ALARM_ENABLED] = updated.enabled
            prefs[Keys.ALARM_HOUR] = updated.hour.coerceIn(0, 23)
            prefs[Keys.ALARM_MINUTE] = updated.minute.coerceIn(0, 59)
            prefs[Keys.ENABLED_DAYS] = updated.enabledDays.map { it.name }.toSet()
            prefs[Keys.STRICT_MODE] = updated.strictMode
            prefs[Keys.PUSH_UP_TARGET] = updated.pushUpTarget.coerceIn(1, 100)
            prefs[Keys.SQUAT_TARGET] = updated.squatTarget.coerceIn(1, 150)
            prefs[Keys.VIBRATION_ENABLED] = updated.vibrationEnabled
            if (updated.alarmToneUri.isNullOrBlank()) {
                prefs.remove(Keys.ALARM_TONE_URI)
            } else {
                prefs[Keys.ALARM_TONE_URI] = updated.alarmToneUri
            }
            prefs[Keys.ALARM_VOLUME_PERCENT] = updated.alarmVolumePercent.coerceIn(20, 100)
        }
    }

    suspend fun saveActiveSession(snapshot: ActiveSessionSnapshot) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.SESSION_ACTIVE] = snapshot.active
            prefs[Keys.SESSION_IS_TEST] = snapshot.isTestRun
            prefs[Keys.SESSION_STEP_INDEX] = snapshot.stepIndex
            prefs[Keys.SESSION_CURRENT_REPS] = snapshot.currentReps
            prefs[Keys.SESSION_STARTED_AT] = snapshot.startedAtMillis
        }
    }

    suspend fun clearActiveSession() {
        saveActiveSession(ActiveSessionSnapshot(active = false))
    }

    suspend fun getActiveSessionSnapshot(): ActiveSessionSnapshot {
        val prefs = context.alarmDataStore.data.first()
        return ActiveSessionSnapshot(
            active = prefs[Keys.SESSION_ACTIVE] ?: false,
            isTestRun = prefs[Keys.SESSION_IS_TEST] ?: false,
            stepIndex = prefs[Keys.SESSION_STEP_INDEX] ?: 0,
            currentReps = prefs[Keys.SESSION_CURRENT_REPS] ?: 0,
            startedAtMillis = prefs[Keys.SESSION_STARTED_AT] ?: 0L
        )
    }

    suspend fun setLastScheduledTriggerMillis(triggerMillis: Long) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.LAST_SCHEDULED_TRIGGER_MILLIS] = triggerMillis
        }
    }

    suspend fun getLastScheduledTriggerMillis(): Long {
        return context.alarmDataStore.data.first()[Keys.LAST_SCHEDULED_TRIGGER_MILLIS] ?: 0L
    }
}
