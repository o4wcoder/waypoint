package com.fourthwardai.waypoint.domain

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>

    fun observeTask(taskId: Long): Flow<Task?>

    /** Returns the new task's id. Throws [IllegalArgumentException] for a blank title. */
    suspend fun createTask(title: String, notes: String? = null, dueDate: LocalDate? = null): Long

    /** Saves title, notes and due date. Returns false when the task no longer exists. */
    suspend fun saveTaskChanges(task: Task): Boolean

    /** Returns false when the task no longer exists. */
    suspend fun setTaskCompleted(taskId: Long, isCompleted: Boolean): Boolean

    /** Returns false when the task no longer exists. */
    suspend fun deleteTask(taskId: Long): Boolean

    /** Returns the number of tasks deleted. */
    suspend fun deleteCompletedTasks(): Int
}
