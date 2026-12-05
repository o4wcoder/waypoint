package com.fourthwardai.waypoint.ui.tasklist

sealed interface TaskListAlertType {
    data object NewTaskAlert : TaskListAlertType
}
