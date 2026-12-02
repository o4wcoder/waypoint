package com.fourthwardai.waypoint.domain

import java.time.Instant

data class TaskList(
    val id: Long,
    val name: String,
    val icon: TaskListIcon,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        /** The longest name a list can have, in characters, after trimming. */
        const val MAX_NAME_LENGTH_CHARS = 80
    }
}

data class TaskListSummary(val taskList: TaskList, val remainingTaskCount: Int)
