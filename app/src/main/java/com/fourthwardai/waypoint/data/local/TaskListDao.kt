package com.fourthwardai.waypoint.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskListDao {
    @Query(
        """
        SELECT task_lists.*, COUNT(tasks.id) AS remaining_task_count
        FROM task_lists
        LEFT JOIN tasks ON tasks.list_id = task_lists.id AND tasks.is_completed = 0
        GROUP BY task_lists.id
        ORDER BY task_lists.created_at_millis ASC, task_lists.id ASC
        """,
    )
    fun observeTaskListsWithRemainingCounts(): Flow<List<TaskListWithRemainingCount>>

    @Query("SELECT * FROM task_lists WHERE id = :taskListId")
    fun observeTaskList(taskListId: Long): Flow<TaskListEntity?>

    @Query("SELECT * FROM task_lists ORDER BY created_at_millis ASC, id ASC")
    suspend fun getTaskLists(): List<TaskListEntity>

    @Insert
    suspend fun insertTaskList(taskList: TaskListEntity): Long

    /** Returns how many lists were deleted. The foreign key on `tasks.list_id` deletes the list's tasks too. */
    @Query("DELETE FROM task_lists WHERE id = :taskListId")
    suspend fun deleteTaskList(taskListId: Long): Int

    @Query("SELECT COUNT(*) FROM task_lists")
    suspend fun countTaskLists(): Int
}
