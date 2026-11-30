package com.fourthwardai.waypoint.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [TaskEntity::class, TaskListEntity::class],
    version = WaypointDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(DateConverters::class)
abstract class WaypointDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    abstract fun taskListDao(): TaskListDao

    companion object {
        const val DATABASE_NAME = "waypoint.db"
        const val VERSION = 2
    }
}
