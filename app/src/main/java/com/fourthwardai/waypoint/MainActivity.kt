package com.fourthwardai.waypoint

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fourthwardai.waypoint.ui.home.HomeScreen
import com.fourthwardai.waypoint.ui.theme.WaypointTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            WaypointTheme {
                // TODO: Open the Inbox, Today and list details screens once they're designed.
                HomeScreen(
                    onInboxClick = {},
                    onTodayClick = {},
                    onTaskListClick = {},
                )
            }
        }
    }
}
