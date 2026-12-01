package com.fourthwardai.waypoint.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.domain.TaskListRepository
import com.fourthwardai.waypoint.domain.TaskListSummary
import com.fourthwardai.waypoint.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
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

@HiltViewModel
class HomeViewModel @Inject constructor(
    taskRepository: TaskRepository,
    private val taskListRepository: TaskListRepository,
) : ViewModel() {
    /** Null until the first counts arrive from the database. */
    val uiModel: StateFlow<HomeUiModel?> = combine(
        taskListRepository.observeTaskListSummaries(),
        taskRepository.observeRemainingTaskCount(),
        taskRepository.observeRemainingInboxTaskCount(),
        taskRepository.observeRemainingTodayTaskCount(),
    ) { taskListSummaries, remainingTaskCount, inboxRemainingTaskCount, todayRemainingTaskCount ->
        HomeUiModel(
            listCount = INBOX_AND_TODAY_COUNT + taskListSummaries.size,
            remainingTaskCount = remainingTaskCount,
            inboxRemainingTaskCount = inboxRemainingTaskCount,
            todayRemainingTaskCount = todayRemainingTaskCount,
            taskLists = taskListSummaries.map { it.toRowUiModel() }.ifEmpty { null },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    private val mutableNewListDialog = MutableStateFlow<NewListDialogUiModel?>(null)

    /** Null while the New list dialog is closed. */
    val newListDialog: StateFlow<NewListDialogUiModel?> = mutableNewListDialog.asStateFlow()

    fun openNewListDialog() {
        mutableNewListDialog.value = NewListDialogUiModel(isSaving = false, hasSaveFailed = false)
    }

    /** Ignored while a save is running, so the save can't close or show its error on a dialog opened after it. */
    fun closeNewListDialog() {
        if (mutableNewListDialog.value?.isSaving == true) return
        mutableNewListDialog.value = null
    }

    /**
     * Saves the list and closes the dialog once it's stored. If saving fails, the dialog stays open so the user
     * can try again. New lists all get the checklist icon; picking one to suit the name is tracked in #46.
     * Ignored while a save is running, and for blank names or names longer than [TaskList.MAX_NAME_LENGTH_CHARS].
     */
    fun createTaskList(name: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty() || trimmedName.length > TaskList.MAX_NAME_LENGTH_CHARS) return
        if (mutableNewListDialog.value?.isSaving == true) return
        mutableNewListDialog.update { it?.copy(isSaving = true, hasSaveFailed = false) }
        viewModelScope.launch {
            try {
                taskListRepository.createTaskList(name = trimmedName, icon = TaskListIcon.Checklist)
                mutableNewListDialog.value = null
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Timber.e(exception, "Couldn't save a new list")
                mutableNewListDialog.update { it?.copy(isSaving = false, hasSaveFailed = true) }
            }
        }
    }

    private fun TaskListSummary.toRowUiModel() = TaskListRowUiModel(
        id = taskList.id,
        name = taskList.name,
        icon = taskList.icon,
        remainingTaskCount = remainingTaskCount,
    )

    private companion object {
        const val INBOX_AND_TODAY_COUNT = 2
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
