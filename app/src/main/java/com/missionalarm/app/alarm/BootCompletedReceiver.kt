package com.missionalarm.app.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.missionalarm.app.app.MissionAlarmApplication
import com.missionalarm.app.workers.RescheduleAlarmWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val supportedActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in supportedActions) return

        // Direct immediate reschedule via goAsync + WorkManager backup
        val pendingResult = goAsync()
        val app = context.applicationContext as? MissionAlarmApplication

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app != null) {
                    val config = app.settingsRepository.getAlarmConfig()
                    app.alarmScheduler.scheduleFromConfig(config)
                }
            } finally {
                pendingResult.finish()
            }
        }

        val workRequest = OneTimeWorkRequestBuilder<RescheduleAlarmWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "reschedule_alarm_work",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }
}
