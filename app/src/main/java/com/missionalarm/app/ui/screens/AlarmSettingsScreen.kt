package com.missionalarm.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.missionalarm.app.domain.model.AlarmConfig
import com.missionalarm.app.ui.theme.MissionBlack
import com.missionalarm.app.ui.theme.MissionBorder
import com.missionalarm.app.ui.theme.MissionCharcoal
import com.missionalarm.app.ui.theme.MissionRed
import com.missionalarm.app.ui.theme.MissionRedDim
import com.missionalarm.app.ui.theme.MissionSteel
import com.missionalarm.app.ui.theme.MissionSurface
import com.missionalarm.app.ui.theme.MissionSurfaceHigh
import com.missionalarm.app.ui.theme.MissionWhite
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSettingsScreen(
    config: AlarmConfig,
    onUpdateTime: (Int, Int) -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onSelectAllDays: () -> Unit,
    onUpdateTargets: (Int, Int) -> Unit,
    onUpdateStrictMode: (Boolean) -> Unit,
    onUpdateSoundAndVibration: (Boolean, String?, Int) -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    var showTimeDialog by remember { mutableStateOf(false) }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            onUpdateSoundAndVibration(
                config.vibrationEnabled,
                pickedUri?.toString(),
                config.alarmVolumePercent
            )
        }
    }

    val toneTitle = remember(config.alarmToneUri) {
        val uri = config.alarmToneUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        runCatching {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context)
        }.getOrNull() ?: "System Default Alarm"
    }

    Scaffold(
        containerColor = MissionBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ALARM CONFIGURATION",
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Schedule Time & Days
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
                    border = BorderStroke(1.dp, MissionBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("WAKE-UP TIME", style = MaterialTheme.typography.labelSmall, color = MissionSteel)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = config.formattedTime(),
                                style = MaterialTheme.typography.displayLarge,
                                color = MissionWhite
                            )
                            Button(
                                onClick = { showTimeDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MissionSurfaceHigh,
                                    contentColor = MissionWhite
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("CHANGE", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("REPEAT DAYS", style = MaterialTheme.typography.labelSmall, color = MissionSteel)
                            TextButton(onClick = onSelectAllDays) {
                                Text("EVERY DAY", style = MaterialTheme.typography.labelSmall, color = MissionRed)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                val selected = day in config.enabledDays
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            if (selected) MissionRed else MissionSurface,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) MissionRed else MissionBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onToggleDay(day) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MissionWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Exercise Targets
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
                    border = BorderStroke(1.dp, MissionBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("EXERCISE TARGETS", style = MaterialTheme.typography.labelSmall, color = MissionSteel)

                        TargetStepperRow(
                            title = "Push-ups per set (Sets 1 & 4)",
                            value = config.pushUpTarget,
                            min = 1,
                            max = 60,
                            onChange = { newVal -> onUpdateTargets(newVal, config.squatTarget) }
                        )

                        TargetStepperRow(
                            title = "Bodyweight Squats (Mission 03)",
                            value = config.squatTarget,
                            min = 1,
                            max = 100,
                            onChange = { newVal -> onUpdateTargets(config.pushUpTarget, newVal) }
                        )
                    }
                }
            }

            // Strict Mode
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (config.strictMode) MissionRedDim else MissionCharcoal
                    ),
                    border = BorderStroke(1.dp, if (config.strictMode) MissionRed else MissionBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("STRICT MODE", style = MaterialTheme.typography.titleMedium, color = MissionWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Locks out snooze and normal dismissal. Alarm continues until all five missions are verified.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionWhite.copy(alpha = 0.8f)
                            )
                        }
                        Switch(
                            checked = config.strictMode,
                            onCheckedChange = onUpdateStrictMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MissionWhite,
                                checkedTrackColor = MissionRed
                            )
                        )
                    }
                }
            }

            // Sound & Vibration
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MissionCharcoal),
                    border = BorderStroke(1.dp, MissionBorder),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("SOUND & VIBRATION", style = MaterialTheme.typography.labelSmall, color = MissionSteel)

                        OutlinedButton(
                            onClick = {
                                val currentUri = config.alarmToneUri?.let {
                                    runCatching { Uri.parse(it) }.getOrNull()
                                } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Mission Alarm Sound")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                }
                                ringtoneLauncher.launch(intent)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, MissionBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = MissionRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ALARM TONE: $toneTitle",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MissionWhite,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ALARM VOLUME", style = MaterialTheme.typography.labelSmall, color = MissionSteel)
                                Text(
                                    "${config.alarmVolumePercent}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MissionWhite
                                )
                            }
                            Slider(
                                value = config.alarmVolumePercent.toFloat(),
                                onValueChange = { value ->
                                    onUpdateSoundAndVibration(
                                        config.vibrationEnabled,
                                        config.alarmToneUri,
                                        value.roundToInt()
                                    )
                                },
                                valueRange = 20f..100f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MissionRed,
                                    activeTrackColor = MissionRed,
                                    inactiveTrackColor = MissionSurfaceHigh
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("CONTINUOUS VIBRATION", style = MaterialTheme.typography.titleMedium, color = MissionWhite)
                                Text(
                                    "Vibrate throughout active missions",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MissionSteel
                                )
                            }
                            Switch(
                                checked = config.vibrationEnabled,
                                onCheckedChange = { enabled ->
                                    onUpdateSoundAndVibration(
                                        enabled,
                                        config.alarmToneUri,
                                        config.alarmVolumePercent
                                    )
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MissionWhite,
                                    checkedTrackColor = MissionRed
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTimeDialog) {
        val timePickerState = rememberTimePickerState(
            initialHour = config.hour,
            initialMinute = config.minute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            containerColor = MissionCharcoal,
            title = {
                Text("SET ALARM TIME", style = MaterialTheme.typography.labelLarge, color = MissionWhite)
            },
            text = {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = MissionSurface,
                        selectorColor = MissionRed,
                        containerColor = MissionCharcoal,
                        periodSelectorSelectedContainerColor = MissionRed,
                        periodSelectorSelectedContentColor = MissionWhite,
                        timeSelectorSelectedContainerColor = MissionSurfaceHigh,
                        timeSelectorSelectedContentColor = MissionWhite,
                        timeSelectorUnselectedContainerColor = MissionSurface,
                        timeSelectorUnselectedContentColor = MissionSteel,
                        clockDialSelectedContentColor = MissionWhite,
                        clockDialUnselectedContentColor = MissionWhite
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTime(timePickerState.hour, timePickerState.minute)
                        showTimeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MissionRed)
                ) {
                    Text("SAVE TIME", color = MissionWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimeDialog = false }) {
                    Text("CANCEL", color = MissionSteel)
                }
            }
        )
    }
}

@Composable
private fun TargetStepperRow(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MissionWhite,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = { if (value > min) onChange(value - 1) },
                modifier = Modifier
                    .size(36.dp)
                    .background(MissionSurfaceHigh, RoundedCornerShape(8.dp))
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = MissionWhite)
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MissionWhite,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            IconButton(
                onClick = { if (value < max) onChange(value + 1) },
                modifier = Modifier
                    .size(36.dp)
                    .background(MissionSurfaceHigh, RoundedCornerShape(8.dp))
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase", tint = MissionWhite)
            }
        }
    }
}
