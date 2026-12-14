package com.missionalarm.app.detection

import com.missionalarm.app.domain.model.ExercisePhase
import com.missionalarm.app.domain.model.PoseLandmarkPoint
import com.missionalarm.app.domain.model.VisibilityQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class PushUpRepCounterTest {

    private fun makePushUpLandmarks(
        elbowAngleDegrees: Float,
        visibility: Float = 0.95f
    ): List<PoseLandmarkPoint> {
        val list = MutableList(33) { PoseLandmarkPoint(0.5f, 0.5f, visibility = 0f, presence = 0f) }

        val shoulder = PoseLandmarkPoint(0.35f, 0.40f, visibility = visibility, presence = visibility)
        val hip = PoseLandmarkPoint(0.75f, 0.46f, visibility = visibility, presence = visibility)
        val wrist = PoseLandmarkPoint(0.35f, 0.72f, visibility = visibility, presence = visibility)

        // Position elbow between shoulder and wrist according to desired angle:
        // At 180 deg elbow is collinear; at 90 deg elbow juts backward (+x)
        val elbowOffsetX = when {
            elbowAngleDegrees >= 165f -> 0.01f
            elbowAngleDegrees >= 120f -> 0.11f // ~111 deg: enters DESCENDING (<136) without hitting bottom (<=102)
            else -> 0.20f                      // ~77 deg: reaches bottom depth
        }
        val elbow = PoseLandmarkPoint(
            x = 0.35f + elbowOffsetX,
            y = 0.56f,
            visibility = visibility,
            presence = visibility
        )

        list[PoseLandmarkIndices.LEFT_SHOULDER] = shoulder
        list[PoseLandmarkIndices.LEFT_ELBOW] = elbow
        list[PoseLandmarkIndices.LEFT_WRIST] = wrist
        list[PoseLandmarkIndices.LEFT_HIP] = hip
        list[PoseLandmarkIndices.LEFT_ANKLE] = PoseLandmarkPoint(0.92f, 0.50f, visibility = visibility, presence = visibility)
        return list
    }

    @Test
    fun `complete pushup cycle increments rep count by one`() {
        val counter = PushUpRepCounter()

        // Calibrate in plank (arm straight ~173 deg)
        repeat(3) { counter.processFrame(makePushUpLandmarks(175f)) }
        // Descend
        repeat(3) { counter.processFrame(makePushUpLandmarks(125f)) }
        // Bottom depth (~75 deg)
        repeat(4) { counter.processFrame(makePushUpLandmarks(85f)) }
        // Ascend back to plank lockout
        repeat(3) { counter.processFrame(makePushUpLandmarks(125f)) }
        val finalFeedback = (1..5).map { counter.processFrame(makePushUpLandmarks(175f)) }.last()

        assertEquals(1, finalFeedback.validReps)
        assertEquals(0, finalFeedback.rejectedAttempts)
        assertEquals(VisibilityQuality.READY, finalFeedback.visibilityQuality)
    }

    @Test
    fun `partial pushup does not count and records rejection`() {
        val counter = PushUpRepCounter()

        repeat(3) { counter.processFrame(makePushUpLandmarks(175f)) }
        // Shallow descent only (~130 deg, never hits <= 102 deg)
        repeat(4) { counter.processFrame(makePushUpLandmarks(130f)) }
        // Return to top
        val feedback = (1..5).map { counter.processFrame(makePushUpLandmarks(175f)) }.last()

        assertEquals(0, feedback.validReps)
        assertEquals(1, feedback.rejectedAttempts)
        assertNotNull(feedback.lastRejectionReason)
        assertEquals(ExercisePhase.UP_READY, feedback.phase)
    }

    @Test
    fun `missing body landmarks reports partial or no person visibility`() {
        val counter = PushUpRepCounter()
        val empty = counter.processFrame(emptyList())
        assertEquals(VisibilityQuality.NO_PERSON, empty.visibilityQuality)

        val occluded = counter.processFrame(makePushUpLandmarks(175f, visibility = 0.1f))
        assertEquals(VisibilityQuality.PARTIAL_BODY, occluded.visibilityQuality)
        assertEquals(0, occluded.validReps)
    }
}
