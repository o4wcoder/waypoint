package com.fourthwardai.waypoint.ui.listdetails

sealed interface ListDetailsUiState {
    /** The list hasn't been read from the database yet. */
    data object Loading : ListDetailsUiState

    /** The list no longer exists, so the screen should close. */
    data object TaskListDeleted : ListDetailsUiState

    data class Loaded(val uiModel: ListDetailsUiModel) : ListDetailsUiState
}

data class ListDetailsUiModel(
    val listName: String,
    /** Null when the list has no tasks, which shows the empty message instead. */
    val tasks: List<TaskRowUiModel>?,
)

data class TaskRowUiModel(val id: Long, val title: String, val isCompleted: Boolean)

data class NewTaskDialogUiModel(
    /** True from the moment Add is tapped until the task is stored or saving fails. */
    val isSaving: Boolean,
    /** True when the last save failed, so the dialog shows an error and the user can try again. */
    val hasSaveFailed: Boolean,
)
