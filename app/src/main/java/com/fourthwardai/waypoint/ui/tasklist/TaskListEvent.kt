package com.fourthwardai.waypoint.ui.tasklist

sealed interface TaskListEvent {

    data object AddTaskClick : TaskListEvent

    data class TaskCompletedClick(val taskId: Long, val isCompleted: Boolean) : TaskListEvent

    data class CreateTaskClick(val title: String) : TaskListEvent

    data object DismissDialog : TaskListEvent
}
