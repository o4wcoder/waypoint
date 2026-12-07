package com.fourthwardai.waypoint.testing

import com.fourthwardai.waypoint.data.trimmedTaskNotes
import com.fourthwardai.waypoint.data.trimmedTaskTitle
import com.fourthwardai.waypoint.domain.Task
import com.fourthwardai.waypoint.domain.TaskRepository
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeTaskRepository(private val clock: Clock = MutableClock()) : TaskRepository {
    private val tasks = MutableStateFlow<List<Task>>(emptyList())
    private var lastTaskId = 0L

    val currentTasks: List<Task> get() = tasks.value

    /** When true, [createTask] throws as Room does when the insert fails, for example when storage is full. */
    var shouldFailToCreateTask = false

    /** When set, [createTask] waits until it completes, so tests can act while a save is running. */
    var taskCreationGate: CompletableDeferred<Unit>? = null

    /** When true, [setTaskCompleted] throws as Room does when the update fails. */
    var shouldFailToSetTaskCompleted = false

    override fun observeTasks(): Flow<List<Task>> = tasks.map { it.sortedForDisplay() }

    override fun observeTask(taskId: Long): Flow<Task?> = tasks.map { list -> list.find { it.id == taskId } }

    override fun observeTasksInList(taskListId: Long): Flow<List<Task>> =
        tasks.map { list -> list.filter { it.listId == taskListId }.sortedForDisplay() }

    override fun observeInboxTasks(): Flow<List<Task>> =
        tasks.map { list -> list.filter { it.listId == null }.sortedForDisplay() }

    override fun observeTodayTasks(alsoIncludedTaskIds: Set<Long>): Flow<List<Task>> {
        val today = LocalDate.now(clock)
        return tasks.map { list ->
            list.filter { task ->
                (!task.isCompleted && task.dueDate?.isAfter(today) == false) || task.id in alsoIncludedTaskIds
            }.sortedForDisplay()
        }
    }

    override fun observeRemainingTaskCount(): Flow<Int> = tasks.map { list -> list.count { !it.isCompleted } }

    override fun observeRemainingInboxTaskCount(): Flow<Int> =
        tasks.map { list -> list.count { !it.isCompleted && it.listId == null } }

    override fun observeRemainingTodayTaskCount(): Flow<Int> {
        val today = LocalDate.now(clock)
        return tasks.map { list -> list.count { !it.isCompleted && it.dueDate?.isAfter(today) == false } }
    }

    override suspend fun createTask(title: String, notes: String?, dueDate: LocalDate?, listId: Long?): Long {
        val trimmedTitle = title.trimmedTaskTitle()
        val trimmedNotes = notes.trimmedTaskNotes()
        taskCreationGate?.await()
        check(!shouldFailToCreateTask) { "Simulated insert failure" }
        val now = clock.instant()
        val task = Task(
            id = ++lastTaskId,
            title = trimmedTitle,
            notes = trimmedNotes,
            isCompleted = false,
            dueDate = dueDate,
            createdAt = now,
            updatedAt = now,
            listId = listId,
        )
        tasks.update { it + task }
        return task.id
    }

    override suspend fun saveTaskChanges(task: Task): Boolean {
        val trimmedTitle = task.title.trimmedTaskTitle()
        val trimmedNotes = task.notes.trimmedTaskNotes()
        return replaceTask(task.id) {
            task.copy(
                title = trimmedTitle,
                notes = trimmedNotes,
                updatedAt = clock.instant(),
            )
        }
    }

    override suspend fun setTaskCompleted(taskId: Long, isCompleted: Boolean): Boolean {
        check(!shouldFailToSetTaskCompleted) { "Simulated update failure" }
        return replaceTask(taskId) { it.copy(isCompleted = isCompleted, updatedAt = clock.instant()) }
    }

    override suspend fun deleteTask(taskId: Long): Boolean {
        val exists = tasks.value.any { it.id == taskId }
        tasks.update { list -> list.filterNot { it.id == taskId } }
        return exists
    }

    override suspend fun deleteCompletedTasks(): Int {
        val completedCount = tasks.value.count { it.isCompleted }
        tasks.update { list -> list.filterNot { it.isCompleted } }
        return completedCount
    }

    /** Called by [FakeTaskListRepository.deleteTaskList], as Room cascades a list's deletion to its tasks. */
    fun deleteTasksInList(taskListId: Long) {
        tasks.update { list -> list.filterNot { it.listId == taskListId } }
    }

    private fun replaceTask(taskId: Long, transform: (Task) -> Task): Boolean {
        val exists = tasks.value.any { it.id == taskId }
        tasks.update { list -> list.map { if (it.id == taskId) transform(it) else it } }
        return exists
    }

    private fun List<Task>.sortedForDisplay() = sortedWith(
        compareBy<Task> { it.isCompleted }
            .thenBy { it.dueDate == null }
            .thenBy { it.dueDate }
            .thenBy { it.createdAt },
    )
}
