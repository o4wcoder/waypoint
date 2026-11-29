package com.fourthwardai.waypoint.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [TaskEntity::class], version = WaypointDatabase.VERSION, exportSchema = true)
@TypeConverters(DateConverters::class)
abstract class WaypointDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        const val DATABASE_NAME = "waypoint.db"
        const val VERSION = 1
    }
}
