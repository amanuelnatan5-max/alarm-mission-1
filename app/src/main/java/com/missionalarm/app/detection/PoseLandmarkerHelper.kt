package com.missionalarm.app.detection

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.ImageProcessingOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.missionalarm.app.domain.model.PoseLandmarkPoint

data class PoseDetectionFrameResult(
    val landmarks: List<PoseLandmarkPoint>,
    val imageWidth: Int,
    val imageHeight: Int,
    val timestampMs: Long
)

class PoseLandmarkerHelper(
    private val context: Context,
    private val onResult: (PoseDetectionFrameResult) -> Unit,
    private val onError: (String) -> Unit
) {
    @Volatile
    private var poseLandmarker: PoseLandmarker? = null

    @Volatile
    private var lastTimestampMs: Long = 0L

    @Volatile
    private var lastImageWidth: Int = 1

    @Volatile
    private var lastImageHeight: Int = 1

    private val lock = Any()

    fun initialize(): Boolean {
        synchronized(lock) {
            if (poseLandmarker != null) return true
            return tryCreateLandmarker(Delegate.GPU) || tryCreateLandmarker(Delegate.CPU)
        }
    }

    private fun tryCreateLandmarker(delegate: Delegate): Boolean {
        return try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_ASSET_NAME)
                .setDelegate(delegate)
                .build()

            val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.5f)
                .setMinPosePresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setResultListener { result, inputImage ->
                    handleMediaPipeResult(result, inputImage.width, inputImage.height)
                }
                .setErrorListener { error ->
                    onError(error.localizedMessage ?: "Pose detector runtime error")
                }
                .build()

            poseLandmarker = PoseLandmarker.createFromOptions(context, options)
            true
        } catch (t: Throwable) {
            poseLandmarker = null
            if (delegate == Delegate.CPU) {
                onError("Unable to initialize pose detector: ${t.localizedMessage ?: "model load failed"}")
            }
            false
        }
    }

    fun detectLiveStream(bitmap: Bitmap, frameTimeMillis: Long) {
        val landmarker = poseLandmarker ?: return
        val safeTimestamp = synchronized(lock) {
            val next = if (frameTimeMillis <= lastTimestampMs) lastTimestampMs + 1L else frameTimeMillis
            lastTimestampMs = next
            lastImageWidth = bitmap.width
            lastImageHeight = bitmap.height
            next
        }

        val mpImage = BitmapImageBuilder(bitmap).build()
        val imageProcessingOptions = ImageProcessingOptions.builder()
            .setRotationDegrees(0)
            .build()

        try {
            landmarker.detectAsync(mpImage, imageProcessingOptions, safeTimestamp)
        } catch (t: Throwable) {
            onError("Pose frame processing error: ${t.localizedMessage ?: "unknown"}")
        }
    }

    private fun handleMediaPipeResult(
        result: PoseLandmarkerResult,
        imageWidth: Int,
        imageHeight: Int
    ) {
        val rawLandmarks = result.landmarks().firstOrNull()
        val mapped = rawLandmarks?.map { landmark ->
            PoseLandmarkPoint(
                x = landmark.x(),
                y = landmark.y(),
                z = landmark.z(),
                visibility = landmark.visibility().orElse(0f),
                presence = landmark.presence().orElse(0f)
            )
        } ?: emptyList()

        onResult(
            PoseDetectionFrameResult(
                landmarks = mapped,
                imageWidth = if (imageWidth > 0) imageWidth else lastImageWidth,
                imageHeight = if (imageHeight > 0) imageHeight else lastImageHeight,
                timestampMs = result.timestampMs()
            )
        )
    }

    fun close() {
        synchronized(lock) {
            runCatching { poseLandmarker?.close() }
            poseLandmarker = null
        }
    }

    companion object {
        private const val MODEL_ASSET_NAME = "pose_landmarker_lite.task"
    }
}
