package com.missionalarm.app.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.missionalarm.app.app.MainActivity
import com.missionalarm.app.ui.screens.ActiveMissionScreen
import com.missionalarm.app.ui.screens.CompletionScreen
import com.missionalarm.app.ui.theme.MissionAlarmTheme
import com.missionalarm.app.ui.theme.MissionBlack
import com.missionalarm.app.ui.viewmodel.ActiveMissionViewModel

class AlarmMissionActivity : ComponentActivity() {

    private val activeMissionVm: ActiveMissionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenAndWakeBehavior()
        enableEdgeToEdge()

        setContent {
            MissionAlarmTheme {
                val missionState by activeMissionVm.missionState.collectAsStateWithLifecycle()
                val cameraState by activeMissionVm.cameraState.collectAsStateWithLifecycle()

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MissionBlack
                ) {
                    if (missionState.isAllCompleted) {
                        CompletionScreen(
                            missionState = missionState,
                            onDone = {
                                activeMissionVm.resetSessionAfterCompletion()
                                startActivity(
                                    Intent(this@AlarmMissionActivity, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                )
                                finish()
                            }
                        )
                    } else if (missionState.isAlarmRinging) {
                        ActiveMissionScreen(
                            missionState = missionState,
                            cameraState = cameraState,
                            cameraAnalyzer = activeMissionVm.cameraAnalyzer,
                            onEnsureDetectorInitialized = activeMissionVm::ensureDetectorInitialized,
                            onToggleCameraLens = activeMissionVm::toggleCameraLens,
                            onRetryDetector = activeMissionVm::retryDetector,
                            onReportCameraError = activeMissionVm::reportCameraError,
                            onConfirmManualMission = activeMissionVm::confirmManualMission,
                            onDismissIfAllowed = {
                                activeMissionVm.dismissIfStrictModeDisabled()
                                finish()
                            }
                        )
                    } else {
                        finish()
                    }
                }
            }
        }
    }

    private fun configureLockScreenAndWakeBehavior() {
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }
}
