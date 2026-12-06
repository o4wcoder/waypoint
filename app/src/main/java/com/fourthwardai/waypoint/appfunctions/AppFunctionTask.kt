package com.fourthwardai.waypoint.appfunctions

import androidx.appfunctions.AppFunctionSerializable
import com.fourthwardai.waypoint.domain.Task

/** A task, as returned to the caller. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class AppFunctionTask(
    /** The task's id, for use in later calls */
    val id: Long,
    /** The task's name */
    val name: String,
)

fun Task.toAppFunctionTask() = AppFunctionTask(id = id, name = title)
