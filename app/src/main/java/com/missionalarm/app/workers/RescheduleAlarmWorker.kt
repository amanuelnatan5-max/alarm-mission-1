package com.missionalarm.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.missionalarm.app.app.MissionAlarmApplication
import java.time.Instant
import java.time.ZoneId

class RescheduleAlarmWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MissionAlarmApplication ?: return Result.failure()
        val config = app.settingsRepository.getAlarmConfig()

        // If a scheduled alarm window passed more than 15 minutes ago without completion,
        // log it as MISSED before scheduling the next occurrence.
        val lastTriggerMillis = app.settingsRepository.getLastScheduledTriggerMillis()
        val nowMillis = System.currentTimeMillis()
        if (lastTriggerMillis > 0L && nowMillis - lastTriggerMillis > 15 * 60 * 1000L) {
            val activeSnapshot = app.settingsRepository.getActiveSession()
            if (!activeSnapshot.active) {
                val scheduledDate = Instant.ofEpochMilli(lastTriggerMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                    .toString()
                app.historyRepository.recordMissedIfAbsent(
                    dateIso = scheduledDate,
                    scheduledTimeText = config.formattedTime(),
                    scheduledAtMillis = lastTriggerMillis,
                    strictModeUsed = config.strictMode
                )
            }
        }

        app.alarmScheduler.scheduleFromConfig(config)
        return Result.success()
    }
}
