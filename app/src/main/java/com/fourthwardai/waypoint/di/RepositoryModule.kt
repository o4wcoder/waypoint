package com.fourthwardai.waypoint.di

import com.fourthwardai.waypoint.data.RoomTaskListRepository
import com.fourthwardai.waypoint.data.RoomTaskRepository
import com.fourthwardai.waypoint.domain.TaskListRepository
import com.fourthwardai.waypoint.domain.TaskRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindTaskRepository(repository: RoomTaskRepository): TaskRepository

    @Binds
    @Singleton
    abstract fun bindTaskListRepository(repository: RoomTaskListRepository): TaskListRepository
}
