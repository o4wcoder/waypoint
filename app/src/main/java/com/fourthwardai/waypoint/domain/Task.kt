package com.fourthwardai.waypoint.domain

import java.time.Instant
import java.time.LocalDate

data class Task(
    val id: Long,
    val title: String,
    val notes: String?,
    val isCompleted: Boolean,
    val dueDate: LocalDate?,
    val createdAt: Instant,
    val updatedAt: Instant,
    /** Null for a task in the Inbox. */
    val listId: Long? = null,
)
