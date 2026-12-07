package com.fourthwardai.waypoint.domain

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>

    fun observeTask(taskId: Long): Flow<Task?>

    /** The tasks in one list: those not yet completed first, then by due date with undated last, then oldest first. */
    fun observeTasksInList(taskListId: Long): Flow<List<Task>>

    /** Tasks not in any list, ordered like [observeTasksInList]. */
    fun observeInboxTasks(): Flow<List<Task>>

    /**
     * Tasks not yet completed that are due today or overdue, from any list, plus the tasks in [alsoIncludedTaskIds]
     * whatever their state, so a task completed on the Today screen can stay there. Ordered like [observeTasksInList].
     */
    fun observeTodayTasks(alsoIncludedTaskIds: Set<Long> = emptySet()): Flow<List<Task>>

    /** The number of tasks not yet completed, across the Inbox and every list. */
    fun observeRemainingTaskCount(): Flow<Int>

    /** The number of tasks in the Inbox not yet completed. */
    fun observeRemainingInboxTaskCount(): Flow<Int>

    /** The number of tasks not yet completed that are due today or overdue, from any list. */
    fun observeRemainingTodayTaskCount(): Flow<Int>

    /**
     * Returns the new task's id. A null [listId] puts the task in the Inbox. Throws [IllegalArgumentException] for a
     * blank title, a title longer than [Task.MAX_TITLE_LENGTH_CHARS] or notes longer than
     * [Task.MAX_NOTES_LENGTH_CHARS], after trimming.
     */
    suspend fun createTask(
        title: String,
        notes: String? = null,
        dueDate: LocalDate? = null,
        listId: Long? = null,
    ): Long

    /**
     * Saves title, notes and due date. Returns false when the task no longer exists. Throws [IllegalArgumentException]
     * for the same titles and notes [createTask] rejects.
     */
    suspend fun saveTaskChanges(task: Task): Boolean

    /** Returns false when the task no longer exists. */
    suspend fun setTaskCompleted(taskId: Long, isCompleted: Boolean): Boolean

    /** Returns false when the task no longer exists. */
    suspend fun deleteTask(taskId: Long): Boolean

    /** Returns the number of tasks deleted. */
    suspend fun deleteCompletedTasks(): Int
}
