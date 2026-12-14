package com.missionalarm.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.missionalarm.app.ui.theme.MissionAmber
import com.missionalarm.app.ui.theme.MissionBlack
import com.missionalarm.app.ui.theme.MissionBorder
import com.missionalarm.app.ui.theme.MissionCharcoal
import com.missionalarm.app.ui.theme.MissionGreen
import com.missionalarm.app.ui.theme.MissionRed
import com.missionalarm.app.ui.theme.MissionRedDim
import com.missionalarm.app.ui.theme.MissionSteel
import com.missionalarm.app.ui.theme.MissionSurface
import com.missionalarm.app.ui.theme.MissionWhite
import com.missionalarm.app.ui.viewmodel.PermissionStatusSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionsSetupScreen(
    status: PermissionStatusSnapshot,
    onRefreshStatus: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshStatus()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshStatus() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefreshStatus() }

    Scaffold(
        containerColor = MissionBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "PERMISSIONS & DEVICE SETUP",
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
                PermissionActionCard(
                    title = "Camera Access",
                    description = "Required for on-device AI push-up and squat repetition tracking. Video stays strictly on your phone.",
                    granted = status.cameraGranted,
                    actionLabel = "GRANT CAMERA",
                    onAction = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }
                )
            }

            item {
                PermissionActionCard(
                    title = "Alarm Notifications",
                    description = "Required on Android 13+ so the active alarm foreground service and mission alert can display.",
                    granted = status.notificationsGranted,
                    actionLabel = "ALLOW NOTIFICATIONS",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }

            item {
                PermissionActionCard(
                    title = "Exact Alarms",
                    description = "Ensures Mission Alarm fires at the exact scheduled minute instead of being delayed by Doze.",
                    granted = status.exactAlarmGranted,
                    actionLabel = "ENABLE EXACT ALARMS",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    }
                )
            }

            item {
                PermissionActionCard(
                    title = "Full-Screen Alarm Display",
                    description = "Allows the active mission screen to wake and appear over your lock screen on Android 14+.",
                    granted = status.fullScreenIntentGranted,
                    actionLabel = "ALLOW FULL-SCREEN",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    }
                )
            }

            item {
                PermissionActionCard(
                    title = "Battery Optimization Exemption",
                    description = "Prevents Android from throttling background wakeups overnight.",
                    granted = status.batteryOptimizationIgnored,
                    actionLabel = "SET UNRESTRICTED",
                    onAction = {
                        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        runCatching { context.startActivity(intent) }
                    }
                )
            }

            // Samsung Galaxy M53 5G / One UI Specific Instructions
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SAMSUNG GALAXY M53 5G (ONE UI) CHECKLIST",
                            style = MaterialTheme.typography.labelLarge,
                            color = MissionAmber
                        )
                        Text(
                            text = "Samsung One UI puts infrequent apps into Deep Sleep, which can block morning alarms. Complete these two steps once:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionWhite
                        )
                        Text(
                            text = "1. Open Phone Settings → Apps → Mission Alarm → Battery → Select \"Unrestricted\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionSteel
                        )
                        Text(
                            text = "2. Open Phone Settings → Battery → Background usage limits → \"Never auto sleeping apps\" → Tap + and add Mission Alarm.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionSteel
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MissionSurface)
                        ) {
                            Text("OPEN APP SETTINGS", color = MissionWhite)
                        }
                    }
                }
            }

            // Honest Android Platform Limitations Disclosure
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MissionRedDim),
                    border = BorderStroke(1.dp, MissionRed),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ANDROID PLATFORM LIMITATIONS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MissionRed
                        )
                        Text(
                            text = "No standard Android app can guarantee an unbreakable alarm under all conditions. The alarm will NOT ring if the phone is powered off, if you Force Stop Mission Alarm in system settings, if required permissions are revoked, or if the app is uninstalled.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MissionWhite.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionActionCard(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MissionSurface),
        border = BorderStroke(1.dp, if (granted) MissionBorder else MissionRed),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (granted) MissionGreen else MissionRed
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MissionWhite)
                }
                Text(
                    text = if (granted) "GRANTED" else "REQUIRED",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) MissionGreen else MissionRed
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MissionSteel
            )

            if (!granted) {
                Button(
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MissionRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge, color = MissionWhite)
                }
            }
        }
    }
}
