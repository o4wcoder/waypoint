package com.fourthwardai.waypoint.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fourthwardai.waypoint.domain.TaskListRepository
import com.fourthwardai.waypoint.domain.TaskListSummary
import com.fourthwardai.waypoint.domain.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ListsHomeViewModel @Inject constructor(taskRepository: TaskRepository, taskListRepository: TaskListRepository) :
    ViewModel() {
    /** Null until the first counts arrive from the database. */
    val uiModel: StateFlow<ListsHomeUiModel?> = combine(
        taskListRepository.observeTaskListSummaries(),
        taskRepository.observeRemainingTaskCount(),
        taskRepository.observeRemainingInboxTaskCount(),
        taskRepository.observeRemainingTodayTaskCount(),
    ) { taskListSummaries, remainingTaskCount, inboxRemainingTaskCount, todayRemainingTaskCount ->
        ListsHomeUiModel(
            listCount = BUILT_IN_LIST_COUNT + taskListSummaries.size,
            remainingTaskCount = remainingTaskCount,
            inboxRemainingTaskCount = inboxRemainingTaskCount,
            todayRemainingTaskCount = todayRemainingTaskCount,
            taskLists = taskListSummaries.map { it.toRowUiModel() }.ifEmpty { null },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue = null)

    private fun TaskListSummary.toRowUiModel() = TaskListRowUiModel(
        id = taskList.id,
        name = taskList.name,
        icon = taskList.icon,
        remainingTaskCount = remainingTaskCount,
    )

    private companion object {
        /** Inbox and Today. */
        const val BUILT_IN_LIST_COUNT = 2
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
