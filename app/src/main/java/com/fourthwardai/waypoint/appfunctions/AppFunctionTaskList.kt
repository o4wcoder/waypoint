package com.fourthwardai.waypoint.appfunctions

import androidx.appfunctions.AppFunctionSerializable
import com.fourthwardai.waypoint.domain.TaskList

/** A task list, as returned to the caller. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class AppFunctionTaskList(
    /** The list's id, for use in later calls. */
    val id: Long,
    /** The list's name. */
    val name: String,
)

/** Returns only what a caller needs: the list's id and name. */
fun TaskList.toAppFunctionTaskList() = AppFunctionTaskList(id = id, name = name)
