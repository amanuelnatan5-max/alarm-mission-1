package com.missionalarm.app.camera

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.missionalarm.app.detection.PoseLandmarkerHelper
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Converts CameraX ImageProxy frames into upright (and front-mirrored when applicable) Bitmaps
 * and forwards them to MediaPipe PoseLandmarkerHelper on-device. No frames or videos are stored.
 */
class CameraPoseAnalyzer(
    private val poseLandmarkerHelper: PoseLandmarkerHelper,
    private val isFrontCameraProvider: () -> Boolean,
    private val targetIntervalMs: Long = 55L
) : ImageAnalysis.Analyzer {

    private val isProcessing = AtomicBoolean(false)
    private var lastProcessedMs: Long = 0L

    override fun analyze(imageProxy: ImageProxy) {
        val now = SystemClock.uptimeMillis()
        if (now - lastProcessedMs < targetIntervalMs || !isProcessing.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        try {
            lastProcessedMs = now
            val rawBitmap = imageProxy.toBitmap()
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            val isFrontCamera = isFrontCameraProvider()

            val transformedBitmap = if (rotationDegrees != 0 || isFrontCamera) {
                val matrix = Matrix().apply {
                    if (rotationDegrees != 0) {
                        postRotate(rotationDegrees.toFloat())
                    }
                    if (isFrontCamera) {
                        postScale(-1f, 1f)
                    }
                }
                Bitmap.createBitmap(
                    rawBitmap,
                    0,
                    0,
                    rawBitmap.width,
                    rawBitmap.height,
                    matrix,
                    true
                ).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            poseLandmarkerHelper.detectLiveStream(transformedBitmap, now)
        } catch (_: Throwable) {
            // Skip malformed frame cleanly
        } finally {
            isProcessing.set(false)
            imageProxy.close()
        }
    }
}
