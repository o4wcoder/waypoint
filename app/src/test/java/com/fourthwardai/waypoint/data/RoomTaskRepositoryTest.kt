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
import com.fourthwardai.waypoint.domain.Task
import com.fourthwardai.waypoint.testing.MutableClock
import java.time.Duration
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
class RoomTaskRepositoryTest {
    private val clock = MutableClock()
    private lateinit var database: WaypointDatabase
    private lateinit var repository: RoomTaskRepository

    @Before
    fun createRepository() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WaypointDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = RoomTaskRepository(database.taskDao(), clock, UnconfinedTestDispatcher())
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `created task is open, trimmed and stamped with the current time`() = runTest {
        val dueDate = LocalDate.of(2026, 3, 1)

        val taskId = repository.createTask(title = "  File taxes ", notes = "  ", dueDate = dueDate)

        val task = repository.observeTask(taskId).first()!!
        assertThat(task.title).isEqualTo("File taxes")
        assertThat(task.notes).isNull()
        assertThat(task.isCompleted).isFalse()
        assertThat(task.dueDate).isEqualTo(dueDate)
        assertThat(task.createdAt).isEqualTo(clock.currentInstant)
        assertThat(task.updatedAt).isEqualTo(clock.currentInstant)
    }

    @Test
    fun `blank title is rejected`() = runTest {
        assertFailure { repository.createTask(title = "   ") }.isInstanceOf(IllegalArgumentException::class)
    }

    @Test
    fun `title at the limit is kept, ignoring surrounding spaces`() = runTest {
        val longestTitle = "a".repeat(Task.MAX_TITLE_LENGTH_CHARS)

        val taskId = repository.createTask(title = "  $longestTitle ")

        assertThat(repository.observeTask(taskId).first()!!.title).isEqualTo(longestTitle)
    }

    @Test
    fun `title longer than the limit is rejected`() = runTest {
        val tooLongTitle = "a".repeat(Task.MAX_TITLE_LENGTH_CHARS + 1)

        assertFailure { repository.createTask(title = tooLongTitle) }.isInstanceOf(IllegalArgumentException::class)
    }

    @Test
    fun `notes longer than the limit are rejected`() = runTest {
        val tooLongNotes = "a".repeat(Task.MAX_NOTES_LENGTH_CHARS + 1)

        assertFailure { repository.createTask(title = "Plan the trip", notes = tooLongNotes) }
            .isInstanceOf(IllegalArgumentException::class)
    }

    @Test
    fun `saving a title longer than the limit is rejected and keeps the stored title`() = runTest {
        val taskId = repository.createTask(title = "Draft")
        val createdTask = repository.observeTask(taskId).first()!!

        assertFailure {
            repository.saveTaskChanges(createdTask.copy(title = "a".repeat(Task.MAX_TITLE_LENGTH_CHARS + 1)))
        }
            .isInstanceOf(IllegalArgumentException::class)
        assertThat(repository.observeTask(taskId).first()!!.title).isEqualTo("Draft")
    }

    @Test
    fun `completing a task moves it after open tasks and stamps the update time`() = runTest {
        val groceriesId = repository.createTask(title = "Groceries")
        repository.createTask(title = "Laundry")
        clock.advanceBy(Duration.ofMinutes(5))

        repository.observeTasks().test {
            assertThat(awaitItem().map { it.title }).containsExactly("Groceries", "Laundry")

            assertThat(repository.setTaskCompleted(groceriesId, isCompleted = true)).isTrue()

            val tasks = awaitItem()
            assertThat(tasks.map { it.title }).containsExactly("Laundry", "Groceries")
            assertThat(tasks.last().updatedAt).isEqualTo(clock.currentInstant)
        }
    }

    @Test
    fun `saved changes keep the creation time and refresh the update time`() = runTest {
        val taskId = repository.createTask(title = "Draft")
        val createdTask = repository.observeTask(taskId).first()!!
        clock.advanceBy(Duration.ofHours(1))

        val isSaved = repository.saveTaskChanges(createdTask.copy(title = " Final ", notes = "Before Friday"))

        val savedTask = repository.observeTask(taskId).first()!!
        assertThat(isSaved).isTrue()
        assertThat(savedTask.title).isEqualTo("Final")
        assertThat(savedTask.notes).isEqualTo("Before Friday")
        assertThat(savedTask.createdAt).isEqualTo(createdTask.createdAt)
        assertThat(savedTask.updatedAt).isEqualTo(clock.currentInstant)
    }

    @Test
    fun `changes to a missing task report false`() = runTest {
        assertThat(repository.setTaskCompleted(taskId = 42, isCompleted = true)).isFalse()
        assertThat(repository.deleteTask(taskId = 42)).isFalse()
    }

    @Test
    fun `deleting completed tasks returns how many were removed`() = runTest {
        val completedEarlierTaskId = repository.createTask(title = "Done")
        repository.createTask(title = "Open")
        repository.setTaskCompleted(completedEarlierTaskId, isCompleted = true)

        assertThat(repository.deleteCompletedTasks()).isEqualTo(1)
        assertThat(repository.observeTasks().first().map { it.title }).containsExactly("Open")
    }
}
