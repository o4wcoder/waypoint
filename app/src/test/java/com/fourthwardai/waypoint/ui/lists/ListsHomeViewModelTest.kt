package com.fourthwardai.waypoint.ui.lists

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.testing.FakeTaskListRepository
import com.fourthwardai.waypoint.testing.FakeTaskRepository
import com.fourthwardai.waypoint.testing.MainDispatcherRule
import com.fourthwardai.waypoint.testing.MutableClock
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class ListsHomeViewModelTest {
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

        val viewModel = ListsHomeViewModel(taskRepository, taskListRepository)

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

        val viewModel = ListsHomeViewModel(taskRepository, taskListRepository)

        viewModel.uiModel.test {
            val uiModel = awaitItem() ?: awaitItem()
            assertThat(uiModel!!.listCount).isEqualTo(2)
            assertThat(uiModel.taskLists).isNull()
        }
    }

    @Test
    fun `completing a task lowers the counts`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val milkId = taskRepository.createTask(title = "Milk", listId = groceriesId)
        val viewModel = ListsHomeViewModel(taskRepository, taskListRepository)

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
