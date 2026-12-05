package com.fourthwardai.waypoint.ui

import androidx.navigation3.runtime.NavKey
import assertk.assertThat
import assertk.assertions.containsExactly
import com.fourthwardai.waypoint.ui.tasklist.TaskGroup
import org.junit.Test

class WaypointNavigationTest {
    private val groceries = TaskListDestination(TaskGroup.UserList(taskListId = 1))
    private val reading = TaskListDestination(TaskGroup.UserList(taskListId = 2))

    @Test
    fun `a second back before the pop lands can't close Home`() {
        val backStack = mutableListOf<NavKey>(HomeDestination, groceries)

        backStack.closeTopScreen()
        backStack.closeTopScreen()

        assertThat(backStack).containsExactly(HomeDestination)
    }

    @Test
    fun `back and a missing list closing the screen together close only that screen`() {
        val backStack = mutableListOf<NavKey>(HomeDestination, groceries)

        backStack.closeTopScreen()
        backStack.closeScreenIfCurrent(groceries)

        assertThat(backStack).containsExactly(HomeDestination)
    }

    @Test
    fun `a double tap on Home opens only one screen`() {
        val backStack = mutableListOf<NavKey>(HomeDestination)

        backStack.openFromHome(groceries)
        backStack.openFromHome(reading)

        assertThat(backStack).containsExactly(HomeDestination, groceries)
    }
}
