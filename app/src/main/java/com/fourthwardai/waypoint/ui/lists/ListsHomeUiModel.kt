package com.fourthwardai.waypoint.ui.lists

import com.fourthwardai.waypoint.domain.TaskListIcon

data class ListsHomeUiModel(
    /** Inbox and Today plus the user's own lists, as the header counts them. */
    val listCount: Int,
    val remainingTaskCount: Int,
    val inboxRemainingTaskCount: Int,
    val todayRemainingTaskCount: Int,
    /** Null when the user has no lists of their own, which hides the My lists section. */
    val taskLists: List<TaskListRowUiModel>?,
)

data class TaskListRowUiModel(val id: Long, val name: String, val icon: TaskListIcon, val remainingTaskCount: Int)
