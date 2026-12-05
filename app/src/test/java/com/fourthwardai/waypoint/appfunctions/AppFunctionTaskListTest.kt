package com.fourthwardai.waypoint.appfunctions

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import java.time.Instant
import org.junit.Test

class AppFunctionTaskListTest {
    @Test
    fun `a task list is returned with only its id and name`() {
        val taskList = TaskList(
            id = 7,
            name = "Groceries",
            icon = TaskListIcon.HomeRepair,
            createdAt = Instant.parse("2026-12-05T09:00:00Z"),
            updatedAt = Instant.parse("2026-12-05T10:00:00Z"),
        )

        assertThat(taskList.toAppFunctionTaskList())
            .isEqualTo(AppFunctionTaskList(id = 7, name = "Groceries"))
    }
}
