package com.fourthwardai.waypoint.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.fourthwardai.waypoint.ui.home.HomeScreen
import com.fourthwardai.waypoint.ui.tasklist.TaskGroup
import com.fourthwardai.waypoint.ui.tasklist.TaskListScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeDestination : NavKey

@Serializable
data class TaskListDestination(val taskGroup: TaskGroup) : NavKey

/** Holds the app's back stack, starting at Home. Each screen's ViewModel lives as long as its back stack entry. */
@Composable
fun WaypointNavDisplay() {
    val backStack = rememberNavBackStack(HomeDestination)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HomeDestination> {
                HomeScreen(
                    onInboxClick = { backStack.openFromHome(TaskListDestination(TaskGroup.Inbox)) },
                    onTodayClick = { backStack.openFromHome(TaskListDestination(TaskGroup.Today)) },
                    onTaskListClick = { taskListId ->
                        backStack.openFromHome(TaskListDestination(TaskGroup.UserList(taskListId)))
                    },
                )
            }
            entry<TaskListDestination> { destination ->
                TaskListScreen(
                    taskGroup = destination.taskGroup,
                    onBackClick = { backStack.closeScreen(destination) },
                )
            }
        },
    )
}

/** Ignored unless Home is on top, so a quick double tap on Home opens only one screen. */
private fun NavBackStack<NavKey>.openFromHome(destination: NavKey) {
    if (lastOrNull() == HomeDestination) add(destination)
}

/** Ignored unless [destination] is on top, so a second back tap during the exit animation can't close Home. */
private fun NavBackStack<NavKey>.closeScreen(destination: NavKey) {
    if (lastOrNull() == destination) removeAt(lastIndex)
}
