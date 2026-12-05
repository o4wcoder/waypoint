package com.fourthwardai.waypoint.ui.tasklist

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

@HiltViewModel(assistedFactory = TaskListViewModel.Factory::class)
class TaskListViewModel @AssistedInject constructor(
    @Assisted private val taskGroup: TaskGroup,
    private val taskRepository: TaskRepository,
    taskListRepository: TaskListRepository,
    private val clock: Clock,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    /**
     * Tasks completed while this screen is open, oldest first. Today keeps showing them, struck through, so a mis-tap
     * can be undone, even after it's undone; they drop off once the user leaves and this ViewModel is cleared. Capped
     * at [MAX_RETAINED_TODAY_TASKS], since each id is one SQL parameter.
     */
    private val retainedTodayTaskIds = MutableStateFlow<Set<Long>>(emptySet())

    val uiState: StateFlow<TaskListUiState> = observeUiState(taskListRepository)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TaskListUiState.Loading)

    /**
     * Reopened after process death if it was open, so the dialog's saveable draft has somewhere to restore into.
     * A save that was running when the process died is lost, so the dialog comes back ready to save again.
     */
    private val mutableNewTaskDialog = MutableStateFlow(
        if (savedStateHandle.get<Boolean>(IS_NEW_TASK_DIALOG_OPEN_KEY) == true) readyNewTaskDialog() else null,
    )

    /** Null while the New task dialog is closed. */
    val newTaskDialog: StateFlow<NewTaskDialogUiModel?> = mutableNewTaskDialog.asStateFlow()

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

    private fun openNewTaskDialog() {
        showNewTaskDialog(readyNewTaskDialog())
    }

    /** Ignored while a save is running, so the save can't close or show its error on a dialog opened after it. */
    private fun closeNewTaskDialog() {
        if (mutableNewTaskDialog.value?.isSaving == true) return
        showNewTaskDialog(null)
    }

    /**
     * Saves the task and closes the dialog once it's stored. A task added to a user's list goes in that list; one
     * added from Inbox has no list, and one added from Today has no list and is due today, so it shows up there.
     * If saving fails, the dialog stays open so the user can try again. Ignored while a save is running, and for
     * blank titles.
     */
    private fun createTask(title: String) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        if (mutableNewTaskDialog.value?.isSaving == true) return
        mutableNewTaskDialog.update { it?.copy(isSaving = true, hasSaveFailed = false) }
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
                showNewTaskDialog(null)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Couldn't save a new task")
                mutableNewTaskDialog.update { it?.copy(isSaving = false, hasSaveFailed = true) }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeUiState(taskListRepository: TaskListRepository): Flow<TaskListUiState> = when (taskGroup) {
        TaskGroup.Inbox -> taskRepository.observeInboxTasks().map { tasks ->
            loadedUiState(UiText.StringResource(R.string.task_list_inbox), tasks, R.string.task_list_no_tasks)
        }

        TaskGroup.Today ->
            retainedTodayTaskIds
                .flatMapLatest { taskIds -> taskRepository.observeTodayTasks(alsoIncludedTaskIds = taskIds) }
                .map { tasks ->
                    loadedUiState(
                        title = UiText.StringResource(R.string.task_list_today),
                        tasks = tasks,
                        emptyTasksMessageResId = R.string.task_list_nothing_due_today,
                    )
                }

        is TaskGroup.UserList -> combine(
            taskListRepository.observeTaskList(taskGroup.taskListId),
            taskRepository.observeTasksInList(taskGroup.taskListId),
        ) { taskList, tasks ->
            if (taskList == null) {
                TaskListUiState.TaskListMissing
            } else {
                loadedUiState(UiText.UserText(taskList.name), tasks, R.string.task_list_no_tasks)
            }
        }
    }

    private fun onEvent(event: TaskListEvent) {
        when (event) {
            TaskListEvent.AddTaskClick -> openNewTaskDialog()

            TaskListEvent.DismissDialog -> closeNewTaskDialog()

            is TaskListEvent.CreateTaskClick -> createTask(event.title)

            is TaskListEvent.TaskCompletedClick -> setTaskCompleted(
                taskId = event.taskId,
                isCompleted = event.isCompleted,
            )
        }
    }

    private fun loadedUiState(title: UiText, tasks: List<Task>, @StringRes emptyTasksMessageResId: Int) =
        TaskListUiState.Loaded(
            TaskListUiModel(
                title = title,
                tasks = tasks.map { TaskRowUiModel(id = it.id, title = it.title, isCompleted = it.isCompleted) },
                emptyTasksMessage = if (tasks.isEmpty()) UiText.StringResource(emptyTasksMessageResId) else null,
                eventSink = ::onEvent,
            ),
        )

    /** Adds [taskId] as the newest, dropping the oldest past [MAX_RETAINED_TODAY_TASKS]. */
    private fun Set<Long>.withRetainedTask(taskId: Long): Set<Long> =
        (this - taskId + taskId).toList().takeLast(MAX_RETAINED_TODAY_TASKS).toSet()

    private fun showNewTaskDialog(dialog: NewTaskDialogUiModel?) {
        mutableNewTaskDialog.value = dialog
        savedStateHandle[IS_NEW_TASK_DIALOG_OPEN_KEY] = dialog != null
    }

    private fun readyNewTaskDialog() = NewTaskDialogUiModel(isSaving = false, hasSaveFailed = false)

    @AssistedFactory
    interface Factory {
        fun create(taskGroup: TaskGroup): TaskListViewModel
    }

    internal companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L

        /** Far below SQLite's 32,766 bound parameters on API 33+, and more than anyone completes in one visit. */
        const val MAX_RETAINED_TODAY_TASKS = 500
        const val IS_NEW_TASK_DIALOG_OPEN_KEY = "isNewTaskDialogOpen"
    }
}
