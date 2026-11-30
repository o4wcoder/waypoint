package com.fourthwardai.waypoint.domain

/** The symbol shown beside a list's name. [storageKey] is saved in Room, so never change an existing one. */
enum class TaskListIcon(val storageKey: String) {
    Checklist("checklist"),
    Shopping("shopping"),
    HomeRepair("home_repair"),
    Car("car"),
    Work("work"),
    Book("book"),
    ;

    companion object {
        /** Falls back to [Checklist] for a key this version doesn't know. */
        fun fromStorageKey(storageKey: String): TaskListIcon = entries.find { it.storageKey == storageKey } ?: Checklist
    }
}
