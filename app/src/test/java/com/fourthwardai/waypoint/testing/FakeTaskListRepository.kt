package com.fourthwardai.waypoint.testing

import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.domain.TaskListRepository
import com.fourthwardai.waypoint.domain.TaskListSummary
import java.time.Clock
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Counts remaining tasks from [taskRepository], as Room joins the two tables. */
class FakeTaskListRepository(
    private val taskRepository: FakeTaskRepository,
    private val clock: Clock = MutableClock(),
) : TaskListRepository {
    private val taskLists = MutableStateFlow<List<TaskList>>(emptyList())
    private var lastTaskListId = 0L

    /** When true, [createTaskList] throws as Room does when the insert fails, for example when storage is full. */
    var shouldFailToCreateTaskList = false

    /** When set, [createTaskList] waits until it completes, so tests can act while a save is running. */
    var taskListCreationGate: CompletableDeferred<Unit>? = null

    override fun observeTaskListSummaries(): Flow<List<TaskListSummary>> =
        combine(taskLists, taskRepository.observeTasks()) { lists, tasks ->
            lists.sortedWith(compareBy<TaskList> { it.createdAt }.thenBy { it.id }).map { taskList ->
                TaskListSummary(
                    taskList = taskList,
                    remainingTaskCount = tasks.count { it.listId == taskList.id && !it.isCompleted },
                )
            }
        }

    override fun observeTaskList(taskListId: Long): Flow<TaskList?> =
        taskLists.map { lists -> lists.find { it.id == taskListId } }

    override suspend fun findTaskListByName(name: String): TaskList? {
        val searchedName = name.trim().lowercase(Locale.ROOT)
        if (searchedName.isEmpty()) return null
        return taskLists.value
            .sortedWith(compareBy<TaskList> { it.createdAt }.thenBy { it.id })
            .firstOrNull { it.name.lowercase(Locale.ROOT) == searchedName }
    }

    /** When true, [deleteTaskList] throws as Room does when the delete fails. */
    var shouldFailToDeleteTaskList = false

    /** Removes the list and its tasks, as Room's cascading foreign key does. */
    override suspend fun deleteTaskList(taskListId: Long): Boolean {
        check(!shouldFailToDeleteTaskList) { "Simulated delete failure" }
        val exists = taskLists.value.any { it.id == taskListId }
        taskLists.update { lists -> lists.filterNot { it.id == taskListId } }
        taskRepository.deleteTasksInList(taskListId)
        return exists
    }

    override suspend fun createTaskList(name: String, icon: TaskListIcon): Long {
        require(name.isNotBlank()) { "List name must not be blank" }
        taskListCreationGate?.await()
        check(!shouldFailToCreateTaskList) { "Simulated insert failure" }
        require(name.trim().length <= TaskList.MAX_NAME_LENGTH_CHARS) {
            "List name must be at most ${TaskList.MAX_NAME_LENGTH_CHARS} characters"
        }
        val now = clock.instant()
        val taskList =
            TaskList(id = ++lastTaskListId, name = name.trim(), icon = icon, createdAt = now, updatedAt = now)
        taskLists.update { it + taskList }
        return taskList.id
    }
}
