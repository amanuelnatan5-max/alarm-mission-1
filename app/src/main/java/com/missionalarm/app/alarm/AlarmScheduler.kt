package com.missionalarm.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.missionalarm.app.app.MainActivity
import com.missionalarm.app.data.repository.AlarmSettingsRepository
import com.missionalarm.app.domain.model.AlarmConfig
import kotlinx.coroutines.runBlocking
import java.time.ZonedDateTime

class AlarmScheduler(
    private val context: Context,
    private val settingsRepository: AlarmSettingsRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleFromConfig(config: AlarmConfig): Long? {
        cancelAlarm()

        val nextTrigger = AlarmScheduleCalculator.computeNextTrigger(config, ZonedDateTime.now())
        if (nextTrigger == null) {
            runBlocking { settingsRepository.setLastScheduledTriggerMillis(0L) }
            return null
        }

        val triggerMillis = nextTrigger.toInstant().toEpochMilli()
        val alarmPendingIntent = buildTriggerPendingIntent()

        if (canScheduleExactAlarms()) {
            val showIntent = PendingIntent.getActivity(
                context,
                SHOW_INTENT_REQUEST_CODE,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val clockInfo = AlarmManager.AlarmClockInfo(triggerMillis, showIntent)
            alarmManager.setAlarmClock(clockInfo, alarmPendingIntent)
        } else {
            // Fallback when exact alarm access has been revoked by the user
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                alarmPendingIntent
            )
        }

        runBlocking { settingsRepository.setLastScheduledTriggerMillis(triggerMillis) }
        return triggerMillis
    }

    fun cancelAlarm() {
        alarmManager.cancel(buildTriggerPendingIntent())
    }

    private fun buildTriggerPendingIntent(): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val ALARM_REQUEST_CODE = 1001
        private const val SHOW_INTENT_REQUEST_CODE = 1002
    }
}
