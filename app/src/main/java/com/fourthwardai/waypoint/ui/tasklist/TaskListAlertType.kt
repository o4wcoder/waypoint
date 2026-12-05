package com.fourthwardai.waypoint.ui.tasklist

sealed interface TaskListAlertType {
    data object NewTaskAlert : TaskListAlertType

    /** Asks the user to confirm deleting the list shown on the screen. */
    data object DeleteTaskListAlert : TaskListAlertType
}
