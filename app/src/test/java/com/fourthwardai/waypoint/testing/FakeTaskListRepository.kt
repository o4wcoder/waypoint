package com.fourthwardai.waypoint.testing

import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.domain.TaskListRepository
import com.fourthwardai.waypoint.domain.TaskListSummary
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

/** Counts remaining tasks from [taskRepository], as Room joins the two tables. */
class FakeTaskListRepository(
    private val taskRepository: FakeTaskRepository,
    private val clock: Clock = MutableClock(),
) : TaskListRepository {
    private val taskLists = MutableStateFlow<List<TaskList>>(emptyList())
    private var lastTaskListId = 0L

    override fun observeTaskListSummaries(): Flow<List<TaskListSummary>> =
        combine(taskLists, taskRepository.observeTasks()) { lists, tasks ->
            lists.sortedWith(compareBy<TaskList> { it.createdAt }.thenBy { it.id }).map { taskList ->
                TaskListSummary(
                    taskList = taskList,
                    remainingTaskCount = tasks.count { it.listId == taskList.id && !it.isCompleted },
                )
            }
        }

    override suspend fun createTaskList(name: String, icon: TaskListIcon): Long {
        require(name.isNotBlank()) { "List name must not be blank" }
        require(name.trim().length <= TaskList.MAX_NAME_LENGTH) {
            "List name must be at most ${TaskList.MAX_NAME_LENGTH} characters"
        }
        val now = clock.instant()
        val taskList =
            TaskList(id = ++lastTaskListId, name = name.trim(), icon = icon, createdAt = now, updatedAt = now)
        taskLists.update { it + taskList }
        return taskList.id
    }
}
