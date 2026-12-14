package com.missionalarm.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.missionalarm.app.app.MissionAlarmApplication
import com.missionalarm.app.camera.CameraPoseAnalyzer
import com.missionalarm.app.detection.PoseDetectionFrameResult
import com.missionalarm.app.detection.PoseLandmarkerHelper
import com.missionalarm.app.detection.PushUpRepCounter
import com.missionalarm.app.detection.RepetitionCounter
import com.missionalarm.app.detection.SquatRepCounter
import com.missionalarm.app.domain.model.ExerciseFeedback
import com.missionalarm.app.domain.model.MissionType
import com.missionalarm.app.domain.model.PoseLandmarkPoint
import com.missionalarm.app.domain.model.VerificationMode
import com.missionalarm.app.domain.state.ActiveMissionState
import com.missionalarm.app.services.AlarmForegroundService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CameraDetectorUiState(
    val detectorInitialized: Boolean = false,
    val detectorError: String? = null,
    val useFrontCamera: Boolean = true,
    val landmarks: List<PoseLandmarkPoint> = emptyList(),
    val sourceImageWidth: Int = 480,
    val sourceImageHeight: Int = 640,
    val feedback: ExerciseFeedback = ExerciseFeedback()
)

class ActiveMissionViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MissionAlarmApplication
    val missionState: StateFlow<ActiveMissionState> = app.missionEngine.state

    private val _cameraState = MutableStateFlow(CameraDetectorUiState())
    val cameraState: StateFlow<CameraDetectorUiState> = _cameraState.asStateFlow()

    private var currentMissionType: MissionType? = null
    private var activeCounter: RepetitionCounter? = null
    private var poseLandmarkerHelper: PoseLandmarkerHelper? = null

    val cameraAnalyzer: CameraPoseAnalyzer by lazy {
        CameraPoseAnalyzer(
            poseLandmarkerHelper = getOrCreateHelper(),
            isFrontCameraProvider = { _cameraState.value.useFrontCamera }
        )
    }

    init {
        viewModelScope.launch {
            missionState.collectLatest { state ->
                val step = state.currentStep
                if (step != null && step.type != currentMissionType) {
                    currentMissionType = step.type
                    activeCounter = when (step.type) {
                        MissionType.PUSH_UPS_SET_1,
                        MissionType.PUSH_UPS_SET_2 -> PushUpRepCounter()
                        MissionType.BODYWEIGHT_SQUATS -> SquatRepCounter()
                        MissionType.WASH_FACE,
                        MissionType.DRINK_WATER -> null
                    }
                    _cameraState.update {
                        it.copy(
                            landmarks = emptyList(),
                            feedback = ExerciseFeedback()
                        )
                    }
                    if (step.verificationMode == VerificationMode.CAMERA_AI_POSE) {
                        ensureDetectorInitialized()
                    }
                }
            }
        }
    }

    fun ensureDetectorInitialized() {
        viewModelScope.launch(Dispatchers.Default) {
            val helper = getOrCreateHelper()
            val ok = helper.initialize()
            _cameraState.update {
                it.copy(
                    detectorInitialized = ok,
                    detectorError = if (ok) null else it.detectorError ?: "Failed to load pose detection model"
                )
            }
        }
    }

    fun retryDetector() {
        activeCounter?.reset()
        viewModelScope.launch(Dispatchers.Default) {
            poseLandmarkerHelper?.close()
            poseLandmarkerHelper = null
            _cameraState.update {
                it.copy(
                    detectorInitialized = false,
                    detectorError = null,
                    landmarks = emptyList(),
                    feedback = ExerciseFeedback(statusMessage = "Recalibrating pose detector...")
                )
            }
            val helper = getOrCreateHelper()
            val ok = helper.initialize()
            _cameraState.update {
                it.copy(
                    detectorInitialized = ok,
                    detectorError = if (ok) null else "Unable to start AI pose detector"
                )
            }
        }
    }

    fun toggleCameraLens() {
        activeCounter?.reset()
        _cameraState.update {
            it.copy(
                useFrontCamera = !it.useFrontCamera,
                landmarks = emptyList(),
                feedback = ExerciseFeedback(statusMessage = "Switching camera — align your body")
            )
        }
    }

    fun reportCameraError(message: String) {
        _cameraState.update { it.copy(detectorError = message) }
    }

    fun confirmManualMission() {
        app.missionEngine.confirmManualMission()
    }

    fun dismissIfStrictModeDisabled() {
        if (app.missionEngine.dismissIfAllowed()) {
            AlarmForegroundService.requestStopIfAllowed(app)
        }
    }

    fun resetSessionAfterCompletion() {
        app.missionEngine.resetSession()
    }

    private fun getOrCreateHelper(): PoseLandmarkerHelper {
        poseLandmarkerHelper?.let { return it }
        return PoseLandmarkerHelper(
            context = app,
            onResult = ::handlePoseResult,
            onError = { err ->
                _cameraState.update { it.copy(detectorError = err) }
            }
        ).also { poseLandmarkerHelper = it }
    }

    private fun handlePoseResult(result: PoseDetectionFrameResult) {
        val counter = activeCounter ?: return
        val feedback = counter.processFrame(result.landmarks)
        _cameraState.update {
            it.copy(
                detectorError = null,
                landmarks = result.landmarks,
                sourceImageWidth = result.imageWidth,
                sourceImageHeight = result.imageHeight,
                feedback = feedback
            )
        }

        // Only update MissionEngine when valid reps advance
        val currentState = missionState.value
        if (feedback.validReps != currentState.currentReps) {
            app.missionEngine.updateCameraRepetitionCount(feedback.validReps)
        }
    }

    override fun onCleared() {
        poseLandmarkerHelper?.close()
        poseLandmarkerHelper = null
        super.onCleared()
    }
}
