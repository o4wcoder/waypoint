package com.fourthwardai.waypoint.data.local

import com.fourthwardai.waypoint.domain.Task
import java.time.Instant

fun TaskEntity.toTask() = Task(
    id = id,
    title = title,
    notes = notes,
    isCompleted = isCompleted,
    dueDate = dueDate,
    createdAt = Instant.ofEpochMilli(createdAtMillis),
    updatedAt = Instant.ofEpochMilli(updatedAtMillis),
    listId = listId,
)

fun Task.toTaskEntity() = TaskEntity(
    id = id,
    title = title,
    notes = notes,
    isCompleted = isCompleted,
    dueDate = dueDate,
    createdAtMillis = createdAt.toEpochMilli(),
    updatedAtMillis = updatedAt.toEpochMilli(),
    listId = listId,
)
