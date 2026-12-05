package com.fourthwardai.waypoint.ui.tasklist

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.fourthwardai.waypoint.R
import com.fourthwardai.waypoint.testing.FakeTaskListRepository
import com.fourthwardai.waypoint.testing.FakeTaskRepository
import com.fourthwardai.waypoint.testing.MainDispatcherRule
import com.fourthwardai.waypoint.testing.MutableClock
import com.fourthwardai.waypoint.ui.UiText
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class TaskListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock(Instant.parse("2026-12-04T09:00:00Z"))
    private val taskRepository = FakeTaskRepository(clock)
    private val taskListRepository = FakeTaskListRepository(taskRepository, clock)
    private val savedStateHandle = SavedStateHandle()

    @Test
    fun `shows the list's name and only its tasks, with completed tasks last`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val readingId = taskListRepository.createTaskList(name = "Reading")
        val breadId = taskRepository.createTask(title = "Bread", listId = groceriesId)
        val milkId = taskRepository.createTask(title = "Milk", listId = groceriesId)
        taskRepository.createTask(title = "Chapter 4", listId = readingId)
        taskRepository.createTask(title = "Call the plumber")
        taskRepository.setTaskCompleted(breadId, isCompleted = true)

        val viewModel = newViewModel(groceriesId)

        viewModel.uiState.test {
            assertThat(awaitLoadedUiModel()).isEqualTo(
                TaskListUiModel(
                    title = UiText.UserText("Groceries"),
                    tasks = listOf(
                        TaskRowUiModel(id = milkId, title = "Milk", isCompleted = false),
                        TaskRowUiModel(id = breadId, title = "Bread", isCompleted = true),
                    ),
                    emptyTasksMessage = null,
                ),
            )
        }
    }

    @Test
    fun `a list without tasks shows the empty message`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")

        val viewModel = newViewModel(groceriesId)

        viewModel.uiState.test {
            val uiModel = awaitLoadedUiModel()
            assertThat(uiModel.tasks).isEmpty()
            assertThat(uiModel.emptyTasksMessage).isEqualTo(UiText.StringResource(R.string.task_list_no_tasks))
        }
    }

    @Test
    fun `inbox shows tasks without a list, titled Inbox`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val plumberId = taskRepository.createTask(title = "Call the plumber")
        taskRepository.createTask(title = "Milk", listId = groceriesId)

        val viewModel = newViewModel(TaskGroup.Inbox)

        viewModel.uiState.test {
            assertThat(awaitLoadedUiModel()).isEqualTo(
                TaskListUiModel(
                    title = UiText.StringResource(R.string.task_list_inbox),
                    tasks = listOf(TaskRowUiModel(id = plumberId, title = "Call the plumber", isCompleted = false)),
                    emptyTasksMessage = null,
                ),
            )
        }
    }

    @Test
    fun `today shows remaining tasks due today or overdue from any list, titled Today`() = runTest {
        val today = LocalDate.of(2026, 12, 4)
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val milkId = taskRepository.createTask(title = "Milk", listId = groceriesId, dueDate = today.minusDays(1))
        val plumberId = taskRepository.createTask(title = "Call the plumber", dueDate = today)
        taskRepository.createTask(title = "Tomorrow", dueDate = today.plusDays(1))
        taskRepository.createTask(title = "Undated")
        val completedEarlierTaskId = taskRepository.createTask(title = "Done already", dueDate = today)
        taskRepository.setTaskCompleted(completedEarlierTaskId, isCompleted = true)

        val viewModel = newViewModel(TaskGroup.Today)

        viewModel.uiState.test {
            val uiModel = awaitLoadedUiModel()
            assertThat(uiModel.title).isEqualTo(UiText.StringResource(R.string.task_list_today))
            assertThat(uiModel.tasks.map { it.id }).containsExactly(milkId, plumberId)
        }
    }

    @Test
    fun `a task completed on Today stays, completed, until the next visit`() = runTest {
        val plumberId = taskRepository.createTask(title = "Call the plumber", dueDate = LocalDate.of(2026, 12, 4))
        val viewModel = newViewModel(TaskGroup.Today)

        viewModel.uiState.test {
            awaitLoadedUiModel()

            viewModel.setTaskCompleted(plumberId, isCompleted = true)

            assertThat(expectMostRecentItem()).isEqualTo(
                TaskListUiState.Loaded(
                    TaskListUiModel(
                        title = UiText.StringResource(R.string.task_list_today),
                        tasks = listOf(TaskRowUiModel(id = plumberId, title = "Call the plumber", isCompleted = true)),
                        emptyTasksMessage = null,
                    ),
                ),
            )
        }

        val nextVisit = newViewModel(TaskGroup.Today)
        nextVisit.uiState.test {
            val uiModel = awaitLoadedUiModel()
            assertThat(uiModel.tasks).isEmpty()
            assertThat(uiModel.emptyTasksMessage).isEqualTo(UiText.StringResource(R.string.task_list_nothing_due_today))
        }
    }

    @Test
    fun `a completion that fails to save doesn't keep the task on Today when it's completed elsewhere`() = runTest {
        val plumberId = taskRepository.createTask(title = "Call the plumber", dueDate = LocalDate.of(2026, 12, 4))
        val viewModel = newViewModel(TaskGroup.Today)

        viewModel.uiState.test {
            awaitLoadedUiModel()
            taskRepository.shouldFailToSetTaskCompleted = true
            viewModel.setTaskCompleted(plumberId, isCompleted = true)

            taskRepository.shouldFailToSetTaskCompleted = false
            taskRepository.setTaskCompleted(plumberId, isCompleted = true)

            val uiModel = (expectMostRecentItem() as TaskListUiState.Loaded).uiModel
            assertThat(uiModel.tasks).isEmpty()
        }
    }

    @Test
    fun `a task that was kept on Today stays kept when a later change to it fails`() = runTest {
        val plumberId = taskRepository.createTask(title = "Call the plumber", dueDate = LocalDate.of(2026, 12, 4))
        val viewModel = newViewModel(TaskGroup.Today)

        viewModel.uiState.test {
            awaitLoadedUiModel()
            viewModel.setTaskCompleted(plumberId, isCompleted = true)
            taskRepository.shouldFailToSetTaskCompleted = true

            viewModel.setTaskCompleted(plumberId, isCompleted = true)

            val uiModel = (expectMostRecentItem() as TaskListUiState.Loaded).uiModel
            assertThat(uiModel.tasks.map { it.id to it.isCompleted }).containsExactly(plumberId to true)
        }
    }

    @Test
    fun `Today keeps only the most recently completed tasks past the cap`() = runTest {
        val today = LocalDate.of(2026, 12, 4)
        val taskIds = (0..TaskListViewModel.MAX_RETAINED_TODAY_TASKS).map {
            taskRepository.createTask(title = "Task $it", dueDate = today)
        }
        val viewModel = newViewModel(TaskGroup.Today)

        viewModel.uiState.test {
            awaitLoadedUiModel()
            taskIds.forEach { viewModel.setTaskCompleted(it, isCompleted = true) }

            val shownTaskIds = (expectMostRecentItem() as TaskListUiState.Loaded).uiModel.tasks.map { it.id }
            assertThat(shownTaskIds.size).isEqualTo(TaskListViewModel.MAX_RETAINED_TODAY_TASKS)
            assertThat(shownTaskIds.contains(taskIds.first())).isFalse()
            assertThat(shownTaskIds.contains(taskIds.last())).isTrue()
        }
    }

    @Test
    fun `a task added from inbox has no list and no due date`() = runTest {
        val viewModel = newViewModel(TaskGroup.Inbox)

        viewModel.createTask("Call the plumber")

        val task = taskRepository.currentTasks.single()
        assertThat(task.listId).isNull()
        assertThat(task.dueDate).isNull()
    }

    @Test
    fun `a task added from today has no list and is due today`() = runTest {
        val viewModel = newViewModel(TaskGroup.Today)

        viewModel.createTask("Call the plumber")

        val task = taskRepository.currentTasks.single()
        assertThat(task.listId).isNull()
        assertThat(task.dueDate).isEqualTo(LocalDate.of(2026, 12, 4))
    }

    @Test
    fun `a deleted list reports that the screen should close`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val viewModel = newViewModel(groceriesId)

        viewModel.uiState.test {
            awaitLoadedUiModel()

            taskListRepository.deleteTaskList(groceriesId)

            assertThat(expectMostRecentItem()).isEqualTo(TaskListUiState.TaskListMissing)
        }
    }

    @Test
    fun `marking a task completed and then not completed stores both`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val milkId = taskRepository.createTask(title = "Milk", listId = groceriesId)
        val viewModel = newViewModel(groceriesId)

        viewModel.setTaskCompleted(milkId, isCompleted = true)
        assertThat(taskRepository.currentTasks.single().isCompleted).isTrue()

        viewModel.setTaskCompleted(milkId, isCompleted = false)
        assertThat(taskRepository.currentTasks.single().isCompleted).isFalse()
    }

    @Test
    fun `a failed completion change leaves the task as it was`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val milkId = taskRepository.createTask(title = "Milk", listId = groceriesId)
        taskRepository.shouldFailToSetTaskCompleted = true
        val viewModel = newViewModel(groceriesId)

        viewModel.setTaskCompleted(milkId, isCompleted = true)

        assertThat(taskRepository.currentTasks.single().isCompleted).isFalse()
    }

    @Test
    fun `opening the new task dialog shows it and closing hides it`() = runTest {
        val viewModel = newViewModel(taskListRepository.createTaskList(name = "Groceries"))

        viewModel.openNewTaskDialog()
        assertThat(viewModel.newTaskDialog.value)
            .isEqualTo(NewTaskDialogUiModel(isSaving = false, hasSaveFailed = false))

        viewModel.closeNewTaskDialog()
        assertThat(viewModel.newTaskDialog.value).isNull()
    }

    @Test
    fun `a created task is trimmed, stored in this list and closes the dialog`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val viewModel = newViewModel(groceriesId)
        viewModel.openNewTaskDialog()

        viewModel.createTask("  Oat milk ")

        assertThat(viewModel.newTaskDialog.value).isNull()
        assertThat(taskRepository.currentTasks.map { it.title to it.listId }).containsExactly("Oat milk" to groceriesId)
    }

    @Test
    fun `a blank task title creates nothing`() = runTest {
        val viewModel = newViewModel(taskListRepository.createTaskList(name = "Groceries"))
        viewModel.openNewTaskDialog()

        viewModel.createTask("   ")

        assertThat(taskRepository.currentTasks).isEmpty()
        assertThat(viewModel.newTaskDialog.value)
            .isEqualTo(NewTaskDialogUiModel(isSaving = false, hasSaveFailed = false))
    }

    @Test
    fun `a failed save keeps the dialog open with an error, and retrying stores the task`() = runTest {
        val viewModel = newViewModel(taskListRepository.createTaskList(name = "Groceries"))
        viewModel.openNewTaskDialog()
        taskRepository.shouldFailToCreateTask = true

        viewModel.createTask("Oat milk")

        assertThat(viewModel.newTaskDialog.value)
            .isEqualTo(NewTaskDialogUiModel(isSaving = false, hasSaveFailed = true))
        assertThat(taskRepository.currentTasks).isEmpty()

        taskRepository.shouldFailToCreateTask = false
        viewModel.createTask("Oat milk")

        assertThat(viewModel.newTaskDialog.value).isNull()
        assertThat(taskRepository.currentTasks.map { it.title }).containsExactly("Oat milk")
    }

    @Test
    fun `the dialog can't be closed or submitted again while a save is running`() = runTest {
        val taskCreationGate = CompletableDeferred<Unit>()
        taskRepository.taskCreationGate = taskCreationGate
        val viewModel = newViewModel(taskListRepository.createTaskList(name = "Groceries"))
        viewModel.openNewTaskDialog()
        viewModel.createTask("Oat milk")

        viewModel.closeNewTaskDialog()
        viewModel.createTask("Oat milk")
        assertThat(viewModel.newTaskDialog.value)
            .isEqualTo(NewTaskDialogUiModel(isSaving = true, hasSaveFailed = false))

        taskCreationGate.complete(Unit)
        assertThat(viewModel.newTaskDialog.value).isNull()
        assertThat(taskRepository.currentTasks.map { it.title }).containsExactly("Oat milk")
    }

    @Test
    fun `an open new task dialog is reopened after process death, and a closed one stays closed`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        newViewModel(groceriesId).openNewTaskDialog()

        val restoredViewModel = newViewModel(groceriesId)
        assertThat(restoredViewModel.newTaskDialog.value)
            .isEqualTo(NewTaskDialogUiModel(isSaving = false, hasSaveFailed = false))

        restoredViewModel.closeNewTaskDialog()
        assertThat(newViewModel(groceriesId).newTaskDialog.value).isNull()
    }

    @Test
    fun `a saved task leaves the dialog closed after process death`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val viewModel = newViewModel(groceriesId)
        viewModel.openNewTaskDialog()

        viewModel.createTask("Oat milk")

        assertThat(newViewModel(groceriesId).newTaskDialog.value).isNull()
    }

    @Test
    fun `a dialog whose save was running comes back closed, so the task can't be added twice`() = runTest {
        val taskCreationGate = CompletableDeferred<Unit>()
        taskRepository.taskCreationGate = taskCreationGate
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val viewModel = newViewModel(groceriesId)
        viewModel.openNewTaskDialog()

        viewModel.createTask("Oat milk")

        assertThat(newViewModel(groceriesId).newTaskDialog.value).isNull()
        taskCreationGate.complete(Unit)
    }

    @Test
    fun `a failed save reopens the dialog after process death`() = runTest {
        taskRepository.shouldFailToCreateTask = true
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val viewModel = newViewModel(groceriesId)
        viewModel.openNewTaskDialog()

        viewModel.createTask("Oat milk")

        assertThat(newViewModel(groceriesId).newTaskDialog.value)
            .isEqualTo(NewTaskDialogUiModel(isSaving = false, hasSaveFailed = false))
    }

    private fun newViewModel(taskListId: Long) = newViewModel(TaskGroup.UserList(taskListId))

    private fun newViewModel(taskGroup: TaskGroup) =
        TaskListViewModel(taskGroup, taskRepository, taskListRepository, clock, savedStateHandle)

    private suspend fun ReceiveTurbine<TaskListUiState>.awaitLoadedUiModel(): TaskListUiModel {
        var uiState = awaitItem()
        while (uiState == TaskListUiState.Loading) uiState = awaitItem()
        assertThat(uiState).isInstanceOf<TaskListUiState.Loaded>()
        return (uiState as TaskListUiState.Loaded).uiModel
    }
}
