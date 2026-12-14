package com.missionalarm.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MissionDarkColorScheme = darkColorScheme(
    primary = MissionRed,
    onPrimary = MissionWhite,
    primaryContainer = MissionRedDim,
    onPrimaryContainer = MissionWhite,
    secondary = MissionWhite,
    onSecondary = MissionBlack,
    secondaryContainer = MissionSurfaceHigh,
    onSecondaryContainer = MissionWhite,
    background = MissionBlack,
    onBackground = MissionWhite,
    surface = MissionCharcoal,
    onSurface = MissionWhite,
    surfaceVariant = MissionSurface,
    onSurfaceVariant = MissionSteel,
    outline = MissionBorder,
    error = MissionRedBright,
    onError = MissionWhite
)

@Composable
fun MissionAlarmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MissionDarkColorScheme,
        typography = MissionTypography,
        content = content
    )
}
