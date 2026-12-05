package com.fourthwardai.waypoint.ui.tasklist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourthwardai.waypoint.domain.Task
import com.fourthwardai.waypoint.domain.TaskListRepository
import com.fourthwardai.waypoint.domain.TaskRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber

@HiltViewModel(assistedFactory = TaskListViewModel.Factory::class)
class TaskListViewModel @AssistedInject constructor(
    @Assisted private val taskListId: Long,
    private val taskRepository: TaskRepository,
    taskListRepository: TaskListRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val uiState: StateFlow<TaskListUiState> = combine(
        taskListRepository.observeTaskList(taskListId),
        taskRepository.observeTasksInList(taskListId),
    ) { taskList, tasks ->
        if (taskList == null) {
            TaskListUiState.TaskListMissing
        } else {
            TaskListUiState.Loaded(
                TaskListUiModel(
                    listName = taskList.name,
                    tasks = tasks.map { it.toRowUiModel() }.ifEmpty { null },
                ),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TaskListUiState.Loading)

    /**
     * Reopened after process death if it was open, so the dialog's saveable draft has somewhere to restore into.
     * A save that was running when the process died is lost, so the dialog comes back ready to save again.
     */
    private val mutableNewTaskDialog = MutableStateFlow(
        if (savedStateHandle.get<Boolean>(IS_NEW_TASK_DIALOG_OPEN_KEY) == true) readyNewTaskDialog() else null,
    )

    /** Null while the New task dialog is closed. */
    val newTaskDialog: StateFlow<NewTaskDialogUiModel?> = mutableNewTaskDialog.asStateFlow()

    fun setTaskCompleted(taskId: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            try {
                taskRepository.setTaskCompleted(taskId, isCompleted)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Couldn't change whether a task is completed")
            }
        }
    }

    fun openNewTaskDialog() {
        setNewTaskDialogState(readyNewTaskDialog())
    }

    /** Ignored while a save is running, so the save can't close or show its error on a dialog opened after it. */
    fun closeNewTaskDialog() {
        if (mutableNewTaskDialog.value?.isSaving == true) return
        setNewTaskDialogState(null)
    }

    /**
     * Saves the task in this list and closes the dialog once it's stored. If saving fails, the dialog stays open so
     * the user can try again. Ignored while a save is running, and for blank titles.
     */
    fun createTask(title: String) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        if (mutableNewTaskDialog.value?.isSaving == true) return
        setNewTaskDialogState(mutableNewTaskDialog.value?.copy(isSaving = true, hasSaveFailed = false))
        viewModelScope.launch {
            try {
                taskRepository.createTask(title = trimmedTitle, listId = taskListId)
                setNewTaskDialogState(null)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Couldn't save a new task")
                setNewTaskDialogState(mutableNewTaskDialog.value?.copy(isSaving = false, hasSaveFailed = true))
            }
        }
    }

    /**
     * Also records whether the dialog should reopen after process death. A dialog that's saving is recorded as closed:
     * the insert may commit before the process dies, and reopening the draft could then add the task twice.
     */
    private fun setNewTaskDialogState(dialog: NewTaskDialogUiModel?) {
        mutableNewTaskDialog.value = dialog
        savedStateHandle[IS_NEW_TASK_DIALOG_OPEN_KEY] = dialog != null && !dialog.isSaving
    }

    private fun readyNewTaskDialog() = NewTaskDialogUiModel(isSaving = false, hasSaveFailed = false)

    private fun Task.toRowUiModel() = TaskRowUiModel(id = id, title = title, isCompleted = isCompleted)

    @AssistedFactory
    interface Factory {
        fun create(taskListId: Long): TaskListViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val IS_NEW_TASK_DIALOG_OPEN_KEY = "isNewTaskDialogOpen"
    }
}
