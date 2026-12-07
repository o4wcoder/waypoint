package com.fourthwardai.waypoint.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isInstanceOf
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.fourthwardai.waypoint.data.local.WaypointDatabase
import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.testing.MutableClock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RoomTaskListRepositoryTest {
    private val clock = MutableClock(Instant.parse("2026-11-29T09:00:00Z"))
    private lateinit var database: WaypointDatabase
    private lateinit var taskListRepository: RoomTaskListRepository
    private lateinit var taskRepository: RoomTaskRepository

    @Before
    fun createRepositories() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WaypointDatabase::class.java,
        ).allowMainThreadQueries().build()
        val testDispatcher = UnconfinedTestDispatcher()
        taskListRepository = RoomTaskListRepository(database.taskListDao(), clock, testDispatcher)
        taskRepository = RoomTaskRepository(database.taskDao(), clock, testDispatcher)
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `created list is trimmed, keeps its icon and is stamped with the current time`() = runTest {
        taskListRepository.createTaskList(name = "  Groceries ", icon = TaskListIcon.Shopping)

        val taskList = taskListRepository.observeTaskListSummaries().first().single().taskList
        assertThat(taskList.name).isEqualTo("Groceries")
        assertThat(taskList.icon).isEqualTo(TaskListIcon.Shopping)
        assertThat(taskList.createdAt).isEqualTo(clock.currentInstant)
    }

    @Test
    fun `blank list name is rejected`() = runTest {
        assertFailure { taskListRepository.createTaskList(name = " ") }.isInstanceOf(IllegalArgumentException::class)
    }

    @Test
    fun `list name longer than the limit is rejected`() = runTest {
        val tooLongName = "a".repeat(TaskList.MAX_NAME_LENGTH_CHARS + 1)

        assertFailure { taskListRepository.createTaskList(name = tooLongName) }
            .isInstanceOf(IllegalArgumentException::class)
    }

    @Test
    fun `list name at the limit is kept, ignoring surrounding spaces`() = runTest {
        val longestName = "a".repeat(TaskList.MAX_NAME_LENGTH_CHARS)

        taskListRepository.createTaskList(name = "  $longestName  ")

        assertThat(taskListRepository.observeTaskListSummaries().first().single().taskList.name).isEqualTo(longestName)
    }

    @Test
    fun `summaries count remaining tasks in each list`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        clock.advanceBy(Duration.ofMinutes(1))
        taskListRepository.createTaskList(name = "Reading")
        taskRepository.createTask(title = "Milk", listId = groceriesId)
        val eggsId = taskRepository.createTask(title = "Eggs", listId = groceriesId)
        taskRepository.setTaskCompleted(eggsId, isCompleted = true)

        val summaries = taskListRepository.observeTaskListSummaries().first()

        assertThat(summaries.map { it.taskList.name to it.remainingTaskCount })
            .containsExactly("Groceries" to 1, "Reading" to 0)
    }

    @Test
    fun `deleting a list removes it and its tasks, and reports whether it existed`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        taskRepository.createTask(title = "Milk", listId = groceriesId)
        taskRepository.createTask(title = "Call the plumber")

        assertThat(taskListRepository.deleteTaskList(groceriesId)).isTrue()
        assertThat(taskListRepository.deleteTaskList(groceriesId)).isFalse()

        assertThat(taskListRepository.observeTaskList(groceriesId).first()).isNull()
        assertThat(taskRepository.observeTasks().first().map { it.title }).containsExactly("Call the plumber")
    }

    @Test
    fun `observed list is mapped with its icon, and emits null for a missing id`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries", icon = TaskListIcon.Shopping)

        val taskList = taskListRepository.observeTaskList(groceriesId).first()

        assertThat(taskList?.name).isEqualTo("Groceries")
        assertThat(taskList?.icon).isEqualTo(TaskListIcon.Shopping)
        assertThat(taskListRepository.observeTaskList(groceriesId + 1).first()).isNull()
    }

    @Test
    fun `tasks in a list are only that list's, mapped to domain tasks`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        taskRepository.createTask(title = "Milk", listId = groceriesId)
        taskRepository.createTask(title = "Call the plumber")

        val tasks = taskRepository.observeTasksInList(groceriesId).first()

        assertThat(tasks.map { it.title to it.listId }).containsExactly("Milk" to groceriesId)
        assertThat(tasks.single().createdAt).isEqualTo(clock.currentInstant)
    }

    @Test
    fun `today's tasks use the clock's date`() = runTest {
        val today = LocalDate.of(2026, 11, 29)
        taskRepository.createTask(title = "Overdue", dueDate = today.minusDays(2))
        taskRepository.createTask(title = "Tomorrow", dueDate = today.plusDays(1))
        val inboxTaskId = taskRepository.createTask(title = "Call the plumber")

        assertThat(taskRepository.observeTodayTasks().first().map { it.title }).containsExactly("Overdue")
        assertThat(taskRepository.observeTodayTasks(alsoIncludedTaskIds = setOf(inboxTaskId)).first().map { it.title })
            .containsExactly("Overdue", "Call the plumber")
        assertThat(taskRepository.observeInboxTasks().first().map { it.title })
            .containsExactly("Overdue", "Tomorrow", "Call the plumber")
    }

    @Test
    fun `a list's tasks are ordered by completion then due date, and reorder when one is completed`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        val readingId = taskListRepository.createTaskList(name = "Reading")
        val milkId = taskRepository.createTask(
            title = "Milk",
            listId = groceriesId,
            dueDate = LocalDate.of(2026, 12, 1),
        )
        taskRepository.createTask(title = "Eggs", listId = groceriesId)
        taskRepository.createTask(title = "Bread", listId = groceriesId, dueDate = LocalDate.of(2026, 12, 3))
        taskRepository.createTask(title = "Chapter 4", listId = readingId)
        taskRepository.createTask(title = "Call the plumber")

        taskRepository.observeTasksInList(groceriesId).test {
            assertThat(awaitItem().map { it.title }).containsExactly("Milk", "Bread", "Eggs")

            taskRepository.setTaskCompleted(milkId, isCompleted = true)

            assertThat(awaitItem().map { it.title to it.isCompleted }).containsExactly(
                "Bread" to false,
                "Eggs" to false,
                "Milk" to true,
            )
        }
    }

    @Test
    fun `today count uses the clock's date and includes overdue tasks`() = runTest {
        val today = LocalDate.of(2026, 11, 29)
        taskRepository.createTask(title = "Overdue", dueDate = today.minusDays(2))
        taskRepository.createTask(title = "Today", dueDate = today)
        taskRepository.createTask(title = "Tomorrow", dueDate = today.plusDays(1))

        assertThat(taskRepository.observeRemainingTodayTaskCount().first()).isEqualTo(2)
    }

    @Test
    fun `tasks created without a list are in the inbox`() = runTest {
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")
        taskRepository.createTask(title = "Call the plumber")
        taskRepository.createTask(title = "Milk", listId = groceriesId)

        assertThat(taskRepository.observeRemainingInboxTaskCount().first()).isEqualTo(1)
        assertThat(taskRepository.observeRemainingTaskCount().first()).isEqualTo(2)
    }

    @Test
    fun `a list is found by name, ignoring case and surrounding spaces`() = runTest {
        taskListRepository.createTaskList(name = "Reading")
        val groceriesId = taskListRepository.createTaskList(name = "Groceries")

        assertThat(taskListRepository.findTaskListByName("  gROCERIES ")?.id).isEqualTo(groceriesId)
    }

    @Test
    fun `no list is found for a name that doesn't exist or is blank`() = runTest {
        taskListRepository.createTaskList(name = "Groceries")

        assertThat(taskListRepository.findTaskListByName("Grocery")).isNull()
        assertThat(taskListRepository.findTaskListByName(" ")).isNull()
    }

    @Test
    fun `the oldest list is found when several share a name`() = runTest {
        val oldestId = taskListRepository.createTaskList(name = "Groceries")
        clock.advanceBy(Duration.ofMinutes(1))
        taskListRepository.createTaskList(name = "groceries")

        assertThat(taskListRepository.findTaskListByName("Groceries")?.id).isEqualTo(oldestId)
    }
}
