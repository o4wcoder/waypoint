package com.fourthwardai.waypoint.domain

import java.time.Instant

data class TaskList(
    val id: Long,
    val name: String,
    val icon: TaskListIcon,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class TaskListSummary(val taskList: TaskList, val remainingTaskCount: Int)
