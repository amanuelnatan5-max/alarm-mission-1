package com.missionalarm.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.missionalarm.app.domain.model.MissionStep
import com.missionalarm.app.domain.model.VerificationMode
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
import com.missionalarm.app.ui.viewmodel.HomeUiState
import com.missionalarm.app.ui.viewmodel.PermissionStatusSnapshot
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    state: HomeUiState,
    permissions: PermissionStatusSnapshot,
    onToggleAlarm: (Boolean) -> Unit,
    onTestAlarm: () -> Unit,
    onResumeActiveMission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MissionBlack),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MISSION ALARM",
                        style = MaterialTheme.typography.labelLarge,
                        color = MissionRed
                    )
                    Text(
                        text = "COMMAND CENTER",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MissionWhite
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "History",
                            tint = MissionWhite
                        )
                    }
                    IconButton(onClick = onOpenPermissions) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Permissions",
                            tint = if (permissions.allCriticalGranted) MissionWhite else MissionRed
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Alarm Settings",
                            tint = MissionWhite
                        )
                    }
                }
            }
        }

        if (state.isAlarmRinging) {
            item {
                Card(
                    onClick = onResumeActiveMission,
                    colors = CardDefaults.cardColors(containerColor = MissionRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MissionWhite
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "ALARM CURRENTLY ACTIVE",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MissionWhite
                                )
                                Text(
                                    text = "Tap to return to active mission",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissionWhite.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!permissions.allCriticalGranted || !permissions.batteryOptimizationIgnored) {
            item {
                Card(
                    onClick = onOpenPermissions,
                    colors = CardDefaults.cardColors(containerColor = MissionRedDim),
                    border = BorderStroke(1.dp, MissionRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MissionRed
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "READINESS CHECK REQUIRED",
                                style = MaterialTheme.typography.labelLarge,
                                color = MissionWhite
                            )
                            Text(
                                text = "Grant alarm, camera, and Samsung battery permissions so 06:30 alarms fire reliably.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionWhite.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
                border = BorderStroke(1.dp, MissionBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NEXT WAKE-UP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MissionSteel
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.config.formattedTime(),
                                style = MaterialTheme.typography.displayLarge,
                                color = if (state.config.enabled) MissionWhite else MissionSteel
                            )
                        }
                        Switch(
                            checked = state.config.enabled,
                            onCheckedChange = onToggleAlarm,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MissionWhite,
                                checkedTrackColor = MissionRed,
                                uncheckedThumbColor = MissionSteel,
                                uncheckedTrackColor = MissionSurfaceHigh
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.config.enabled) state.nextScheduledLabel else "Alarm paused",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MissionWhite
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    if (state.config.strictMode) MissionRedDim else MissionSurfaceHigh,
                                    RoundedCornerShape(6.dp)
                                )
                                .border(
                                    1.dp,
                                    if (state.config.strictMode) MissionRed else MissionBorder,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (state.config.strictMode) MissionRed else MissionSteel,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.config.strictMode) "STRICT · NO SNOOZE" else "STANDARD",
                                style = MaterialTheme.typography.labelSmall,
                                color = MissionWhite
                            )
                        }
                    }

                    DayIndicatorStrip(enabledDays = state.config.enabledDays)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onTestAlarm,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MissionRed,
                                contentColor = MissionWhite
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("TEST ALARM", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, MissionBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MissionWhite),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("CONFIGURE", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = "COMPLETED ROUTINES",
                    value = state.stats.totalCompleted.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "CURRENT STREAK",
                    value = "${state.stats.currentStreak}d",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "FIVE-MISSION PROTOCOL",
                style = MaterialTheme.typography.labelLarge,
                color = MissionSteel
            )
        }

        items(state.routineSteps, key = { it.index }) { step ->
            RoutineStepPreviewRow(step = step)
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DayIndicatorStrip(enabledDays: Set<DayOfWeek>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        DayOfWeek.entries.forEach { day ->
            val active = day in enabledDays
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = if (active) MissionSurfaceHigh else MissionBlack,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = if (active) MissionWhite.copy(alpha = 0.45f) else MissionBorder,
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MissionWhite else MissionSteel.copy(alpha = 0.45f)
                )
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MissionSurface),
        border = BorderStroke(1.dp, MissionBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MissionSteel
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
                color = MissionWhite
            )
        }
    }
}

@Composable
private fun RoutineStepPreviewRow(step: MissionStep) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MissionSurface),
        border = BorderStroke(1.dp, MissionBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(MissionSurfaceHigh, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (step.verificationMode == VerificationMode.CAMERA_AI_POSE) {
                        Icons.Default.CameraAlt
                    } else {
                        Icons.Default.CheckCircleOutline
                    },
                    contentDescription = null,
                    tint = if (step.verificationMode == VerificationMode.CAMERA_AI_POSE) {
                        MissionRed
                    } else {
                        MissionGreen
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${step.code} · ${step.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MissionWhite
                )
                Text(
                    text = step.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MissionSteel
                )
            }
        }
    }
}
