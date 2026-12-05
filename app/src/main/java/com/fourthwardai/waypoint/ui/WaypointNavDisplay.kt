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
import com.fourthwardai.waypoint.ui.listdetails.ListDetailsScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeDestination : NavKey

@Serializable
data class ListDetailsDestination(val taskListId: Long) : NavKey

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
                // TODO: Open the Inbox and Today screens once they're designed.
                HomeScreen(
                    onInboxClick = {},
                    onTodayClick = {},
                    onTaskListClick = { taskListId -> backStack.openFromHome(ListDetailsDestination(taskListId)) },
                )
            }
            entry<ListDetailsDestination> { destination ->
                ListDetailsScreen(
                    taskListId = destination.taskListId,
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
