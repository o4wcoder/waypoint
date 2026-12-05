package com.fourthwardai.waypoint.appfunctions

import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.fourthwardai.waypoint.data.local.TaskListEntity
import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.domain.TaskListRepository
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

/** The tile of the new task list **/
@AppFunctionSerializable(isDescribedByKDoc = true)
data class CreateTaskListParams(
    /** The name of the task list. */
    val name: String?,
)

@RequiresApi(36)
@AndroidEntryPoint
@AppFunctionServiceEntryPoint(
    serviceName = "TaskAppFunctionService",
    appFunctionXmlFileName = "task_app_function_service",
)
abstract class BaseTaskAppFunctionsService : AppFunctionService() {
    @Inject
    internal lateinit var taskListRepository: TaskListRepository

    /**
     * Creates a task list with a name
     *
     * @param createTaskListParams The name of the task list.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun createTaskList(createTaskListParams: CreateTaskListParams): AppFunctionTaskList {
        val name = createTaskListParams.name
            ?: throw AppFunctionInvalidArgumentException("A task list needs a name")
        val id = try {
            taskListRepository.createTaskList(name)
        } catch (exception: IllegalArgumentException) {
            throw AppFunctionInvalidArgumentException(
                "A task list name must be 1 to ${TaskList.MAX_NAME_LENGTH_CHARS} characters, not counting spaces " +
                    "at either end",
            )
        }

        // TODO: Need to check for duplicate name

        return taskListRepository.observeTaskList(id).firstOrNull()?.toAppFunctionTaskList()
            ?: throw AppFunctionElementNotFoundException("Task list not found for ID = $id")
    }
}
