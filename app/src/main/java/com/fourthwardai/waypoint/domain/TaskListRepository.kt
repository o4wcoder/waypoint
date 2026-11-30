package com.fourthwardai.waypoint.domain

import kotlinx.coroutines.flow.Flow

interface TaskListRepository {
    /** The user's lists, oldest first, each with its number of tasks not yet completed. */
    fun observeTaskListSummaries(): Flow<List<TaskListSummary>>

    /** Returns the new list's id. Throws [IllegalArgumentException] for a blank name. */
    suspend fun createTaskList(name: String, icon: TaskListIcon = TaskListIcon.Checklist): Long
}
