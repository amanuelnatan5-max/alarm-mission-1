package com.missionalarm.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.missionalarm.app.camera.CameraPoseAnalyzer
import com.missionalarm.app.camera.PoseCameraPreview
import com.missionalarm.app.domain.model.MissionStep
import com.missionalarm.app.domain.model.MissionType
import com.missionalarm.app.domain.model.VerificationMode
import com.missionalarm.app.domain.model.VisibilityQuality
import com.missionalarm.app.domain.state.ActiveMissionState
import com.missionalarm.app.ui.theme.MissionAmber
import com.missionalarm.app.ui.theme.MissionBlack
import com.missionalarm.app.ui.theme.MissionBorder
import com.missionalarm.app.ui.theme.MissionCharcoal
import com.missionalarm.app.ui.theme.MissionGreen
import com.missionalarm.app.ui.theme.MissionRed
import com.missionalarm.app.ui.theme.MissionRedDim
import com.missionalarm.app.ui.theme.MissionSteel
import com.missionalarm.app.ui.theme.MissionSurface
import com.missionalarm.app.ui.theme.MissionSurfaceHigh
import com.missionalarm.app.ui.theme.MissionWhite
import com.missionalarm.app.ui.viewmodel.CameraDetectorUiState

@Composable
fun ActiveMissionScreen(
    missionState: ActiveMissionState,
    cameraState: CameraDetectorUiState,
    cameraAnalyzer: CameraPoseAnalyzer,
    onEnsureDetectorInitialized: () -> Unit,
    onToggleCameraLens: () -> Unit,
    onRetryDetector: () -> Unit,
    onReportCameraError: (String) -> Unit,
    onConfirmManualMission: () -> Unit,
    onDismissIfAllowed: () -> Unit
) {
    val step = missionState.currentStep ?: return

    // Lock system back navigation while strict alarm is active
    BackHandler(enabled = missionState.isAlarmRinging && missionState.strictMode) {
        // Intentionally blocked in strict mode until all 5 missions complete
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MissionBlack)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Alarm Status + Segmented 5-Mission Progress Bar
        MissionHeaderBar(missionState = missionState, currentStep = step)

        when (step.verificationMode) {
            VerificationMode.CAMERA_AI_POSE -> {
                CameraExerciseContent(
                    step = step,
                    currentReps = missionState.currentReps,
                    cameraState = cameraState,
                    cameraAnalyzer = cameraAnalyzer,
                    onEnsureDetectorInitialized = onEnsureDetectorInitialized,
                    onToggleCameraLens = onToggleCameraLens,
                    onRetryDetector = onRetryDetector,
                    onReportCameraError = onReportCameraError,
                    modifier = Modifier.weight(1f)
                )
            }

            VerificationMode.MANUAL_CONFIRMATION -> {
                ManualMissionContent(
                    step = step,
                    onConfirmManualMission = onConfirmManualMission,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!missionState.strictMode && missionState.isAlarmRinging) {
            OutlinedButton(
                onClick = onDismissIfAllowed,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MissionBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("DISMISS ALARM (STRICT MODE OFF)", style = MaterialTheme.typography.labelLarge, color = MissionSteel)
            }
        }
    }
}

@Composable
private fun MissionHeaderBar(
    missionState: ActiveMissionState,
    currentStep: MissionStep
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(MissionRedDim, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (missionState.strictMode) "ALARM ACTIVE · STRICT" else "ALARM ACTIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MissionRed
                )
            }
            Text(
                text = "STEP ${missionState.currentStepIndex + 1} / ${missionState.totalSteps}",
                style = MaterialTheme.typography.labelLarge,
                color = MissionWhite
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (idx in 0 until missionState.totalSteps) {
                val color = when {
                    idx < missionState.currentStepIndex -> MissionGreen
                    idx == missionState.currentStepIndex -> MissionRed
                    else -> MissionSurfaceHigh
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }

        Column {
            Text(
                text = "${currentStep.code} — ${currentStep.title}",
                style = MaterialTheme.typography.headlineMedium,
                color = MissionWhite
            )
            Text(
                text = currentStep.instructions,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionSteel
            )
        }
    }
}

@Composable
private fun CameraExerciseContent(
    step: MissionStep,
    currentReps: Int,
    cameraState: CameraDetectorUiState,
    cameraAnalyzer: CameraPoseAnalyzer,
    onEnsureDetectorInitialized: () -> Unit,
    onToggleCameraLens: () -> Unit,
    onRetryDetector: () -> Unit,
    onReportCameraError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) onEnsureDetectorInitialized()
    }

    LaunchedEffect(hasCameraPermission) {
        if (hasCameraPermission) {
            onEnsureDetectorInitialized()
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Live Camera + Skeleton Overlay Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
            border = BorderStroke(1.dp, MissionBorder),
            shape = RoundedCornerShape(14.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!hasCameraPermission) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideocamOff,
                            contentDescription = null,
                            tint = MissionRed,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "CAMERA PERMISSION REQUIRED",
                            style = MaterialTheme.typography.titleMedium,
                            color = MissionWhite
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "On-device pose detection requires camera access to count your repetitions. No video is ever recorded or uploaded.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionSteel
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = MissionRed)
                        ) {
                            Text("GRANT CAMERA ACCESS", color = MissionWhite)
                        }
                    }
                } else {
                    PoseCameraPreview(
                        useFrontCamera = cameraState.useFrontCamera,
                        analyzer = cameraAnalyzer,
                        landmarks = cameraState.landmarks,
                        sourceImageWidth = cameraState.sourceImageWidth,
                        sourceImageHeight = cameraState.sourceImageHeight,
                        visibilityQuality = cameraState.feedback.visibilityQuality,
                        onCameraError = onReportCameraError,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top-left Visibility Status Badge
                    val visibilityColor = when (cameraState.feedback.visibilityQuality) {
                        VisibilityQuality.READY -> MissionGreen
                        VisibilityQuality.PARTIAL_BODY -> MissionAmber
                        VisibilityQuality.NO_PERSON -> MissionRed
                    }
                    val visibilityLabel = when (cameraState.feedback.visibilityQuality) {
                        VisibilityQuality.READY -> "POSE LOCKED"
                        VisibilityQuality.PARTIAL_BODY -> "ADJUST POSITION"
                        VisibilityQuality.NO_PERSON -> "NO BODY IN VIEW"
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .background(MissionBlack.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(visibilityColor, RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = visibilityLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MissionWhite
                        )
                    }

                    // Top-right Camera Switch & Retry Buttons
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onRetryDetector,
                            modifier = Modifier
                                .size(40.dp)
                                .background(MissionBlack.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Retry pose detection",
                                tint = MissionWhite
                            )
                        }
                        IconButton(
                            onClick = onToggleCameraLens,
                            modifier = Modifier
                                .size(40.dp)
                                .background(MissionBlack.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = "Switch front/back camera",
                                tint = MissionWhite
                            )
                        }
                    }

                    // Bottom-overlay Repetition Counter HUD
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(MissionBlack.copy(alpha = 0.82f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "REPETITIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MissionSteel
                                )
                                Text(
                                    text = "$currentReps / ${step.targetReps}",
                                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Black),
                                    color = MissionWhite
                                )
                            }
                            cameraState.feedback.primaryAngleDegrees?.let { angle ->
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "JOINT ANGLE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MissionSteel
                                    )
                                    Text(
                                        text = "${angle.toInt()}°",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MissionWhite
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (currentReps.toFloat() / step.targetReps.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MissionRed,
                            trackColor = MissionSurfaceHigh
                        )

                        Text(
                            text = cameraState.detectorError
                                ?: cameraState.feedback.lastRejectionReason
                                ?: cameraState.feedback.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                cameraState.detectorError != null -> MissionRed
                                cameraState.feedback.lastRejectionReason != null -> MissionAmber
                                else -> MissionWhite
                            }
                        )
                    }
                }
            }
        }

        // Positioning & Retry Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = MissionSurface),
            border = BorderStroke(1.dp, MissionBorder),
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = step.positioningHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MissionSteel,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                if (cameraState.detectorError != null) {
                    OutlinedButton(
                        onClick = onRetryDetector,
                        border = BorderStroke(1.dp, MissionRed)
                    ) {
                        Text("RETRY", style = MaterialTheme.typography.labelSmall, color = MissionRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualMissionContent(
    step: MissionStep,
    onConfirmManualMission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
            border = BorderStroke(1.dp, MissionBorder),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(MissionRedDim, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (step.type == MissionType.WASH_FACE) {
                            Icons.Default.WaterDrop
                        } else {
                            Icons.Default.LocalDrink
                        },
                        contentDescription = null,
                        tint = MissionRed,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = step.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MissionWhite
                )

                Text(
                    text = step.instructions,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MissionSteel
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onConfirmManualMission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MissionRed,
                        contentColor = MissionWhite
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CONFIRM ${step.title} COMPLETE",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
