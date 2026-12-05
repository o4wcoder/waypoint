package com.fourthwardai.waypoint.ui.listdetails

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

@HiltViewModel(assistedFactory = ListDetailsViewModel.Factory::class)
class ListDetailsViewModel @AssistedInject constructor(
    @Assisted private val taskListId: Long,
    private val taskRepository: TaskRepository,
    taskListRepository: TaskListRepository,
) : ViewModel() {
    val uiState: StateFlow<ListDetailsUiState> = combine(
        taskListRepository.observeTaskList(taskListId),
        taskRepository.observeTasksInList(taskListId),
    ) { taskList, tasks ->
        if (taskList == null) {
            ListDetailsUiState.TaskListDeleted
        } else {
            ListDetailsUiState.Loaded(
                ListDetailsUiModel(
                    listName = taskList.name,
                    tasks = tasks.map { it.toRowUiModel() }.ifEmpty { null },
                ),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ListDetailsUiState.Loading)

    private val mutableNewTaskDialog = MutableStateFlow<NewTaskDialogUiModel?>(null)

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
        mutableNewTaskDialog.value = NewTaskDialogUiModel(isSaving = false, hasSaveFailed = false)
    }

    /** Ignored while a save is running, so the save can't close or show its error on a dialog opened after it. */
    fun closeNewTaskDialog() {
        if (mutableNewTaskDialog.value?.isSaving == true) return
        mutableNewTaskDialog.value = null
    }

    /**
     * Saves the task in this list and closes the dialog once it's stored. If saving fails, the dialog stays open so
     * the user can try again. Ignored while a save is running, and for blank titles.
     */
    fun createTask(title: String) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return
        if (mutableNewTaskDialog.value?.isSaving == true) return
        mutableNewTaskDialog.update { it?.copy(isSaving = true, hasSaveFailed = false) }
        viewModelScope.launch {
            try {
                taskRepository.createTask(title = trimmedTitle, listId = taskListId)
                mutableNewTaskDialog.value = null
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Couldn't save a new task")
                mutableNewTaskDialog.update { it?.copy(isSaving = false, hasSaveFailed = true) }
            }
        }
    }

    private fun Task.toRowUiModel() = TaskRowUiModel(id = id, title = title, isCompleted = isCompleted)

    @AssistedFactory
    interface Factory {
        fun create(taskListId: Long): ListDetailsViewModel
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
