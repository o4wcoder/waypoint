package com.fourthwardai.waypoint.ui.tasklist

import kotlinx.serialization.Serializable

/** Which tasks a task list screen shows. */
@Serializable
sealed interface TaskGroup {
    @Serializable
    data object Inbox : TaskGroup

    @Serializable
    data object Today : TaskGroup

    @Serializable
    data class UserList(val taskListId: Long) : TaskGroup
}
