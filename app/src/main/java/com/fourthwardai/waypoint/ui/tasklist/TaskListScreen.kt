package com.fourthwardai.waypoint.ui.tasklist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourthwardai.waypoint.R
import com.fourthwardai.waypoint.ui.UiText
import com.fourthwardai.waypoint.ui.asString
import com.fourthwardai.waypoint.ui.theme.WaypointSpacing
import com.fourthwardai.waypoint.ui.theme.WaypointTheme

@Composable
fun TaskListScreen(
    taskGroup: TaskGroup,
    /** Called for the back button, and when the user's list turns out to be missing. */
    onCloseRequested: () -> Unit,
    viewModel: TaskListViewModel = hiltViewModel<TaskListViewModel, TaskListViewModel.Factory>(
        creationCallback = { factory -> factory.create(taskGroup) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnCloseRequested by rememberUpdatedState(onCloseRequested)

    LaunchedEffect(uiState) {
        if (uiState == TaskListUiState.TaskListMissing) currentOnCloseRequested()
    }

    when (val uiModel = uiState) {
        is TaskListUiState.Loaded -> {
            TaskListContent(
                uiModel = uiModel.uiModel,
                onBackClick = onCloseRequested,
            )
            uiModel.uiModel.alert?.let { alertType ->
                when (alertType) {
                    TaskListAlertType.NewTaskAlert -> {
                        NewTaskDialog(
                            onTaskTitleSubmitted = {
                                uiModel.uiModel.eventSink(TaskListEvent.NewTaskTitleSubmitted(it))
                            },
                            onDismiss = { uiModel.uiModel.eventSink(TaskListEvent.AlertDismissed) },
                        )
                    }

                    TaskListAlertType.DeleteTaskListAlert -> {
                        DeleteTaskListDialog(
                            taskListName = uiModel.uiModel.title.asString(),
                            onDeleteConfirmed = {
                                uiModel.uiModel.eventSink(TaskListEvent.DeleteTaskListConfirmed)
                            },
                            onDismiss = { uiModel.uiModel.eventSink(TaskListEvent.AlertDismissed) },
                        )
                    }
                }
            }
        }

        TaskListUiState.Loading -> {}

        TaskListUiState.TaskListMissing -> {}
    }
}

/** Shows only the back button while [uiModel] is null, before the list has loaded. */
@Composable
fun TaskListContent(uiModel: TaskListUiModel?, onBackClick: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TaskListHeader(
                title = uiModel?.title?.asString(),
                onBackClick = onBackClick,
                onDeleteTaskListClick = uiModel?.takeIf { it.canDeleteTaskList }?.let {
                    { it.eventSink(TaskListEvent.DeleteTaskListClicked) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(
                        start = WaypointSpacing.pageMargin,
                        end = WaypointSpacing.pageMargin,
                        top = WaypointSpacing.gutterLg,
                        bottom = WaypointSpacing.gutterXl,
                    ),
            )
        },
        floatingActionButton = {
            uiModel?.let {
                FloatingActionButton(
                    onClick = { uiModel.eventSink(TaskListEvent.AddTaskClicked) },
                    shape = MaterialTheme.shapes.large,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.task_list_add_task))
                }
            }
        },
    ) { scaffoldPadding ->
        uiModel?.let {
            TaskRowsOrEmptyMessage(
                tasks = it.tasks,
                emptyTasksMessage = it.emptyTasksMessage?.asString(),
                scaffoldPadding = scaffoldPadding,
                onTaskCompletedChange = { taskId, isCompleted ->
                    uiModel.eventSink(TaskListEvent.TaskCompletedChanged(taskId, isCompleted))
                },
            )
        }
    }
}

@Composable
private fun TaskListHeader(
    title: String?,
    onBackClick: () -> Unit,
    /** Null hides the delete button. */
    onDeleteTaskListClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterSm),
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.offset(x = -WaypointSpacing.gutterSm)) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.task_list_back),
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            title?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        onDeleteTaskListClick?.let {
            IconButton(onClick = it, modifier = Modifier.offset(x = WaypointSpacing.gutterSm)) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.task_list_delete_list),
                )
            }
        }
    }
}

@Composable
private fun TaskRowsOrEmptyMessage(
    tasks: List<TaskRowUiModel>,
    emptyTasksMessage: String?,
    scaffoldPadding: PaddingValues,
    onTaskCompletedChange: (taskId: Long, isCompleted: Boolean) -> Unit,
) {
    val contentModifier = Modifier
        .fillMaxSize()
        .padding(top = scaffoldPadding.calculateTopPadding())
    emptyTasksMessage?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = contentModifier.padding(horizontal = WaypointSpacing.pageMargin),
        )
        return
    }
    LazyColumn(
        modifier = contentModifier,
        contentPadding = PaddingValues(
            start = WaypointSpacing.pageMargin,
            end = WaypointSpacing.pageMargin,
            bottom = scaffoldPadding.calculateBottomPadding() + AddTaskButtonClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterMd),
    ) {
        items(tasks, key = { it.id }) { task ->
            TaskRow(
                task = task,
                onCompletedChange = { isCompleted -> onTaskCompletedChange(task.id, isCompleted) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun TaskRow(task: TaskRowUiModel, onCompletedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = task.isCompleted, role = Role.Checkbox, onValueChange = onCompletedChange)
                .padding(horizontal = WaypointSpacing.gutterLg, vertical = WaypointSpacing.gutterMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterMd),
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.outline,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isCompleted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
            )
        }
    }
}

/** Room below the last task so the Add task button doesn't cover it. */
private val AddTaskButtonClearance = 88.dp

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TaskListContentPreview() {
    WaypointTheme {
        TaskListContent(
            uiModel = TaskListUiModel(
                title = UiText.UserText("Groceries"),
                tasks = listOf(
                    TaskRowUiModel(id = 1, title = "Oat milk and cold brew", isCompleted = false),
                    TaskRowUiModel(id = 2, title = "Fresh sourdough loaf", isCompleted = false),
                    TaskRowUiModel(id = 3, title = "Baby spinach and cherry tomatoes", isCompleted = false),
                    TaskRowUiModel(id = 4, title = "Sparkling water 12-pack", isCompleted = true),
                ),
                emptyTasksMessage = null,
                canDeleteTaskList = true,
                alert = null,
                eventSink = {},
            ),
            onBackClick = {},
        )
    }
}
