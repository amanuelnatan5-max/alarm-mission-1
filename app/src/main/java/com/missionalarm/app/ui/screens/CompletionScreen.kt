package com.missionalarm.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.missionalarm.app.domain.state.ActiveMissionState
import com.missionalarm.app.ui.theme.MissionBlack
import com.missionalarm.app.ui.theme.MissionBorder
import com.missionalarm.app.ui.theme.MissionCharcoal
import com.missionalarm.app.ui.theme.MissionGreen
import com.missionalarm.app.ui.theme.MissionGreenDim
import com.missionalarm.app.ui.theme.MissionSteel
import com.missionalarm.app.ui.theme.MissionSurface
import com.missionalarm.app.ui.theme.MissionWhite
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun CompletionScreen(
    missionState: ActiveMissionState,
    onDone: () -> Unit
) {
    val timeFormatter = DateTimeFormatter.ofPattern("hh:mm:ss a")
    val completedInstant = Instant.ofEpochMilli(
        missionState.completedAtMillis ?: System.currentTimeMillis()
    )
    val completedTimeText = timeFormatter.format(completedInstant.atZone(ZoneId.systemDefault()))
    val durationSec = ((missionState.completedAtMillis ?: System.currentTimeMillis()) -
        missionState.sessionStartedAtMillis).coerceAtLeast(1000L) / 1000L
    val durationFormatted = String.format("%02d:%02d", durationSec / 60, durationSec % 60)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MissionBlack),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MissionGreenDim),
                border = BorderStroke(1.dp, MissionGreen),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(MissionGreen.copy(alpha = 0.2f), RoundedCornerShape(32.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = MissionGreen,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        text = "ALL MISSIONS COMPLETE",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MissionWhite
                    )
                    Text(
                        text = if (missionState.isTestRun) {
                            "Alarm silenced. Test drill verified successfully."
                        } else {
                            "Alarm silenced. Today's discipline record has been saved."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MissionWhite.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
                    border = BorderStroke(1.dp, MissionBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("COMPLETED AT", style = MaterialTheme.typography.labelSmall, color = MissionSteel)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(completedTimeText, style = MaterialTheme.typography.titleMedium, color = MissionWhite)
                    }
                }
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
                    border = BorderStroke(1.dp, MissionBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("DURATION", style = MaterialTheme.typography.labelSmall, color = MissionSteel)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(durationFormatted, style = MaterialTheme.typography.titleMedium, color = MissionWhite)
                    }
                }
            }
        }

        item {
            Text(
                text = "MISSION DEBRIEF",
                style = MaterialTheme.typography.labelLarge,
                color = MissionSteel
            )
        }

        items(missionState.completedSteps, key = { it.step.index }) { item ->
            val stepTime = timeFormatter.format(
                Instant.ofEpochMilli(item.completedAtMillis).atZone(ZoneId.systemDefault())
            )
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
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MissionGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.step.code} · ${item.step.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MissionWhite
                        )
                        Text(
                            text = item.step.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionSteel
                        )
                    }
                    Text(
                        text = stepTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MissionGreen
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MissionWhite,
                    contentColor = MissionBlack
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("RETURN TO COMMAND CENTER", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
