package com.missionalarm.app.detection

import com.missionalarm.app.domain.model.PoseLandmarkPoint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

object AngleCalculator {

    /**
     * Calculates the interior angle (0..180 degrees) at vertex B formed by points A-B-C.
     */
    fun calculateAngleDegrees(
        a: PoseLandmarkPoint,
        b: PoseLandmarkPoint,
        c: PoseLandmarkPoint
    ): Float {
        val bax = a.x - b.x
        val bay = a.y - b.y
        val bcx = c.x - b.x
        val bcy = c.y - b.y

        if (hypot(bax, bay) < 1e-5f || hypot(bcx, bcy) < 1e-5f) {
            return 0f
        }

        val radians = atan2(bcy, bcx) - atan2(bay, bax)
        var degrees = abs(radians * (180.0 / PI)).toFloat()
        if (degrees > 180f) {
            degrees = 360f - degrees
        }
        return degrees
    }

    fun isVisible(point: PoseLandmarkPoint?, minConfidence: Float = 0.45f): Boolean {
        if (point == null) return false
        return point.visibility >= minConfidence && point.presence >= minConfidence * 0.8f
    }

    fun inFrame(point: PoseLandmarkPoint?): Boolean {
        if (point == null) return false
        return point.x in -0.05f..1.05f && point.y in -0.05f..1.05f
    }
}

class ExponentialAngleSmoother(private val alpha: Float = 0.45f) {
    private var smoothed: Float? = null

    fun update(rawAngle: Float): Float {
        val current = smoothed
        val next = if (current == null) {
            rawAngle
        } else {
            alpha * rawAngle + (1f - alpha) * current
        }
        smoothed = next
        return next
    }

    fun reset() {
        smoothed = null
    }
}
