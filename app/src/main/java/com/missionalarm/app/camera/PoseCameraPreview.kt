package com.missionalarm.app.camera

import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.missionalarm.app.detection.PoseLandmarkIndices
import com.missionalarm.app.domain.model.PoseLandmarkPoint
import com.missionalarm.app.domain.model.VisibilityQuality
import java.util.concurrent.Executors
import kotlin.math.max

@Composable
fun PoseCameraPreview(
    useFrontCamera: Boolean,
    analyzer: CameraPoseAnalyzer,
    landmarks: List<PoseLandmarkPoint>,
    sourceImageWidth: Int,
    sourceImageHeight: Int,
    visibilityQuality: VisibilityQuality,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnError by rememberUpdatedState(onCameraError)
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    DisposableEffect(useFrontCamera, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()

                val lensFacing = if (useFrontCamera) {
                    CameraSelector.LENS_FACING_FRONT
                } else {
                    CameraSelector.LENS_FACING_BACK
                }
                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor, analyzer)
                    }

                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis
                )
            } catch (t: Throwable) {
                latestOnError(t.localizedMessage ?: "Failed to start camera preview")
            }
        }

        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            runCatching {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
            }
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        SkeletonOverlayCanvas(
            landmarks = landmarks,
            imageWidth = sourceImageWidth,
            imageHeight = sourceImageHeight,
            visibilityQuality = visibilityQuality,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun SkeletonOverlayCanvas(
    landmarks: List<PoseLandmarkPoint>,
    imageWidth: Int,
    imageHeight: Int,
    visibilityQuality: VisibilityQuality,
    modifier: Modifier = Modifier
) {
    val boneColor = when (visibilityQuality) {
        VisibilityQuality.READY -> Color(0xFFF5F6F8).copy(alpha = 0.85f)
        VisibilityQuality.PARTIAL_BODY -> Color(0xFFEF4444).copy(alpha = 0.75f)
        VisibilityQuality.NO_PERSON -> Color.Transparent
    }
    val jointColor = when (visibilityQuality) {
        VisibilityQuality.READY -> Color(0xFFD92B2B)
        VisibilityQuality.PARTIAL_BODY -> Color(0xFFF97316)
        VisibilityQuality.NO_PERSON -> Color.Transparent
    }

    Canvas(modifier = modifier) {
        if (landmarks.isEmpty() || imageWidth <= 0 || imageHeight <= 0) return@Canvas

        // Match PreviewView.ScaleType.FILL_CENTER scaling
        val scale = max(size.width / imageWidth.toFloat(), size.height / imageHeight.toFloat())
        val scaledWidth = imageWidth * scale
        val scaledHeight = imageHeight * scale
        val offsetX = (size.width - scaledWidth) / 2f
        val offsetY = (size.height - scaledHeight) / 2f

        fun toScreenOffset(point: PoseLandmarkPoint): Offset {
            return Offset(
                x = offsetX + point.x * scaledWidth,
                y = offsetY + point.y * scaledHeight
            )
        }

        for ((startIdx, endIdx) in PoseLandmarkIndices.SKELETON_CONNECTIONS) {
            val a = landmarks.getOrNull(startIdx) ?: continue
            val b = landmarks.getOrNull(endIdx) ?: continue
            if (a.visibility < 0.35f || b.visibility < 0.35f) continue

            drawLine(
                color = boneColor,
                start = toScreenOffset(a),
                end = toScreenOffset(b),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
        }

        for (index in PoseLandmarkIndices.KEY_JOINTS) {
            val point = landmarks.getOrNull(index) ?: continue
            if (point.visibility < 0.35f) continue
            val center = toScreenOffset(point)
            drawCircle(
                color = Color.Black.copy(alpha = 0.7f),
                radius = 11f,
                center = center
            )
            drawCircle(
                color = jointColor,
                radius = 7.5f,
                center = center
            )
        }
    }
}
