package com.fourthwardai.waypoint.di

import android.content.Context
import androidx.room.Room
import com.fourthwardai.waypoint.BuildConfig
import com.fourthwardai.waypoint.data.local.SampleDataCallback
import com.fourthwardai.waypoint.data.local.TaskDao
import com.fourthwardai.waypoint.data.local.TaskListDao
import com.fourthwardai.waypoint.data.local.WaypointDatabase
import com.fourthwardai.waypoint.data.local.WaypointMigrations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideWaypointDatabase(@ApplicationContext context: Context, clock: Clock): WaypointDatabase =
        Room.databaseBuilder(
            context,
            WaypointDatabase::class.java,
            WaypointDatabase.DATABASE_NAME,
        ).addMigrations(*WaypointMigrations.ALL)
            .apply { if (BuildConfig.DEBUG) addCallback(SampleDataCallback(clock)) }
            .build()

    @Provides
    fun provideTaskDao(database: WaypointDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideTaskListDao(database: WaypointDatabase): TaskListDao = database.taskListDao()
}
