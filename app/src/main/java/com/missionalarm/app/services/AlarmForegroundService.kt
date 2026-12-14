package com.missionalarm.app.services

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.missionalarm.app.alarm.NotificationHelper
import com.missionalarm.app.app.MissionAlarmApplication
import com.missionalarm.app.data.local.ActiveSessionSnapshot
import com.missionalarm.app.domain.model.AlarmConfig
import com.missionalarm.app.ui.AlarmMissionActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate

class AlarmForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stateObserverJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var previousAlarmVolume: Int? = null
    private var completionLoggedForSession = false

    private val app: MissionAlarmApplication
        get() = application as MissionAlarmApplication

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action

        // Immediately enter foreground to satisfy Android 8+ 5-second rule
        val initialNotification = NotificationHelper.buildAlarmNotification(
            context = this,
            title = "MISSION ALARM ACTIVE",
            contentText = "Complete all 5 morning missions to silence the alarm."
        )
        startForeground(NotificationHelper.ALARM_NOTIFICATION_ID, initialNotification)

        when (action) {
            ACTION_STOP_ALARM -> {
                if (app.missionEngine.canDismissWithoutCompleting()) {
                    stopAlarmAndService()
                }
            }

            ACTION_START_ALARM, ACTION_TEST_ALARM -> {
                val isTest = action == ACTION_TEST_ALARM
                completionLoggedForSession = false
                serviceScope.launch {
                    val config = app.settingsRepository.getAlarmConfig()
                    if (!isTest) {
                        // Queue the next day's alarm immediately
                        app.alarmScheduler.scheduleFromConfig(config)
                    }
                    app.missionEngine.startMissionSession(
                        pushUpTarget = config.pushUpTarget,
                        squatTarget = config.squatTarget,
                        strictMode = config.strictMode,
                        isTestRun = isTest
                    )
                    app.settingsRepository.saveActiveSession(
                        ActiveSessionSnapshot(
                            active = true,
                            isTestRun = isTest,
                            stepIndex = 0,
                            currentReps = 0,
                            startedAtMillis = System.currentTimeMillis()
                        )
                    )
                    beginAlerting(config)
                    launchMissionActivity()
                    observeMissionEngine()
                }
            }

            null -> {
                // Process recreation via START_STICKY: restore active mission if one was running
                serviceScope.launch {
                    val snapshot = app.settingsRepository.getActiveSession()
                    if (snapshot.active) {
                        val config = app.settingsRepository.getAlarmConfig()
                        app.missionEngine.restoreMissionSession(
                            pushUpTarget = config.pushUpTarget,
                            squatTarget = config.squatTarget,
                            strictMode = config.strictMode,
                            isTestRun = snapshot.isTestRun,
                            currentStepIndex = snapshot.stepIndex,
                            currentReps = snapshot.currentReps,
                            sessionStartedAtMillis = snapshot.startedAtMillis
                        )
                        beginAlerting(config)
                        launchMissionActivity()
                        observeMissionEngine()
                    } else {
                        stopAlarmAndService()
                    }
                }
            }
        }

        return START_STICKY
    }

    private fun observeMissionEngine() {
        stateObserverJob?.cancel()
        stateObserverJob = serviceScope.launch {
            app.missionEngine.state.collectLatest { state ->
                val step = state.currentStep
                if (state.isAlarmRinging && step != null) {
                    app.settingsRepository.saveActiveSession(
                        ActiveSessionSnapshot(
                            active = true,
                            isTestRun = state.isTestRun,
                            stepIndex = state.currentStepIndex,
                            currentReps = state.currentReps,
                            startedAtMillis = state.sessionStartedAtMillis
                        )
                    )
                    val notification = NotificationHelper.buildAlarmNotification(
                        context = this@AlarmForegroundService,
                        title = "${step.code}: ${step.title}",
                        contentText = "Progress ${state.currentStepIndex + 1}/${state.totalSteps} — ${step.subtitle}"
                    )
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NotificationHelper.ALARM_NOTIFICATION_ID, notification)
                }

                if (state.isAllCompleted && !completionLoggedForSession) {
                    completionLoggedForSession = true
                    // Silence sound & vibration immediately on completion of mission 05
                    stopAudioAndVibration()
                    app.settingsRepository.clearActiveSession()

                    if (!state.isTestRun) {
                        val config = app.settingsRepository.getAlarmConfig()
                        val (p1, sq, p2) = app.missionEngine.getRepSummary()
                        app.historyRepository.recordCompletion(
                            dateIso = LocalDate.now().toString(),
                            scheduledTimeText = config.formattedTime(),
                            startedAtMillis = state.sessionStartedAtMillis,
                            completedAtMillis = state.completedAtMillis ?: System.currentTimeMillis(),
                            pushUpSet1Reps = p1,
                            squatReps = sq,
                            pushUpSet2Reps = p2,
                            strictModeUsed = state.strictMode
                        )
                    }
                    stopAlarmAndService()
                } else if (!state.isAlarmRinging && !state.isAllCompleted) {
                    // Dismissed when strict mode is off
                    app.settingsRepository.clearActiveSession()
                    stopAlarmAndService()
                }
            }
        }
    }

    private fun beginAlerting(config: AlarmConfig) {
        acquireWakeLock()
        startAlarmSound(config)
        if (config.vibrationEnabled) {
            startVibration()
        } else {
            stopVibration()
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "MissionAlarm::ForegroundServiceWakeLock"
        ).apply {
            acquire(30 * 60 * 1000L) // Safety ceiling: 30 minutes
        }
    }

    private fun startAlarmSound(config: AlarmConfig) {
        stopAudioOnly()
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        if (previousAlarmVolume == null) {
            previousAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        }
        val targetVol = ((maxVol * config.alarmVolumePercent) / 100f).toInt().coerceIn(1, maxVol)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0)
        }

        val candidates = listOfNotNull(
            config.alarmToneUri?.let { runCatching { Uri.parse(it) }.getOrNull() },
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        )

        for (uri in candidates) {
            val started = runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(this@AlarmForegroundService, uri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                true
            }.getOrDefault(false)
            if (started) break
        }
    }

    private fun startVibration() {
        stopVibration()
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = vib
        if (vib.hasVibrator()) {
            val pattern = longArrayOf(0L, 650L, 300L, 650L, 500L)
            vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun stopAudioOnly() {
        runCatching {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        }
        mediaPlayer = null

        previousAlarmVolume?.let { prev ->
            runCatching {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, prev, 0)
            }
            previousAlarmVolume = null
        }
    }

    private fun stopVibration() {
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun stopAudioAndVibration() {
        stopAudioOnly()
        stopVibration()
    }

    private fun stopAlarmAndService() {
        stopAudioAndVibration()
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun launchMissionActivity() {
        val activityIntent = Intent(this, AlarmMissionActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        runCatching { startActivity(activityIntent) }
    }

    override fun onDestroy() {
        stateObserverJob?.cancel()
        stopAudioAndVibration()
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_ALARM = "com.missionalarm.app.ACTION_START_ALARM"
        const val ACTION_TEST_ALARM = "com.missionalarm.app.ACTION_TEST_ALARM"
        const val ACTION_STOP_ALARM = "com.missionalarm.app.ACTION_STOP_ALARM"

        fun startTestAlarm(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_TEST_ALARM
            }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun requestStopIfAllowed(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_STOP_ALARM
            }
            context.startService(intent)
        }
    }
}
