package com.missionalarm.app.detection

import com.missionalarm.app.domain.model.PoseLandmarkPoint
import com.missionalarm.app.domain.model.VisibilityQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class SquatRepCounterTest {

    private fun makeSquatLandmarks(
        deepSquat: Boolean,
        shallowSquat: Boolean = false,
        visibility: Float = 0.95f
    ): List<PoseLandmarkPoint> {
        val list = MutableList(33) { PoseLandmarkPoint(0.5f, 0.5f, visibility = 0f, presence = 0f) }

        val ankle = PoseLandmarkPoint(0.50f, 0.90f, visibility = visibility, presence = visibility)
        val knee = when {
            deepSquat -> PoseLandmarkPoint(0.36f, 0.68f, visibility = visibility, presence = visibility)
            shallowSquat -> PoseLandmarkPoint(0.42f, 0.68f, visibility = visibility, presence = visibility)
            else -> PoseLandmarkPoint(0.50f, 0.68f, visibility = visibility, presence = visibility)
        }
        val hip = when {
            deepSquat -> PoseLandmarkPoint(0.58f, 0.67f, visibility = visibility, presence = visibility) // ~75 deg knee angle
            shallowSquat -> PoseLandmarkPoint(0.54f, 0.54f, visibility = visibility, presence = visibility) // ~132 deg
            else -> PoseLandmarkPoint(0.50f, 0.45f, visibility = visibility, presence = visibility) // ~180 deg standing
        }

        list[PoseLandmarkIndices.LEFT_HIP] = hip
        list[PoseLandmarkIndices.LEFT_KNEE] = knee
        list[PoseLandmarkIndices.LEFT_ANKLE] = ankle
        list[PoseLandmarkIndices.RIGHT_ANKLE] = ankle
        return list
    }

    @Test
    fun `two complete squats count accurately`() {
        val counter = SquatRepCounter()

        repeat(2) {
            repeat(4) { counter.processFrame(makeSquatLandmarks(deepSquat = false)) }
            repeat(5) { counter.processFrame(makeSquatLandmarks(deepSquat = true)) }
            repeat(5) { counter.processFrame(makeSquatLandmarks(deepSquat = false)) }
        }

        val result = counter.processFrame(makeSquatLandmarks(deepSquat = false))
        assertEquals(2, result.validReps)
        assertEquals(0, result.rejectedAttempts)
        assertEquals(VisibilityQuality.READY, result.visibilityQuality)
    }

    @Test
    fun `shallow squat is rejected and does not increment reps`() {
        val counter = SquatRepCounter()

        repeat(4) { counter.processFrame(makeSquatLandmarks(deepSquat = false)) }
        repeat(4) { counter.processFrame(makeSquatLandmarks(deepSquat = false, shallowSquat = true)) }
        val result = (1..5).map { counter.processFrame(makeSquatLandmarks(deepSquat = false)) }.last()

        assertEquals(0, result.validReps)
        assertEquals(1, result.rejectedAttempts)
        assertNotNull(result.lastRejectionReason)
    }
}
