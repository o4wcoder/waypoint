package com.fourthwardai.waypoint.ui.home

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.testing.FakeTaskListRepository
import com.fourthwardai.waypoint.testing.FakeTaskRepository
import com.fourthwardai.waypoint.testing.MainDispatcherRule
import com.fourthwardai.waypoint.testing.MutableClock
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock(Instant.parse("2026-11-29T09:00:00Z"))
    private val taskRepository = FakeTaskRepository(clock)
    private val taskListRepository = FakeTaskListRepository(taskRepository, clock)

    @Test
    fun `counts inbox, today and each list's remaining tasks`() = runTest {
        val today = LocalDate.of(2026, 11, 29)
        val groceriesId = taskListRepository.createTaskList(name = "Groceries", icon = TaskListIcon.Shopping)
        taskRepository.createTask(title = "Call the plumber", dueDate = today)
        taskRepository.createTask(title = "Milk", listId = groceriesId, dueDate = today.minusDays(1))
        taskRepository.createTask(title = "Eggs", listId = groceriesId)
        val breadId = taskRepository.createTask(title = "Bread", listId = groceriesId)
        taskRepository.setTaskCompleted(breadId, isCompleted = true)

        val viewModel = HomeViewModel(taskRepository, taskListRepository)

        viewModel.uiModel.test {
            val uiModel = awaitItem() ?: awaitItem()
            assertThat(uiModel).isNotNull()
            assertThat(uiModel!!.listCount).isEqualTo(3)
            assertThat(uiModel.remainingTaskCount).isEqualTo(3)
            assertThat(uiModel.inboxRemainingTaskCount).isEqualTo(1)
            assertThat(uiModel.todayRemainingTaskCount).isEqualTo(2)
            assertThat(uiModel.taskLists).isNotNull().containsExactly(
                TaskListRowUiModel(
                    id = groceriesId,
                    name = "Groceries",
                    icon = TaskListIcon.Shopping,
                    remainingTaskCount = 2,
                ),
            )
        }
    }

    @Test
    fun `my lists are hidden when the user has no lists`() = runTest {
        taskRepository.createTask(title = "Call the plumber")

        val viewModel = HomeViewModel(taskRepository, taskListRepository)

        viewModel.uiModel.test {
            val uiModel = awaitItem() ?: awaitItem()
            assertThat(uiModel!!.listCount).isEqualTo(2)
            assertThat(uiModel.taskLists).isNull()
        }
    }

    @Test
    fun `a created list appears in my lists with the checklist icon`() = runTest {
        val viewModel = HomeViewModel(taskRepository, taskListRepository)

        viewModel.uiModel.test {
            val before = awaitItem() ?: awaitItem()
            assertThat(before!!.taskLists).isNull()

            viewModel.createTaskList("  Packing checklist ")

            val after = expectMostRecentItem()!!
            assertThat(after.listCount).isEqualTo(3)
            assertThat(after.taskLists).isNotNull().containsExactly(
                TaskListRowUiModel(
                    id = after.taskLists!!.single().id,
                    name = "Packing checklist",
                    icon = TaskListIcon.Checklist,
                    remainingTaskCount = 0,
                ),
            )
        }
    }

    @Test
    fun `a blank list name creates nothing`() = runTest {
        val viewModel = HomeViewModel(taskRepository, taskListRepository)

        viewModel.createTaskList("   ")

        taskListRepository.observeTaskListSummaries().test {
            assertThat(awaitItem()).isEmpty()
        }
    }

    @Test
    fun `a list name longer than the limit creates nothing`() = runTest {
        val viewModel = HomeViewModel(taskRepository, taskListRepository)

        viewModel.createTaskList("a".repeat(TaskList.MAX_NAME_LENGTH_CHARS + 1))

        taskListRepository.observeTaskListSummaries().test {
            assertThat(awaitItem()).isEmpty()
        }
    }

    @Test
    fun `opening the new list dialog shows it and closing hides it`() = runTest {
        val viewModel = HomeViewModel(taskRepository, taskListRepository)

        viewModel.openNewListDialog()
        assertThat(viewModel.newListDialog.value)
            .isEqualTo(NewListDialogUiModel(isSaving = false, hasSaveFailed = false))

        viewModel.closeNewListDialog()
        assertThat(viewModel.newListDialog.value).isNull()
    }

    @Test
    fun `the new list dialog closes once the list is saved`() = runTest {
        val viewModel = HomeViewModel(taskRepository, taskListRepository)
        viewModel.openNewListDialog()

        viewModel.createTaskList("Packing checklist")

        assertThat(viewModel.newListDialog.value).isNull()
        taskListRepository.observeTaskListSummaries().test {
            assertThat(awaitItem().map { it.taskList.name }).containsExactly("Packing checklist")
        }
    }

    @Test
    fun `a failed save keeps the dialog open with an error`() = runTest {
        taskListRepository.shouldFailToCreateTaskList = true
        val viewModel = HomeViewModel(taskRepository, taskListRepository)
        viewModel.openNewListDialog()

        viewModel.createTaskList("Packing checklist")

        assertThat(viewModel.newListDialog.value)
            .isEqualTo(NewListDialogUiModel(isSaving = false, hasSaveFailed = true))
        taskListRepository.observeTaskListSummaries().test {
            assertThat(awaitItem()).isEmpty()
        }
    }

    @Test
    fun `retrying after a failed save stores the list and closes the dialog`() = runTest {
        taskListRepository.shouldFailToCreateTaskList = true
        val viewModel = HomeViewModel(taskRepository, taskListRepository)
        viewModel.openNewListDialog()
        viewModel.createTaskList("Packing checklist")

        taskListRepository.shouldFailToCreateTaskList = false
        viewModel.createTaskList("Packing checklist")

        assertThat(viewModel.newListDialog.value).isNull()
        taskListRepository.observeTaskListSummaries().test {
            assertThat(awaitItem().map { it.taskList.name }).containsExactly("Packing checklist")
        }
    }

    @Test
    fun `the dialog can't be closed while a save is running`() = runTest {
        val taskListCreationGate = CompletableDeferred<Unit>()
        taskListRepository.taskListCreationGate = taskListCreationGate
        val viewModel = HomeViewModel(taskRepository, taskListRepository)
        viewModel.openNewListDialog()
        viewModel.createTaskList("Packing checklist")

        viewModel.closeNewListDialog()
        assertThat(viewModel.newListDialog.value)
            .isEqualTo(NewListDialogUiModel(isSaving = true, hasSaveFailed = false))

        taskListCreationGate.complete(Unit)
        assertThat(viewModel.newListDialog.value).isNull()
    }

    @Test
    fun `completing a task lowers the counts`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val milkId = taskRepository.createTask(title = "Milk", listId = groceriesId)
        val viewModel = HomeViewModel(taskRepository, taskListRepository)

        viewModel.uiModel.test {
            val before = awaitItem() ?: awaitItem()
            assertThat(before!!.taskLists!!.single().remainingTaskCount).isEqualTo(1)

            taskRepository.setTaskCompleted(milkId, isCompleted = true)

            val after = expectMostRecentItem()!!
            assertThat(after.remainingTaskCount).isEqualTo(0)
            assertThat(after.taskLists!!.single().remainingTaskCount).isEqualTo(0)
        }
    }
}
