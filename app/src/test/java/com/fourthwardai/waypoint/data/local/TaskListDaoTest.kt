package com.fourthwardai.waypoint.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskListDaoTest {
    private lateinit var database: WaypointDatabase
    private lateinit var taskListDao: TaskListDao
    private lateinit var taskDao: TaskDao

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WaypointDatabase::class.java,
        ).allowMainThreadQueries().build()
        taskListDao = database.taskListDao()
        taskDao = database.taskDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun `lists are ordered by creation time and count only their remaining tasks`() = runTest {
        val readingId = taskListDao.insertTaskList(newTaskList(name = "Reading", createdAtMillis = 2))
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries", createdAtMillis = 1))
        taskListDao.insertTaskList(newTaskList(name = "Empty", createdAtMillis = 3))
        taskDao.insertTask(newTask(title = "Milk", listId = groceriesId))
        taskDao.insertTask(newTask(title = "Eggs", listId = groceriesId))
        taskDao.insertTask(newTask(title = "Bread", listId = groceriesId, isCompleted = true))
        taskDao.insertTask(newTask(title = "Chapter 4", listId = readingId))
        taskDao.insertTask(newTask(title = "Inbox task", listId = null))

        taskListDao.observeTaskListsWithRemainingCounts().test {
            val summaries = awaitItem()
            assertThat(summaries.map { it.taskList.name to it.remainingTaskCount }).containsExactly(
                "Groceries" to 2,
                "Reading" to 1,
                "Empty" to 0,
            )
        }
    }

    @Test
    fun `all lists are read oldest first`() = runTest {
        taskListDao.insertTaskList(newTaskList(name = "Reading", createdAtMillis = 2))
        taskListDao.insertTaskList(newTaskList(name = "Groceries", createdAtMillis = 1))

        assertThat(taskListDao.getTaskLists().map { it.name }).containsExactly("Groceries", "Reading")
    }

    @Test
    fun `deleting a list deletes its tasks`() = runTest {
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries"))
        taskDao.insertTask(newTask(title = "Milk", listId = groceriesId))
        taskDao.insertTask(newTask(title = "Inbox task", listId = null))

        database.openHelper.writableDatabase.execSQL("DELETE FROM task_lists WHERE id = ?", arrayOf(groceriesId))

        taskDao.observeTasks().test {
            assertThat(awaitItem().map { it.title }).containsExactly("Inbox task")
        }
    }

    @Test
    fun `a list's tasks leave out other lists and the inbox, with completed tasks last`() = runTest {
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries"))
        val readingId = taskListDao.insertTaskList(newTaskList(name = "Reading"))
        taskDao.insertTask(newTask(title = "Bread", listId = groceriesId, isCompleted = true))
        taskDao.insertTask(newTask(title = "Milk", listId = groceriesId))
        taskDao.insertTask(newTask(title = "Chapter 4", listId = readingId))
        taskDao.insertTask(newTask(title = "Inbox task", listId = null))

        taskDao.observeTasksInList(groceriesId).test {
            assertThat(awaitItem().map { it.title }).containsExactly("Milk", "Bread")
        }
    }

    @Test
    fun `inbox tasks are those without a list, with completed tasks last`() = runTest {
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries"))
        taskDao.insertTask(newTask(title = "Done already", isCompleted = true))
        taskDao.insertTask(newTask(title = "Call the plumber"))
        taskDao.insertTask(newTask(title = "Milk", listId = groceriesId))

        taskDao.observeInboxTasks().test {
            assertThat(awaitItem().map { it.title }).containsExactly("Call the plumber", "Done already")
        }
    }

    @Test
    fun `tasks due by a date are remaining ones due then or earlier, plus the included ids`() = runTest {
        val today = LocalDate.of(2026, 11, 29)
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries"))
        taskDao.insertTask(newTask(title = "Overdue, in a list", dueDate = today.minusDays(1), listId = groceriesId))
        taskDao.insertTask(newTask(title = "Today", dueDate = today))
        val completedTodayId = taskDao.insertTask(
            newTask(title = "Completed here", dueDate = today, isCompleted = true),
        )
        taskDao.insertTask(newTask(title = "Completed elsewhere", dueDate = today, isCompleted = true))
        taskDao.insertTask(newTask(title = "Tomorrow", dueDate = today.plusDays(1)))
        taskDao.insertTask(newTask(title = "No due date"))

        taskDao.observeRemainingTasksDueByOrMatchingIds(today, alsoIncludedTaskIds = setOf(completedTodayId)).test {
            assertThat(awaitItem().map { it.title }).containsExactly("Overdue, in a list", "Today", "Completed here")
        }
    }

    @Test
    fun `observed list emits null after it is deleted`() = runTest {
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries"))

        taskListDao.observeTaskList(groceriesId).test {
            assertThat(awaitItem()?.name).isEqualTo("Groceries")

            taskListDao.deleteTaskList(groceriesId)

            assertThat(awaitItem()).isNull()
        }
    }

    @Test
    fun `deleting a list deletes its tasks and leaves other tasks`() = runTest {
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries"))
        val readingId = taskListDao.insertTaskList(newTaskList(name = "Reading"))
        taskDao.insertTask(newTask(title = "Milk", listId = groceriesId))
        taskDao.insertTask(newTask(title = "Chapter 4", listId = readingId))
        taskDao.insertTask(newTask(title = "Call the plumber", listId = null))

        assertThat(taskListDao.deleteTaskList(groceriesId)).isEqualTo(1)

        assertThat(taskDao.observeTasks().first().map { it.title }).containsExactly("Chapter 4", "Call the plumber")
        assertThat(taskListDao.observeTaskListsWithRemainingCounts().first().map { it.taskList.name })
            .containsExactly("Reading")
    }

    @Test
    fun `deleting a missing list deletes nothing`() = runTest {
        assertThat(taskListDao.deleteTaskList(taskListId = 42)).isEqualTo(0)
    }

    @Test
    fun `inbox count includes only remaining tasks without a list`() = runTest {
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries"))
        taskDao.insertTask(newTask(title = "Call the plumber", listId = null))
        taskDao.insertTask(newTask(title = "Done already", listId = null, isCompleted = true))
        taskDao.insertTask(newTask(title = "Milk", listId = groceriesId))

        taskDao.observeRemainingInboxTaskCount().test { assertThat(awaitItem()).isEqualTo(1) }
        taskDao.observeRemainingTaskCount().test { assertThat(awaitItem()).isEqualTo(2) }
    }

    @Test
    fun `due-by count includes overdue and today but not later or undated tasks`() = runTest {
        val today = LocalDate.of(2026, 11, 29)
        val groceriesId = taskListDao.insertTaskList(newTaskList(name = "Groceries"))
        taskDao.insertTask(newTask(title = "Overdue", dueDate = today.minusDays(1)))
        taskDao.insertTask(newTask(title = "Today, in a list", dueDate = today, listId = groceriesId))
        taskDao.insertTask(newTask(title = "Today, completed", dueDate = today, isCompleted = true))
        taskDao.insertTask(newTask(title = "Tomorrow", dueDate = today.plusDays(1)))
        taskDao.insertTask(newTask(title = "No due date"))

        taskDao.observeRemainingTaskCountDueBy(today).test { assertThat(awaitItem()).isEqualTo(2) }
    }

    private fun newTaskList(name: String, createdAtMillis: Long = 0) = TaskListEntity(
        name = name,
        iconKey = "checklist",
        createdAtMillis = createdAtMillis,
        updatedAtMillis = createdAtMillis,
    )

    private fun newTask(
        title: String,
        listId: Long? = null,
        isCompleted: Boolean = false,
        dueDate: LocalDate? = null,
    ) = TaskEntity(
        title = title,
        isCompleted = isCompleted,
        dueDate = dueDate,
        createdAtMillis = 0,
        updatedAtMillis = 0,
        listId = listId,
    )
}
