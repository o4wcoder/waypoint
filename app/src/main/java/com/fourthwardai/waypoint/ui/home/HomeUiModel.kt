package com.fourthwardai.waypoint.ui.home

import com.fourthwardai.waypoint.domain.TaskListIcon

data class HomeUiModel(
    /** Inbox and Today plus the user's own lists, as the header counts them. */
    val listCount: Int,
    val remainingTaskCount: Int,
    val inboxRemainingTaskCount: Int,
    val todayRemainingTaskCount: Int,
    /** Null when the user has no lists of their own, which hides the My lists section. */
    val taskLists: List<TaskListRowUiModel>?,
)

data class TaskListRowUiModel(val id: Long, val name: String, val icon: TaskListIcon, val remainingTaskCount: Int)

data class NewListDialogUiModel(
    /** True from the moment Add is tapped until the list is stored or saving fails. */
    val isSaving: Boolean,
    /** True when the last save failed, so the dialog shows an error and the user can try again. */
    val hasSaveFailed: Boolean,
)
