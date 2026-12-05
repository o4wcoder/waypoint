package com.fourthwardai.waypoint.ui.listdetails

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
import com.fourthwardai.waypoint.testing.FakeTaskListRepository
import com.fourthwardai.waypoint.testing.FakeTaskRepository
import com.fourthwardai.waypoint.testing.MainDispatcherRule
import com.fourthwardai.waypoint.testing.MutableClock
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class ListDetailsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock(Instant.parse("2026-12-04T09:00:00Z"))
    private val taskRepository = FakeTaskRepository(clock)
    private val taskListRepository = FakeTaskListRepository(taskRepository, clock)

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
                ListDetailsUiModel(
                    listName = "Groceries",
                    tasks = listOf(
                        TaskRowUiModel(id = milkId, title = "Milk", isCompleted = false),
                        TaskRowUiModel(id = breadId, title = "Bread", isCompleted = true),
                    ),
                ),
            )
        }
    }

    @Test
    fun `a list without tasks has no task rows`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")

        val viewModel = newViewModel(groceriesId)

        viewModel.uiState.test {
            assertThat(awaitLoadedUiModel().tasks).isNull()
        }
    }

    @Test
    fun `a deleted list reports that the screen should close`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val viewModel = newViewModel(groceriesId)

        viewModel.uiState.test {
            awaitLoadedUiModel()

            taskListRepository.deleteTaskList(groceriesId)

            assertThat(expectMostRecentItem()).isEqualTo(ListDetailsUiState.TaskListDeleted)
        }
    }

    @Test
    fun `checking a task marks it completed and unchecking marks it not completed`() = runTest {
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

    private fun newViewModel(taskListId: Long) = ListDetailsViewModel(taskListId, taskRepository, taskListRepository)

    private suspend fun ReceiveTurbine<ListDetailsUiState>.awaitLoadedUiModel(): ListDetailsUiModel {
        var uiState = awaitItem()
        while (uiState == ListDetailsUiState.Loading) uiState = awaitItem()
        assertThat(uiState).isInstanceOf<ListDetailsUiState.Loaded>()
        return (uiState as ListDetailsUiState.Loaded).uiModel
    }
}
