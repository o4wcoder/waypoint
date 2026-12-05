package com.fourthwardai.waypoint.domain

import kotlinx.coroutines.flow.Flow

interface TaskListRepository {
    /** The user's lists, oldest first, each with its number of tasks not yet completed. */
    fun observeTaskListSummaries(): Flow<List<TaskListSummary>>

    /** Emits null when the list doesn't exist, for example after it's deleted. */
    fun observeTaskList(taskListId: Long): Flow<TaskList?>

    /**
     * Returns the new list's id. Throws [IllegalArgumentException] for a blank name or one longer than
     * [TaskList.MAX_NAME_LENGTH_CHARS] after trimming.
     */
    suspend fun createTaskList(name: String, icon: TaskListIcon = TaskListIcon.Checklist): Long

    /** Deletes the list and every task in it. Returns false when the list doesn't exist. */
    suspend fun deleteTaskList(taskListId: Long): Boolean
}
