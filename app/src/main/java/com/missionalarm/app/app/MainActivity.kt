package com.missionalarm.app.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.missionalarm.app.ui.navigation.MissionAlarmNavHost
import com.missionalarm.app.ui.theme.MissionAlarmTheme
import com.missionalarm.app.ui.theme.MissionBlack

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MissionAlarmTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MissionBlack
                ) {
                    MissionAlarmNavHost()
                }
            }
        }
    }
}
