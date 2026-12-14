package com.missionalarm.app.detection

import com.missionalarm.app.domain.model.PoseLandmarkPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AngleCalculatorTest {

    @Test
    fun `straight 180 degree angle is calculated accurately`() {
        val a = PoseLandmarkPoint(0.2f, 0.5f)
        val b = PoseLandmarkPoint(0.5f, 0.5f)
        val c = PoseLandmarkPoint(0.8f, 0.5f)

        val angle = AngleCalculator.calculateAngleDegrees(a, b, c)
        assertEquals(180f, angle, 0.5f)
    }

    @Test
    fun `right angle 90 degrees is calculated accurately`() {
        val a = PoseLandmarkPoint(0.5f, 0.2f)
        val b = PoseLandmarkPoint(0.5f, 0.5f)
        val c = PoseLandmarkPoint(0.8f, 0.5f)

        val angle = AngleCalculator.calculateAngleDegrees(a, b, c)
        assertEquals(90f, angle, 0.5f)
    }

    @Test
    fun `degenerate zero length segment returns zero safely`() {
        val a = PoseLandmarkPoint(0.5f, 0.5f)
        val b = PoseLandmarkPoint(0.5f, 0.5f)
        val c = PoseLandmarkPoint(0.8f, 0.5f)

        val angle = AngleCalculator.calculateAngleDegrees(a, b, c)
        assertEquals(0f, angle, 0.01f)
    }

    @Test
    fun `visibility threshold rejects occluded landmarks`() {
        val visible = PoseLandmarkPoint(0.5f, 0.5f, visibility = 0.8f, presence = 0.8f)
        val hidden = PoseLandmarkPoint(0.5f, 0.5f, visibility = 0.2f, presence = 0.8f)

        assertTrue(AngleCalculator.isVisible(visible, 0.45f))
        assertFalse(AngleCalculator.isVisible(hidden, 0.45f))
    }
}
