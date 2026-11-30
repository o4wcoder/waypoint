package com.fourthwardai.waypoint

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fourthwardai.waypoint.ui.lists.ListsHomeScreen
import com.fourthwardai.waypoint.ui.theme.WaypointTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            WaypointTheme {
                // TODO: Open the Inbox, Today, list details and New list screens once they're designed.
                ListsHomeScreen(
                    onInboxClick = {},
                    onTodayClick = {},
                    onTaskListClick = {},
                    onNewListClick = {},
                )
            }
        }
    }
}
