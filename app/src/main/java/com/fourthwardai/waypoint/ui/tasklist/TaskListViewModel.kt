package com.fourthwardai.waypoint.ui.tasklist

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourthwardai.waypoint.R
import com.fourthwardai.waypoint.domain.Task
import com.fourthwardai.waypoint.domain.TaskListRepository
import com.fourthwardai.waypoint.domain.TaskRepository
import com.fourthwardai.waypoint.ui.UiText
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

@HiltViewModel(assistedFactory = TaskListViewModel.Factory::class)
class TaskListViewModel @AssistedInject constructor(
    @Assisted private val taskGroup: TaskGroup,
    private val taskRepository: TaskRepository,
    private val taskListRepository: TaskListRepository,
    private val clock: Clock,
) : ViewModel() {
    /**
     * Tasks completed while this screen is open, oldest first. Today keeps showing them, struck through, so a mis-tap
     * can be undone, even after it's undone; they drop off once the user leaves and this ViewModel is cleared. Capped
     * at [MAX_RETAINED_TODAY_TASKS], since each id is one SQL parameter.
     */
    private val retainedTodayTaskIds = MutableStateFlow<Set<Long>>(emptySet())

    private val dataState = MutableStateFlow(TaskListDataState())

    val uiState: StateFlow<TaskListUiState> = observeUiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TaskListUiState.Loading)

    /**
     * On Today, a task completed here stays on screen. If the change isn't stored, a task newly kept this way is let go
     * again, so a later completion from elsewhere doesn't keep it on screen.
     */
    private fun setTaskCompleted(taskId: Long, isCompleted: Boolean) {
        val isNewlyRetained = isCompleted && taskId !in retainedTodayTaskIds.value
        if (isNewlyRetained) retainedTodayTaskIds.update { it.withRetainedTask(taskId) }
        viewModelScope.launch {
            val isStored = try {
                taskRepository.setTaskCompleted(taskId, isCompleted)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Couldn't change whether a task is completed")
                false
            }
            if (!isStored && isNewlyRetained) retainedTodayTaskIds.update { it - taskId }
        }
    }

    /**
     * Saves the task. A task added to a user's list goes in that list; one added from Inbox has no list, and one
     * added from Today has no list and is due today, so it shows up there. Ignored for blank titles.
     */
    private fun createTask(title: String) {
        dismissAlert()
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        viewModelScope.launch {
            try {
                when (taskGroup) {
                    TaskGroup.Inbox -> taskRepository.createTask(title = trimmedTitle)

                    TaskGroup.Today -> taskRepository.createTask(title = trimmedTitle, dueDate = LocalDate.now(clock))

                    is TaskGroup.UserList -> taskRepository.createTask(
                        title = trimmedTitle,
                        listId = taskGroup.taskListId,
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Couldn't save a new task")
            }
        }
    }

    /**
     * Deletes the user's list and its tasks. The screen closes once the list is gone, as it does for any missing list.
     * If the delete fails, the screen stays open.
     */
    private fun deleteTaskList() {
        dismissAlert()
        if (taskGroup !is TaskGroup.UserList) return
        viewModelScope.launch {
            try {
                taskListRepository.deleteTaskList(taskGroup.taskListId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Couldn't delete a list")
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeUiState(): Flow<TaskListUiState> = when (taskGroup) {
        TaskGroup.Inbox ->
            combine(
                dataState,
                taskRepository.observeInboxTasks(),
            ) { dataState, tasks ->
                loadedUiState(
                    dataState = dataState,
                    UiText.StringResource(R.string.task_list_inbox),
                    tasks,
                    R.string.task_list_no_tasks,
                )
            }

        TaskGroup.Today ->
            combine(
                dataState,
                retainedTodayTaskIds
                    .flatMapLatest { taskIds -> taskRepository.observeTodayTasks(alsoIncludedTaskIds = taskIds) },
            ) { dataState, tasks ->
                loadedUiState(
                    dataState = dataState,
                    title = UiText.StringResource(R.string.task_list_today),
                    tasks = tasks,
                    emptyTasksMessageResId = R.string.task_list_nothing_due_today,
                )
            }

        is TaskGroup.UserList -> combine(
            taskListRepository.observeTaskList(taskGroup.taskListId),
            taskRepository.observeTasksInList(taskGroup.taskListId),
            dataState,
        ) { taskList, tasks, dataState ->
            if (taskList == null) {
                TaskListUiState.TaskListMissing
            } else {
                loadedUiState(
                    dataState = dataState,
                    UiText.UserText(taskList.name),
                    tasks,
                    R.string.task_list_no_tasks,
                )
            }
        }
    }

    private fun showAlert(alertType: TaskListAlertType) {
        dataState.update { it.copy(alertType = alertType) }
    }

    private fun dismissAlert() {
        dataState.update { it.copy(alertType = null) }
    }

    private fun onEvent(event: TaskListEvent) {
        when (event) {
            TaskListEvent.AddTaskClicked -> showAlert(TaskListAlertType.NewTaskAlert)

            TaskListEvent.AlertDismissed -> dismissAlert()

            is TaskListEvent.NewTaskTitleSubmitted -> createTask(event.title)

            is TaskListEvent.TaskCompletedChanged -> setTaskCompleted(
                taskId = event.taskId,
                isCompleted = event.isCompleted,
            )

            TaskListEvent.DeleteTaskListClicked -> showAlert(TaskListAlertType.DeleteTaskListAlert)

            TaskListEvent.DeleteTaskListConfirmed -> deleteTaskList()
        }
    }

    private fun loadedUiState(
        dataState: TaskListDataState,
        title: UiText,
        tasks: List<Task>,
        @StringRes emptyTasksMessageResId: Int,
    ) = TaskListUiState.Loaded(
        TaskListUiModel(
            title = title,
            tasks = tasks.map { TaskRowUiModel(id = it.id, title = it.title, isCompleted = it.isCompleted) },
            emptyTasksMessage = if (tasks.isEmpty()) UiText.StringResource(emptyTasksMessageResId) else null,
            canDeleteTaskList = taskGroup is TaskGroup.UserList,
            alert = dataState.alertType,
            eventSink = ::onEvent,
        ),
    )

    /** Adds [taskId] as the newest, dropping the oldest past [MAX_RETAINED_TODAY_TASKS]. */
    private fun Set<Long>.withRetainedTask(taskId: Long): Set<Long> =
        (this - taskId + taskId).toList().takeLast(MAX_RETAINED_TODAY_TASKS).toSet()

    @AssistedFactory
    interface Factory {
        fun create(taskGroup: TaskGroup): TaskListViewModel
    }

    internal companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /** Far below SQLite's 32,766 bound parameters on API 33+, and more than anyone completes in one visit. */
        const val MAX_RETAINED_TODAY_TASKS = 500
    }
}
