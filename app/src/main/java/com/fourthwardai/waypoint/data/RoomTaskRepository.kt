package com.fourthwardai.waypoint.data

import com.fourthwardai.waypoint.data.local.TaskDao
import com.fourthwardai.waypoint.data.local.TaskEntity
import com.fourthwardai.waypoint.data.local.toTask
import com.fourthwardai.waypoint.data.local.toTaskEntity
import com.fourthwardai.waypoint.di.IoDispatcher
import com.fourthwardai.waypoint.domain.Task
import com.fourthwardai.waypoint.domain.TaskRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomTaskRepository @Inject constructor(
    private val taskDao: TaskDao,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : TaskRepository {
    override fun observeTasks(): Flow<List<Task>> = taskDao.observeTasks()
        .map { tasks -> tasks.map(TaskEntity::toTask) }
        .flowOn(ioDispatcher)

    override fun observeTask(taskId: Long): Flow<Task?> = taskDao.observeTask(taskId)
        .map { it?.toTask() }
        .flowOn(ioDispatcher)

    override fun observeTasksInList(taskListId: Long): Flow<List<Task>> = taskDao.observeTasksInList(taskListId)
        .map { tasks -> tasks.map(TaskEntity::toTask) }
        .flowOn(ioDispatcher)

    override fun observeInboxTasks(): Flow<List<Task>> = taskDao.observeInboxTasks()
        .map { tasks -> tasks.map(TaskEntity::toTask) }
        .flowOn(ioDispatcher)

    // TODO(#48): The date is read once per collection, so a screen left open past midnight keeps yesterday's tasks.
    override fun observeTodayTasks(alsoIncludedTaskIds: Set<Long>): Flow<List<Task>> = flow {
        emitAll(taskDao.observeRemainingTasksDueByOrMatchingIds(LocalDate.now(clock), alsoIncludedTaskIds))
    }.map { tasks -> tasks.map(TaskEntity::toTask) }
        .flowOn(ioDispatcher)

    override fun observeRemainingTaskCount(): Flow<Int> = taskDao.observeRemainingTaskCount().flowOn(ioDispatcher)

    override fun observeRemainingInboxTaskCount(): Flow<Int> =
        taskDao.observeRemainingInboxTaskCount().flowOn(ioDispatcher)

    // TODO(#48): The date is read once per collection, so a screen left open past midnight keeps yesterday's count.
    override fun observeRemainingTodayTaskCount(): Flow<Int> = flow {
        emitAll(taskDao.observeRemainingTaskCountDueBy(LocalDate.now(clock)))
    }.flowOn(ioDispatcher)

    override suspend fun createTask(title: String, notes: String?, dueDate: LocalDate?, listId: Long?): Long {
        val trimmedTitle = title.trim()
        require(trimmedTitle.isNotEmpty()) { "Task title must not be blank" }
        val nowMillis = clock.millis()
        return withContext(ioDispatcher) {
            taskDao.insertTask(
                TaskEntity(
                    title = trimmedTitle,
                    notes = notes?.trim()?.ifEmpty { null },
                    dueDate = dueDate,
                    createdAtMillis = nowMillis,
                    updatedAtMillis = nowMillis,
                    listId = listId,
                ),
            )
        }
    }

    override suspend fun saveTaskChanges(task: Task): Boolean {
        val trimmedTitle = task.title.trim()
        require(trimmedTitle.isNotEmpty()) { "Task title must not be blank" }
        val editedTask = task.copy(
            title = trimmedTitle,
            notes = task.notes?.trim()?.ifEmpty { null },
            updatedAt = clock.instant(),
        )
        return withContext(ioDispatcher) { taskDao.saveTaskChanges(editedTask.toTaskEntity()) > 0 }
    }

    override suspend fun setTaskCompleted(taskId: Long, isCompleted: Boolean): Boolean {
        val nowMillis = clock.millis()
        return withContext(ioDispatcher) { taskDao.setTaskCompleted(taskId, isCompleted, nowMillis) > 0 }
    }

    override suspend fun deleteTask(taskId: Long): Boolean = withContext(ioDispatcher) {
        taskDao.deleteTask(taskId) > 0
    }

    override suspend fun deleteCompletedTasks(): Int = withContext(ioDispatcher) { taskDao.deleteCompletedTasks() }
}
