package com.fourthwardai.waypoint.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import assertk.assertions.isTrue
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskDaoTest {
    private lateinit var database: WaypointDatabase
    private lateinit var taskDao: TaskDao

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WaypointDatabase::class.java,
        ).allowMainThreadQueries().build()
        taskDao = database.taskDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `inserted task is returned with its generated id and due date`() = runTest {
        val dueDate = LocalDate.of(2026, 12, 24)
        val taskId = taskDao.insertTask(newTask(title = "Buy gifts", dueDate = dueDate))

        taskDao.observeTask(taskId).test {
            val task = awaitItem()!!
            assertThat(task.id).isEqualTo(taskId)
            assertThat(task.title).isEqualTo("Buy gifts")
            assertThat(task.dueDate).isEqualTo(dueDate)
        }
    }

    @Test
    fun `tasks are ordered open first, then by due date with undated last, then by creation`() = runTest {
        taskDao.insertTask(newTask(title = "Completed", isCompleted = true, createdAtMillis = 1))
        taskDao.insertTask(newTask(title = "No due date", createdAtMillis = 2))
        taskDao.insertTask(newTask(title = "Due later", dueDate = LocalDate.of(2026, 12, 31), createdAtMillis = 3))
        taskDao.insertTask(newTask(title = "Due soon", dueDate = LocalDate.of(2026, 12, 1), createdAtMillis = 4))
        taskDao.insertTask(newTask(title = "No due date, newer", createdAtMillis = 5))

        taskDao.observeTasks().test {
            assertThat(awaitItem().map { it.title }).containsExactly(
                "Due soon",
                "Due later",
                "No due date",
                "No due date, newer",
                "Completed",
            )
        }
    }

    @Test
    fun `setting a task completed changes only completion and updated time`() = runTest {
        val taskId = taskDao.insertTask(newTask(title = "Call the dentist", updatedAtMillis = 10))

        taskDao.setTaskCompleted(taskId, isCompleted = true, updatedAtMillis = 20)

        taskDao.observeTask(taskId).test {
            val task = awaitItem()!!
            assertThat(task.isCompleted).isTrue()
            assertThat(task.updatedAtMillis).isEqualTo(20)
            assertThat(task.title).isEqualTo("Call the dentist")
        }
    }

    @Test
    fun `saved changes replace the stored task`() = runTest {
        val taskId = taskDao.insertTask(newTask(title = "Draft"))

        taskDao.saveTaskChanges(newTask(title = "Final", notes = "Send by Friday").copy(id = taskId))

        taskDao.observeTask(taskId).test {
            val task = awaitItem()!!
            assertThat(task.title).isEqualTo("Final")
            assertThat(task.notes).isEqualTo("Send by Friday")
        }
    }

    @Test
    fun `observed task emits null after it is deleted`() = runTest {
        val taskId = taskDao.insertTask(newTask(title = "Temporary"))

        taskDao.observeTask(taskId).test {
            awaitItem()
            taskDao.deleteTask(taskId)
            assertThat(awaitItem()).isNull()
        }
    }

    @Test
    fun `deleting completed tasks keeps open ones`() = runTest {
        taskDao.insertTask(newTask(title = "Open"))
        taskDao.insertTask(newTask(title = "Done", isCompleted = true))

        val deletedCount = taskDao.deleteCompletedTasks()

        assertThat(deletedCount).isEqualTo(1)
        taskDao.observeTasks().test {
            assertThat(awaitItem().map { it.title }).containsExactly("Open")
        }
    }

    private fun newTask(
        title: String,
        notes: String? = null,
        isCompleted: Boolean = false,
        dueDate: LocalDate? = null,
        createdAtMillis: Long = 0,
        updatedAtMillis: Long = createdAtMillis,
    ) = TaskEntity(
        title = title,
        notes = notes,
        isCompleted = isCompleted,
        dueDate = dueDate,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
    )
}
