package com.fourthwardai.waypoint.ui.tasklist

sealed interface TaskListEvent {

    data object AddTaskClicked : TaskListEvent

    data class TaskCompletedChanged(val taskId: Long, val isCompleted: Boolean) : TaskListEvent

    data class NewTaskTitleSubmitted(val title: String) : TaskListEvent

    data object AlertDismissed : TaskListEvent

    data object DeleteTaskListClicked : TaskListEvent

    data object DeleteTaskListConfirmed : TaskListEvent
}
