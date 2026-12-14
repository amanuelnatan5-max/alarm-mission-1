package com.missionalarm.app.domain.state

import com.missionalarm.app.domain.model.DefaultMorningRoutine
import com.missionalarm.app.domain.model.MissionStep
import com.missionalarm.app.domain.model.MissionType
import com.missionalarm.app.domain.model.VerificationMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CompletedMissionSummary(
    val step: MissionStep,
    val completedAtMillis: Long
)

data class ActiveMissionState(
    val isAlarmRinging: Boolean = false,
    val strictMode: Boolean = true,
    val isTestRun: Boolean = false,
    val steps: List<MissionStep> = DefaultMorningRoutine.buildSteps(),
    val currentStepIndex: Int = 0,
    val currentReps: Int = 0,
    val sessionStartedAtMillis: Long = 0L,
    val completedAtMillis: Long? = null,
    val completedSteps: List<CompletedMissionSummary> = emptyList(),
    val isAllCompleted: Boolean = false
) {
    val currentStep: MissionStep?
        get() = steps.getOrNull(currentStepIndex)

    val totalSteps: Int
        get() = steps.size

    val completedCount: Int
        get() = completedSteps.size
}

class MissionEngine {
    private val _state = MutableStateFlow(ActiveMissionState())
    val state: StateFlow<ActiveMissionState> = _state.asStateFlow()

    fun startMissionSession(
        pushUpTarget: Int,
        squatTarget: Int,
        strictMode: Boolean,
        isTestRun: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val steps = DefaultMorningRoutine.buildSteps(pushUpTarget, squatTarget)
        _state.value = ActiveMissionState(
            isAlarmRinging = true,
            strictMode = strictMode,
            isTestRun = isTestRun,
            steps = steps,
            currentStepIndex = 0,
            currentReps = 0,
            sessionStartedAtMillis = nowMillis,
            completedAtMillis = null,
            completedSteps = emptyList(),
            isAllCompleted = false
        )
    }

    fun restoreMissionSession(
        pushUpTarget: Int,
        squatTarget: Int,
        strictMode: Boolean,
        isTestRun: Boolean,
        currentStepIndex: Int,
        currentReps: Int,
        sessionStartedAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val steps = DefaultMorningRoutine.buildSteps(pushUpTarget, squatTarget)
        val clampedIndex = currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
        val priorCompleted = steps.take(clampedIndex).map { step ->
            CompletedMissionSummary(step = step, completedAtMillis = nowMillis)
        }
        _state.value = ActiveMissionState(
            isAlarmRinging = true,
            strictMode = strictMode,
            isTestRun = isTestRun,
            steps = steps,
            currentStepIndex = clampedIndex,
            currentReps = currentReps.coerceAtLeast(0),
            sessionStartedAtMillis = if (sessionStartedAtMillis > 0L) sessionStartedAtMillis else nowMillis,
            completedAtMillis = null,
            completedSteps = priorCompleted,
            isAllCompleted = false
        )
    }

    /**
     * Updates live repetition progress for camera-verified exercise missions.
     * Automatically advances to the next mission when targetReps is reached.
     * Returns true if the entire 5-mission routine just completed.
     */
    fun updateCameraRepetitionCount(reps: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val current = _state.value
        if (!current.isAlarmRinging || current.isAllCompleted) return false
        val step = current.currentStep ?: return false
        if (step.verificationMode != VerificationMode.CAMERA_AI_POSE) return false

        val clampedReps = reps.coerceIn(0, step.targetReps)
        if (clampedReps >= step.targetReps) {
            return advanceCurrentStep(nowMillis)
        } else {
            _state.update { it.copy(currentReps = clampedReps) }
            return false
        }
    }

    /**
     * Confirms manual missions (Wash Face / Drink Water).
     * Rejects calls on camera-verified missions so exercises cannot be bypassed.
     */
    fun confirmManualMission(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val current = _state.value
        if (!current.isAlarmRinging || current.isAllCompleted) return false
        val step = current.currentStep ?: return false
        if (step.verificationMode != VerificationMode.MANUAL_CONFIRMATION) return false
        return advanceCurrentStep(nowMillis)
    }

    /**
     * Emergency exit is only permitted when strictMode is disabled.
     */
    fun canDismissWithoutCompleting(): Boolean {
        val current = _state.value
        return !current.strictMode || current.isAllCompleted
    }

    fun dismissIfAllowed(): Boolean {
        if (!canDismissWithoutCompleting()) return false
        _state.update { it.copy(isAlarmRinging = false) }
        return true
    }

    fun resetSession() {
        _state.value = ActiveMissionState()
    }

    fun getRepSummary(): Triple<Int, Int, Int> {
        val steps = _state.value.steps
        val p1 = steps.firstOrNull { it.type == MissionType.PUSH_UPS_SET_1 }?.targetReps ?: 0
        val sq = steps.firstOrNull { it.type == MissionType.BODYWEIGHT_SQUATS }?.targetReps ?: 0
        val p2 = steps.firstOrNull { it.type == MissionType.PUSH_UPS_SET_2 }?.targetReps ?: 0
        return Triple(p1, sq, p2)
    }

    private fun advanceCurrentStep(nowMillis: Long): Boolean {
        val current = _state.value
        val step = current.currentStep ?: return false
        val updatedCompleted = current.completedSteps + CompletedMissionSummary(step, nowMillis)
        val nextIndex = current.currentStepIndex + 1

        return if (nextIndex >= current.steps.size) {
            _state.value = current.copy(
                isAlarmRinging = false,
                currentStepIndex = current.steps.size - 1,
                currentReps = step.targetReps,
                completedSteps = updatedCompleted,
                completedAtMillis = nowMillis,
                isAllCompleted = true
            )
            true
        } else {
            _state.value = current.copy(
                isAlarmRinging = true,
                currentStepIndex = nextIndex,
                currentReps = 0,
                completedSteps = updatedCompleted,
                isAllCompleted = false
            )
            false
        }
    }
}
