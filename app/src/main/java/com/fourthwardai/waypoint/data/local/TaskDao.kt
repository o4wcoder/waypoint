package com.fourthwardai.waypoint.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query(
        """
        SELECT * FROM tasks
        ORDER BY is_completed ASC, due_date IS NULL ASC, due_date ASC, created_at_millis ASC
        """,
    )
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE list_id = :taskListId
        ORDER BY is_completed ASC, due_date IS NULL ASC, due_date ASC, created_at_millis ASC
        """,
    )
    fun observeTasksInList(taskListId: Long): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE list_id IS NULL
        ORDER BY is_completed ASC, due_date IS NULL ASC, due_date ASC, created_at_millis ASC
        """,
    )
    fun observeInboxTasks(): Flow<List<TaskEntity>>

    /**
     * Remaining tasks due on [date] or earlier, so overdue tasks stay in Today, plus the tasks in
     * [alsoIncludedTaskIds] whatever their state.
     */
    @Query(
        """
        SELECT * FROM tasks
        WHERE (is_completed = 0 AND due_date <= :date) OR id IN (:alsoIncludedTaskIds)
        ORDER BY is_completed ASC, due_date IS NULL ASC, due_date ASC, created_at_millis ASC
        """,
    )
    fun observeRemainingTasksDueByOrMatchingIds(date: LocalDate, alsoIncludedTaskIds: Set<Long>): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeTask(taskId: Long): Flow<TaskEntity?>

    @Query("SELECT COUNT(*) FROM tasks WHERE is_completed = 0")
    fun observeRemainingTaskCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tasks WHERE is_completed = 0 AND list_id IS NULL")
    fun observeRemainingInboxTaskCount(): Flow<Int>

    /** Counts remaining tasks due on [date] or earlier, so overdue tasks stay in Today. */
    @Query("SELECT COUNT(*) FROM tasks WHERE is_completed = 0 AND due_date <= :date")
    fun observeRemainingTaskCountDueBy(date: LocalDate): Flow<Int>

    @Insert
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun saveTaskChanges(task: TaskEntity): Int

    @Query("UPDATE tasks SET is_completed = :isCompleted, updated_at_millis = :updatedAtMillis WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: Long, isCompleted: Boolean, updatedAtMillis: Long): Int

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTask(taskId: Long): Int

    @Query("DELETE FROM tasks WHERE is_completed = 1")
    suspend fun deleteCompletedTasks(): Int
}
