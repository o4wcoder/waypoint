package com.fourthwardai.waypoint.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fourthwardai.waypoint.domain.TaskListIcon
import java.time.Clock
import java.time.LocalDate

/**
 * Fills a newly created debug database with sample lists and tasks, so the Lists home screen has
 * something to show before lists can be created in the app. Never added to release builds.
 */
class SampleDataCallback(private val clock: Clock) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val nowMillis = clock.millis()
        val today = LocalDate.now(clock)

        fun insertTaskList(name: String, icon: TaskListIcon): Long = db.insert(
            "task_lists",
            SQLiteDatabase.CONFLICT_ABORT,
            ContentValues().apply {
                put("name", name)
                put("icon_key", icon.storageKey)
                put("created_at_millis", nowMillis)
                put("updated_at_millis", nowMillis)
            },
        )

        fun insertTask(title: String, listId: Long?, dueDate: LocalDate? = null, isCompleted: Boolean = false) {
            db.insert(
                "tasks",
                SQLiteDatabase.CONFLICT_ABORT,
                ContentValues().apply {
                    put("title", title)
                    put("is_completed", isCompleted)
                    put("due_date", dueDate?.toEpochDay())
                    put("created_at_millis", nowMillis)
                    put("updated_at_millis", nowMillis)
                    put("list_id", listId)
                },
            )
        }

        insertTask("Call the plumber", listId = null, dueDate = today)
        insertTask("Return library card", listId = null)

        val groceriesId = insertTaskList("Groceries", TaskListIcon.Shopping)
        listOf("Milk", "Eggs", "Sourdough bread", "Apples", "Coffee beans", "Olive oil")
            .forEach { insertTask(it, groceriesId) }
        insertTask("Paper towels", groceriesId, isCompleted = true)

        val homeProjectsId = insertTaskList("Home projects", TaskListIcon.HomeRepair)
        insertTask("Fix the squeaky door", homeProjectsId, dueDate = today)
        insertTask("Paint the fence", homeProjectsId)
        insertTask("Clean the gutters", homeProjectsId)
        insertTask("Replace smoke alarm batteries", homeProjectsId)

        val weekendErrandsId = insertTaskList("Weekend errands", TaskListIcon.Car)
        insertTask("Car wash", weekendErrandsId)
        insertTask("Drop off donations", weekendErrandsId)
        insertTask("Pick up dry cleaning", weekendErrandsId, dueDate = today.minusDays(1))

        val workSprintId = insertTaskList("Work sprint", TaskListIcon.Work)
        insertTask("Review pull requests", workSprintId)
        insertTask("Write release notes", workSprintId)
        insertTask("Plan the demo", workSprintId)
        insertTask("Update the roadmap", workSprintId, dueDate = today.plusDays(3))

        val readingListId = insertTaskList("Reading list", TaskListIcon.Book)
        insertTask("Finish chapter 4", readingListId)
        insertTask("Pick the next book", readingListId)
    }
}
