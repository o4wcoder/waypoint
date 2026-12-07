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
) {
    companion object {
        /** The longest title a task can have, in characters, after trimming. A title is a short line; details go in notes. */
        const val MAX_TITLE_LENGTH_CHARS = 200

        /** The longest notes a task can have, in characters, after trimming. */
        const val MAX_NOTES_LENGTH_CHARS = 10_000
    }
}
