package com.missionalarm.app.detection

import com.missionalarm.app.domain.model.ExerciseFeedback
import com.missionalarm.app.domain.model.ExercisePhase
import com.missionalarm.app.domain.model.PoseLandmarkPoint
import com.missionalarm.app.domain.model.VisibilityQuality

interface RepetitionCounter {
    fun processFrame(landmarks: List<PoseLandmarkPoint>): ExerciseFeedback
    fun reset()
}

/**
 * Push-up repetition counter using MediaPipe landmarks for shoulders, elbows, wrists, and hips.
 * Counts 1 rep only after a complete plank -> lowered chest -> full arm extension cycle.
 * Rejects shallow/partial reps and notifies when key joints are not visible.
 */
class PushUpRepCounter(
    private val minConfidence: Float = 0.45f
) : RepetitionCounter {

    private var validReps = 0
    private var rejectedAttempts = 0
    private var phase = ExercisePhase.CALIBRATING
    private var minAngleInCycle = 180f
    private var lastRejectionReason: String? = null
    private val angleSmoother = ExponentialAngleSmoother(alpha = 0.5f)

    override fun processFrame(landmarks: List<PoseLandmarkPoint>): ExerciseFeedback {
        if (landmarks.size <= PoseLandmarkIndices.RIGHT_ANKLE) {
            return noPersonFeedback()
        }

        val leftArm = extractArmSide(
            landmarks[PoseLandmarkIndices.LEFT_SHOULDER],
            landmarks[PoseLandmarkIndices.LEFT_ELBOW],
            landmarks[PoseLandmarkIndices.LEFT_WRIST],
            landmarks[PoseLandmarkIndices.LEFT_HIP]
        )
        val rightArm = extractArmSide(
            landmarks[PoseLandmarkIndices.RIGHT_SHOULDER],
            landmarks[PoseLandmarkIndices.RIGHT_ELBOW],
            landmarks[PoseLandmarkIndices.RIGHT_WRIST],
            landmarks[PoseLandmarkIndices.RIGHT_HIP]
        )

        val selected = when {
            leftArm != null && rightArm != null -> SelectedArm(
                elbowAngle = (leftArm.elbowAngle + rightArm.elbowAngle) / 2f,
                wristBelowShoulder = leftArm.wristBelowShoulder || rightArm.wristBelowShoulder,
                plankPostureValid = leftArm.plankPostureValid || rightArm.plankPostureValid
            )
            leftArm != null -> leftArm
            rightArm != null -> rightArm
            else -> null
        }

        if (selected == null) {
            return ExerciseFeedback(
                validReps = validReps,
                rejectedAttempts = rejectedAttempts,
                phase = ExercisePhase.CALIBRATING,
                visibilityQuality = VisibilityQuality.PARTIAL_BODY,
                primaryAngleDegrees = null,
                statusMessage = "Align camera so shoulders, elbows, wrists & hips are clearly visible",
                lastRejectionReason = lastRejectionReason
            )
        }

        if (!selected.wristBelowShoulder && phase == ExercisePhase.CALIBRATING) {
            return ExerciseFeedback(
                validReps = validReps,
                rejectedAttempts = rejectedAttempts,
                phase = ExercisePhase.CALIBRATING,
                visibilityQuality = VisibilityQuality.PARTIAL_BODY,
                primaryAngleDegrees = null,
                statusMessage = "Get into push-up plank position with hands supporting on the floor",
                lastRejectionReason = lastRejectionReason
            )
        }

        val smoothedAngle = angleSmoother.update(selected.elbowAngle)

        when (phase) {
            ExercisePhase.CALIBRATING -> {
                if (smoothedAngle >= EXTENDED_ANGLE_DEG && selected.plankPostureValid) {
                    phase = ExercisePhase.UP_READY
                    minAngleInCycle = smoothedAngle
                }
            }

            ExercisePhase.UP_READY -> {
                if (smoothedAngle < DESCEND_START_DEG) {
                    phase = ExercisePhase.DESCENDING
                    minAngleInCycle = smoothedAngle
                    lastRejectionReason = null
                }
            }

            ExercisePhase.DESCENDING -> {
                if (smoothedAngle < minAngleInCycle) {
                    minAngleInCycle = smoothedAngle
                }
                if (smoothedAngle <= BOTTOM_ANGLE_DEG) {
                    phase = ExercisePhase.BOTTOM_REACHED
                } else if (smoothedAngle >= EXTENDED_ANGLE_DEG) {
                    // Returned to top without reaching required push-up depth
                    if (minAngleInCycle > BOTTOM_ANGLE_DEG) {
                        rejectedAttempts++
                        lastRejectionReason = "Partial push-up rejected — lower chest further"
                    }
                    phase = ExercisePhase.UP_READY
                    minAngleInCycle = smoothedAngle
                }
            }

            ExercisePhase.BOTTOM_REACHED -> {
                if (smoothedAngle > BOTTOM_EXIT_DEG) {
                    phase = ExercisePhase.ASCENDING
                }
            }

            ExercisePhase.ASCENDING -> {
                if (smoothedAngle >= EXTENDED_ANGLE_DEG) {
                    validReps++
                    phase = ExercisePhase.UP_READY
                    minAngleInCycle = smoothedAngle
                    lastRejectionReason = null
                } else if (smoothedAngle <= BOTTOM_ANGLE_DEG) {
                    phase = ExercisePhase.BOTTOM_REACHED
                }
            }
        }

        val status = when (phase) {
            ExercisePhase.CALIBRATING -> "Hold high plank with arms straight to begin"
            ExercisePhase.UP_READY -> "Plank locked — lower your chest"
            ExercisePhase.DESCENDING -> "Lowering... bend elbows past 100°"
            ExercisePhase.BOTTOM_REACHED -> "Depth reached — press back up!"
            ExercisePhase.ASCENDING -> "Drive up to full arm lockout"
        }

        return ExerciseFeedback(
            validReps = validReps,
            rejectedAttempts = rejectedAttempts,
            phase = phase,
            visibilityQuality = VisibilityQuality.READY,
            primaryAngleDegrees = smoothedAngle,
            statusMessage = status,
            lastRejectionReason = lastRejectionReason
        )
    }

    override fun reset() {
        validReps = 0
        rejectedAttempts = 0
        phase = ExercisePhase.CALIBRATING
        minAngleInCycle = 180f
        lastRejectionReason = null
        angleSmoother.reset()
    }

    private fun extractArmSide(
        shoulder: PoseLandmarkPoint,
        elbow: PoseLandmarkPoint,
        wrist: PoseLandmarkPoint,
        hip: PoseLandmarkPoint
    ): SelectedArm? {
        val visible = AngleCalculator.isVisible(shoulder, minConfidence) &&
            AngleCalculator.isVisible(elbow, minConfidence) &&
            AngleCalculator.isVisible(wrist, minConfidence) &&
            AngleCalculator.isVisible(hip, minConfidence)
        if (!visible) return null

        val inBounds = AngleCalculator.inFrame(shoulder) &&
            AngleCalculator.inFrame(elbow) &&
            AngleCalculator.inFrame(wrist) &&
            AngleCalculator.inFrame(hip)
        if (!inBounds) return null

        val elbowAngle = AngleCalculator.calculateAngleDegrees(shoulder, elbow, wrist)
        val wristBelowShoulder = wrist.y > shoulder.y + 0.03f
        // Ensure user isn't standing tall with arms hanging idly; hip shouldn't be far directly below shoulder
        // unless hands are below shoulders in push-up angle
        val torsoDx = kotlin.math.abs(shoulder.x - hip.x)
        val torsoDy = kotlin.math.abs(hip.y - shoulder.y)
        val plankPostureValid = wristBelowShoulder && (torsoDx >= torsoDy * 0.45f || elbow.y > shoulder.y)

        return SelectedArm(
            elbowAngle = elbowAngle,
            wristBelowShoulder = wristBelowShoulder,
            plankPostureValid = plankPostureValid
        )
    }

    private fun noPersonFeedback() = ExerciseFeedback(
        validReps = validReps,
        rejectedAttempts = rejectedAttempts,
        phase = ExercisePhase.CALIBRATING,
        visibilityQuality = VisibilityQuality.NO_PERSON,
        primaryAngleDegrees = null,
        statusMessage = "No body detected — step into camera frame",
        lastRejectionReason = lastRejectionReason
    )

    private data class SelectedArm(
        val elbowAngle: Float,
        val wristBelowShoulder: Boolean,
        val plankPostureValid: Boolean
    )

    companion object {
        const val EXTENDED_ANGLE_DEG = 148f
        const val DESCEND_START_DEG = 136f
        const val BOTTOM_ANGLE_DEG = 102f
        const val BOTTOM_EXIT_DEG = 112f
    }
}
