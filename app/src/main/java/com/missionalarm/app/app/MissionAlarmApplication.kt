package com.missionalarm.app.app

import android.app.Application
import com.missionalarm.app.alarm.AlarmScheduler
import com.missionalarm.app.alarm.NotificationHelper
import com.missionalarm.app.data.local.AlarmPreferencesDataStore
import com.missionalarm.app.data.local.MissionAlarmDatabase
import com.missionalarm.app.data.repository.AlarmSettingsRepository
import com.missionalarm.app.data.repository.MissionHistoryRepository
import com.missionalarm.app.domain.state.MissionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MissionAlarmApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var settingsRepository: AlarmSettingsRepository
        private set

    lateinit var historyRepository: MissionHistoryRepository
        private set

    lateinit var alarmScheduler: AlarmScheduler
        private set

    val missionEngine: MissionEngine by lazy { MissionEngine() }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)

        val prefsDataStore = AlarmPreferencesDataStore(this)
        settingsRepository = AlarmSettingsRepository(prefsDataStore)

        val database = MissionAlarmDatabase.getInstance(this)
        historyRepository = MissionHistoryRepository(database.missionHistoryDao())

        alarmScheduler = AlarmScheduler(this, settingsRepository)

        // Ensure default 06:30 daily alarm is scheduled on first launch
        appScope.launch {
            val config = settingsRepository.getAlarmConfig()
            alarmScheduler.scheduleFromConfig(config)
        }
    }
}
