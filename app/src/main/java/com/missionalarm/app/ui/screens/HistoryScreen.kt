package com.missionalarm.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.missionalarm.app.domain.model.MissionRecord
import com.missionalarm.app.domain.model.MissionRecordStatus
import com.missionalarm.app.ui.theme.MissionBlack
import com.missionalarm.app.ui.theme.MissionBorder
import com.missionalarm.app.ui.theme.MissionCharcoal
import com.missionalarm.app.ui.theme.MissionGreen
import com.missionalarm.app.ui.theme.MissionRed
import com.missionalarm.app.ui.theme.MissionSteel
import com.missionalarm.app.ui.theme.MissionSurface
import com.missionalarm.app.ui.theme.MissionWhite
import com.missionalarm.app.ui.viewmodel.HistoryUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        containerColor = MissionBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "DISCIPLINE LOG",
                        style = MaterialTheme.typography.titleMedium,
                        color = MissionWhite
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MissionWhite
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MissionBlack)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HistoryMetricCard(
                        label = "STREAK",
                        value = "${state.stats.currentStreak}d",
                        modifier = Modifier.weight(1f)
                    )
                    HistoryMetricCard(
                        label = "BEST",
                        value = "${state.stats.bestStreak}d",
                        modifier = Modifier.weight(1f)
                    )
                    HistoryMetricCard(
                        label = "COMPLETED",
                        value = state.stats.totalCompleted.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text(
                    text = "DAILY RECORDS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MissionSteel
                )
            }

            if (state.records.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MissionSurface),
                        border = BorderStroke(1.dp, MissionBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "NO RECORDS YET",
                                style = MaterialTheme.typography.titleMedium,
                                color = MissionWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Complete your scheduled morning alarm missions to build your streak.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionSteel
                            )
                        }
                    }
                }
            } else {
                items(state.records, key = { it.id }) { record ->
                    HistoryRecordCard(record = record)
                }
            }
        }
    }
}

@Composable
private fun HistoryMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
        border = BorderStroke(1.dp, MissionBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MissionSteel)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MissionWhite)
        }
    }
}

@Composable
private fun HistoryRecordCard(record: MissionRecord) {
    val completed = record.status == MissionRecordStatus.COMPLETED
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
                imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                contentDescription = null,
                tint = if (completed) MissionGreen else MissionRed,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${record.dateIso} · ${record.scheduledTimeText}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MissionWhite
                )
                Text(
                    text = if (completed) {
                        val mins = record.durationSeconds / 60
                        val secs = record.durationSeconds % 60
                        "Push-ups: ${record.pushUpSet1Reps}+${record.pushUpSet2Reps} · Squats: ${record.squatReps} · ${mins}m ${secs}s"
                    } else {
                        "Alarm window missed"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MissionSteel
                )
            }
            Text(
                text = record.status.name,
                style = MaterialTheme.typography.labelSmall,
                color = if (completed) MissionGreen else MissionRed
            )
        }
    }
}
