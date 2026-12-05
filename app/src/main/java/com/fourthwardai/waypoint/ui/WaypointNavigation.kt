package com.fourthwardai.waypoint.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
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
fun WaypointNavigation() {
    val backStack = rememberNavBackStack(HomeDestination)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.closeTopScreen() },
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
                    onCloseRequested = { backStack.closeScreenIfCurrent(destination) },
                )
            }
        },
    )
}

/** Ignored unless Home is on top, so a quick double tap on Home opens only one screen. */
internal fun MutableList<NavKey>.openFromHome(destination: NavKey) {
    if (lastOrNull() == HomeDestination) add(destination)
}

/** Ignored unless [destination] is on top, so a second back tap during the exit animation can't close Home. */
internal fun MutableList<NavKey>.closeScreenIfCurrent(destination: NavKey) {
    if (size > 1 && lastOrNull() == destination) removeAt(lastIndex)
}

/**
 * Closes whatever is on top, but never Home: a system back can arrive again before Navigation 3 sees the last pop,
 * for example when a back gesture overlaps the automatic close of a missing list.
 */
internal fun MutableList<NavKey>.closeTopScreen() {
    if (size > 1) removeAt(lastIndex)
}
