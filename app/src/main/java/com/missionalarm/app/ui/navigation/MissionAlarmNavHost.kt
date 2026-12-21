package com.missionalarm.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.align
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.missionalarm.app.ui.screens.ActiveMissionScreen
import com.missionalarm.app.ui.screens.AlarmSettingsScreen
import com.missionalarm.app.ui.screens.CompletionScreen
import com.missionalarm.app.ui.screens.HistoryScreen
import com.missionalarm.app.ui.screens.HomeDashboardScreen
import com.missionalarm.app.ui.screens.WorkoutScreen
import com.missionalarm.app.ui.screens.PermissionsSetupScreen
import com.missionalarm.app.ui.viewmodel.ActiveMissionViewModel
import com.missionalarm.app.ui.viewmodel.HistoryViewModel
import com.missionalarm.app.ui.viewmodel.HomeViewModel
import com.missionalarm.app.ui.viewmodel.PermissionsViewModel
import com.missionalarm.app.ui.viewmodel.SettingsViewModel

object NavRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val HISTORY = "history"
    const val PERMISSIONS = "permissions"
    const val ACTIVE_MISSION = "active_mission"
    const val COMPLETION = "completion"
    const val WORKOUT = "workout"
}

@Composable
fun MissionAlarmNavHost() {
    val navController = rememberNavController()
    val homeVm: HomeViewModel = viewModel()
    val settingsVm: SettingsViewModel = viewModel()
    val historyVm: HistoryViewModel = viewModel()
    val permissionsVm: PermissionsViewModel = viewModel()
    val activeMissionVm: ActiveMissionViewModel = viewModel()

    val homeState by homeVm.uiState.collectAsStateWithLifecycle()
    val permissionsState by permissionsVm.status.collectAsStateWithLifecycle()
    val missionState by activeMissionVm.missionState.collectAsStateWithLifecycle()

    LaunchedEffect(missionState.isAlarmRinging, missionState.isAllCompleted) {
        val currentRoute = navController.currentDestination?.route
        if (missionState.isAlarmRinging && currentRoute != NavRoutes.ACTIVE_MISSION) {
            navController.navigate(NavRoutes.ACTIVE_MISSION) {
                launchSingleTop = true
            }
        } else if (missionState.isAllCompleted && currentRoute == NavRoutes.ACTIVE_MISSION) {
            navController.navigate(NavRoutes.COMPLETION) {
                popUpTo(NavRoutes.HOME)
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = NavRoutes.HOME
    ) {
        composable(NavRoutes.HOME) {
            Box(Modifier.fillMaxSize()) {
            HomeDashboardScreen(
                state = homeState,
                permissions = permissionsState,
                onToggleAlarm = homeVm::toggleAlarmEnabled,
                onTestAlarm = homeVm::launchTestAlarm,
                onResumeActiveMission = {
                    navController.navigate(NavRoutes.ACTIVE_MISSION) { launchSingleTop = true }
                },
                onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                onOpenHistory = { navController.navigate(NavRoutes.HISTORY) },
                onOpenPermissions = { navController.navigate(NavRoutes.PERMISSIONS) }
            )
            Button(onClick = { navController.navigate(NavRoutes.WORKOUT) }, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) { Text("2027 WORKOUT") }
            }
        }

        composable(NavRoutes.WORKOUT) { WorkoutScreen(onBack = { navController.popBackStack() }) }

        composable(NavRoutes.SETTINGS) {
            val config by settingsVm.config.collectAsStateWithLifecycle()
            AlarmSettingsScreen(
                config = config,
                onUpdateTime = settingsVm::updateTime,
                onToggleDay = settingsVm::toggleDay,
                onSelectAllDays = settingsVm::selectAllDays,
                onUpdateTargets = settingsVm::updateTargets,
                onUpdateStrictMode = settingsVm::updateStrictMode,
                onUpdateSoundAndVibration = settingsVm::updateSoundAndVibration,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.HISTORY) {
            val historyState by historyVm.uiState.collectAsStateWithLifecycle()
            HistoryScreen(
                state = historyState,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.PERMISSIONS) {
            PermissionsSetupScreen(
                status = permissionsState,
                onRefreshStatus = permissionsVm::refresh,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.ACTIVE_MISSION) {
            val cameraState by activeMissionVm.cameraState.collectAsStateWithLifecycle()
            ActiveMissionScreen(
                missionState = missionState,
                cameraState = cameraState,
                cameraAnalyzer = activeMissionVm.cameraAnalyzer,
                onEnsureDetectorInitialized = activeMissionVm::ensureDetectorInitialized,
                onToggleCameraLens = activeMissionVm::toggleCameraLens,
                onRetryDetector = activeMissionVm::retryDetector,
                onReportCameraError = activeMissionVm::reportCameraError,
                onConfirmManualMission = activeMissionVm::confirmManualMission,
                onDismissIfAllowed = {
                    activeMissionVm.dismissIfStrictModeDisabled()
                    navController.popBackStack(NavRoutes.HOME, inclusive = false)
                }
            )
        }

        composable(NavRoutes.COMPLETION) {
            CompletionScreen(
                missionState = missionState,
                onDone = {
                    activeMissionVm.resetSessionAfterCompletion()
                    navController.popBackStack(NavRoutes.HOME, inclusive = false)
                }
            )
        }
    }
}
