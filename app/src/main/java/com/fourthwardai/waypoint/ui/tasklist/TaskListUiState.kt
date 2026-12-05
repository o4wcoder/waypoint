package com.fourthwardai.waypoint.ui.tasklist

import com.fourthwardai.waypoint.ui.UiText

sealed interface TaskListUiState {
    /** The tasks haven't been read from the database yet. */
    data object Loading : TaskListUiState

    /** The user's list doesn't exist, for example after it's deleted, so the screen should close. */
    data object TaskListMissing : TaskListUiState

    data class Loaded(val uiModel: TaskListUiModel) : TaskListUiState
}

data class TaskListUiModel(
    /** The list's name, or Inbox or Today. */
    val title: UiText,
    val tasks: List<TaskRowUiModel>,
    /** Null when there are tasks to show. */
    val emptyTasksMessage: UiText?,
    /** True only for the user's own lists: Inbox and Today aren't stored lists, so they can't be deleted. */
    val canDeleteTaskList: Boolean,
    val alert: TaskListAlertType?,
    val eventSink: (TaskListEvent) -> Unit,
)

data class TaskRowUiModel(val id: Long, val title: String, val isCompleted: Boolean)

data class NewTaskDialogUiModel(
    /** True from the moment Add is tapped until the task is stored or saving fails. */
    val isSaving: Boolean,
    /** True when the last save failed, so the dialog shows an error and the user can try again. */
    val hasSaveFailed: Boolean,
)
