package com.fourthwardai.waypoint.data.local

import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.domain.TaskListSummary
import java.time.Instant

fun TaskListEntity.toTaskList() = TaskList(
    id = id,
    name = name,
    icon = TaskListIcon.fromStorageKey(iconKey),
    createdAt = Instant.ofEpochMilli(createdAtMillis),
    updatedAt = Instant.ofEpochMilli(updatedAtMillis),
)

fun TaskListWithRemainingCount.toTaskListSummary() = TaskListSummary(
    taskList = taskList.toTaskList(),
    remainingTaskCount = remainingTaskCount,
)
