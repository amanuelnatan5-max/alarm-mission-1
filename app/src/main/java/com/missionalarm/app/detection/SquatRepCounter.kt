package com.missionalarm.app.detection

import com.missionalarm.app.domain.model.ExerciseFeedback
import com.missionalarm.app.domain.model.ExercisePhase
import com.missionalarm.app.domain.model.PoseLandmarkPoint
import com.missionalarm.app.domain.model.VisibilityQuality

/**
 * Squat repetition counter using MediaPipe landmarks for hips, knees, and ankles.
 * Counts 1 rep only after a complete standing -> deep squat -> full standing cycle.
 * Rejects shallow knee bends and alerts if lower body is occluded or out of frame.
 */
class SquatRepCounter(
    private val minConfidence: Float = 0.45f
) : RepetitionCounter {

    private var validReps = 0
    private var rejectedAttempts = 0
    private var phase = ExercisePhase.CALIBRATING
    private var minKneeAngleInCycle = 180f
    private var lastRejectionReason: String? = null
    private val angleSmoother = ExponentialAngleSmoother(alpha = 0.5f)

    override fun processFrame(landmarks: List<PoseLandmarkPoint>): ExerciseFeedback {
        if (landmarks.size <= PoseLandmarkIndices.RIGHT_ANKLE) {
            return noPersonFeedback()
        }

        val leftLeg = extractLegSide(
            landmarks[PoseLandmarkIndices.LEFT_HIP],
            landmarks[PoseLandmarkIndices.LEFT_KNEE],
            landmarks[PoseLandmarkIndices.LEFT_ANKLE]
        )
        val rightLeg = extractLegSide(
            landmarks[PoseLandmarkIndices.RIGHT_HIP],
            landmarks[PoseLandmarkIndices.RIGHT_KNEE],
            landmarks[PoseLandmarkIndices.RIGHT_ANKLE]
        )

        val kneeAngle = when {
            leftLeg != null && rightLeg != null -> (leftLeg.kneeAngle + rightLeg.kneeAngle) / 2f
            leftLeg != null -> leftLeg.kneeAngle
            rightLeg != null -> rightLeg.kneeAngle
            else -> null
        }

        val uprightReady = when {
            leftLeg != null && rightLeg != null -> leftLeg.uprightGeometry && rightLeg.uprightGeometry
            leftLeg != null -> leftLeg.uprightGeometry
            rightLeg != null -> rightLeg.uprightGeometry
            else -> false
        }

        if (kneeAngle == null) {
            return ExerciseFeedback(
                validReps = validReps,
                rejectedAttempts = rejectedAttempts,
                phase = ExercisePhase.CALIBRATING,
                visibilityQuality = VisibilityQuality.PARTIAL_BODY,
                primaryAngleDegrees = null,
                statusMessage = "Step back so hips, knees & ankles are clearly visible",
                lastRejectionReason = lastRejectionReason
            )
        }

        val smoothedAngle = angleSmoother.update(kneeAngle)

        when (phase) {
            ExercisePhase.CALIBRATING -> {
                if (smoothedAngle >= STANDING_ANGLE_DEG && uprightReady) {
                    phase = ExercisePhase.UP_READY
                    minKneeAngleInCycle = smoothedAngle
                }
            }

            ExercisePhase.UP_READY -> {
                if (smoothedAngle < DESCEND_START_DEG) {
                    phase = ExercisePhase.DESCENDING
                    minKneeAngleInCycle = smoothedAngle
                    lastRejectionReason = null
                }
            }

            ExercisePhase.DESCENDING -> {
                if (smoothedAngle < minKneeAngleInCycle) {
                    minKneeAngleInCycle = smoothedAngle
                }
                if (smoothedAngle <= BOTTOM_SQUAT_ANGLE_DEG) {
                    phase = ExercisePhase.BOTTOM_REACHED
                } else if (smoothedAngle >= STANDING_ANGLE_DEG) {
                    if (minKneeAngleInCycle > BOTTOM_SQUAT_ANGLE_DEG) {
                        rejectedAttempts++
                        lastRejectionReason = "Partial squat rejected — drop hips lower"
                    }
                    phase = ExercisePhase.UP_READY
                    minKneeAngleInCycle = smoothedAngle
                }
            }

            ExercisePhase.BOTTOM_REACHED -> {
                if (smoothedAngle > BOTTOM_EXIT_DEG) {
                    phase = ExercisePhase.ASCENDING
                }
            }

            ExercisePhase.ASCENDING -> {
                if (smoothedAngle >= STANDING_ANGLE_DEG) {
                    validReps++
                    phase = ExercisePhase.UP_READY
                    minKneeAngleInCycle = smoothedAngle
                    lastRejectionReason = null
                } else if (smoothedAngle <= BOTTOM_SQUAT_ANGLE_DEG) {
                    phase = ExercisePhase.BOTTOM_REACHED
                }
            }
        }

        val status = when (phase) {
            ExercisePhase.CALIBRATING -> "Stand tall facing camera to calibrate"
            ExercisePhase.UP_READY -> "Ready — squat down past 105°"
            ExercisePhase.DESCENDING -> "Lowering... drop hips toward parallel"
            ExercisePhase.BOTTOM_REACHED -> "Depth hit — stand fully upright!"
            ExercisePhase.ASCENDING -> "Drive through heels to standing"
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
        minKneeAngleInCycle = 180f
        lastRejectionReason = null
        angleSmoother.reset()
    }

    private fun extractLegSide(
        hip: PoseLandmarkPoint,
        knee: PoseLandmarkPoint,
        ankle: PoseLandmarkPoint
    ): LegMetrics? {
        val visible = AngleCalculator.isVisible(hip, minConfidence) &&
            AngleCalculator.isVisible(knee, minConfidence) &&
            AngleCalculator.isVisible(ankle, minConfidence)
        if (!visible) return null

        val inBounds = AngleCalculator.inFrame(hip) &&
            AngleCalculator.inFrame(knee) &&
            AngleCalculator.inFrame(ankle)
        if (!inBounds) return null

        val kneeAngle = AngleCalculator.calculateAngleDegrees(hip, knee, ankle)
        val uprightGeometry = ankle.y > knee.y && knee.y > hip.y - 0.04f
        return LegMetrics(kneeAngle = kneeAngle, uprightGeometry = uprightGeometry)
    }

    private fun noPersonFeedback() = ExerciseFeedback(
        validReps = validReps,
        rejectedAttempts = rejectedAttempts,
        phase = ExercisePhase.CALIBRATING,
        visibilityQuality = VisibilityQuality.NO_PERSON,
        primaryAngleDegrees = null,
        statusMessage = "No body detected — stand inside camera view",
        lastRejectionReason = lastRejectionReason
    )

    private data class LegMetrics(
        val kneeAngle: Float,
        val uprightGeometry: Boolean
    )

    companion object {
        const val STANDING_ANGLE_DEG = 158f
        const val DESCEND_START_DEG = 144f
        const val BOTTOM_SQUAT_ANGLE_DEG = 108f
        const val BOTTOM_EXIT_DEG = 118f
    }
}
