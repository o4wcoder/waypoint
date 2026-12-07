package com.fourthwardai.waypoint.data

import com.fourthwardai.waypoint.data.local.TaskListDao
import com.fourthwardai.waypoint.data.local.TaskListEntity
import com.fourthwardai.waypoint.data.local.TaskListWithRemainingCount
import com.fourthwardai.waypoint.data.local.toTaskList
import com.fourthwardai.waypoint.data.local.toTaskListSummary
import com.fourthwardai.waypoint.di.IoDispatcher
import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.domain.TaskListRepository
import com.fourthwardai.waypoint.domain.TaskListSummary
import java.time.Clock
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomTaskListRepository @Inject constructor(
    private val taskListDao: TaskListDao,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : TaskListRepository {
    override fun observeTaskListSummaries(): Flow<List<TaskListSummary>> =
        taskListDao.observeTaskListsWithRemainingCounts()
            .map { taskLists -> taskLists.map(TaskListWithRemainingCount::toTaskListSummary) }
            .flowOn(ioDispatcher)

    override fun observeTaskList(taskListId: Long): Flow<TaskList?> = taskListDao.observeTaskList(taskListId)
        .map { it?.toTaskList() }
        .flowOn(ioDispatcher)

    override suspend fun findTaskListByName(name: String): TaskList? {
        val searchedName = name.trim().lowercase(Locale.ROOT)
        if (searchedName.isEmpty()) return null
        return withContext(ioDispatcher) {
            taskListDao.getTaskLists().firstOrNull { it.name.lowercase(Locale.ROOT) == searchedName }?.toTaskList()
        }
    }

    override suspend fun createTaskList(name: String, icon: TaskListIcon): Long {
        val trimmedName = name.trim()
        require(trimmedName.isNotEmpty()) { "List name must not be blank" }
        require(trimmedName.length <= TaskList.MAX_NAME_LENGTH_CHARS) {
            "List name must be at most ${TaskList.MAX_NAME_LENGTH_CHARS} characters"
        }
        val nowMillis = clock.millis()
        return withContext(ioDispatcher) {
            taskListDao.insertTaskList(
                TaskListEntity(
                    name = trimmedName,
                    iconKey = icon.storageKey,
                    createdAtMillis = nowMillis,
                    updatedAtMillis = nowMillis,
                ),
            )
        }
    }

    override suspend fun deleteTaskList(taskListId: Long): Boolean = withContext(ioDispatcher) {
        taskListDao.deleteTaskList(taskListId) > 0
    }
}
