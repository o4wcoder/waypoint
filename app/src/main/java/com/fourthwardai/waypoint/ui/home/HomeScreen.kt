package com.fourthwardai.waypoint.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fourthwardai.waypoint.R
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.ui.theme.WaypointSpacing
import com.fourthwardai.waypoint.ui.theme.WaypointTheme

@Composable
fun HomeScreen(
    onInboxClick: () -> Unit,
    onTodayClick: () -> Unit,
    onTaskListClick: (taskListId: Long) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiModel by viewModel.uiModel.collectAsStateWithLifecycle()
    var isNewListDialogShown by rememberSaveable { mutableStateOf(false) }
    HomeContent(
        uiModel = uiModel,
        onInboxClick = onInboxClick,
        onTodayClick = onTodayClick,
        onTaskListClick = onTaskListClick,
        onNewListClick = { isNewListDialogShown = true },
    )
    if (isNewListDialogShown) {
        NewListDialog(
            onAddClick = { listName ->
                viewModel.createTaskList(listName)
                isNewListDialogShown = false
            },
            onDismiss = { isNewListDialogShown = false },
        )
    }
}

@Composable
fun HomeContent(
    uiModel: HomeUiModel?,
    onInboxClick: () -> Unit,
    onTodayClick: () -> Unit,
    onTaskListClick: (taskListId: Long) -> Unit,
    onNewListClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            uiModel?.let {
                HomeHeader(
                    listCount = it.listCount,
                    remainingTaskCount = it.remainingTaskCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(
                            start = WaypointSpacing.pageMargin,
                            end = WaypointSpacing.pageMargin,
                            top = WaypointSpacing.gutterXl,
                            bottom = WaypointSpacing.gutterXl,
                        ),
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewListClick,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = {
                    Text(stringResource(R.string.home_new_list), style = MaterialTheme.typography.labelLarge)
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { scaffoldPadding ->
        uiModel?.let {
            HomeContent(
                uiModel = it,
                scaffoldPadding = scaffoldPadding,
                onInboxClick = onInboxClick,
                onTodayClick = onTodayClick,
                onTaskListClick = onTaskListClick,
            )
        }
    }
}

@Composable
private fun HomeContent(
    uiModel: HomeUiModel,
    scaffoldPadding: PaddingValues,
    onInboxClick: () -> Unit,
    onTodayClick: () -> Unit,
    onTaskListClick: (taskListId: Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = scaffoldPadding.calculateTopPadding()),
        contentPadding = PaddingValues(
            start = WaypointSpacing.pageMargin,
            end = WaypointSpacing.pageMargin,
            bottom = scaffoldPadding.calculateBottomPadding() + FabClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterMd),
    ) {
        item(key = "built-in lists") {
            Row(horizontalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterMd)) {
                BuiltInListCard(
                    icon = Icons.Outlined.Inbox,
                    name = stringResource(R.string.home_inbox),
                    description = stringResource(R.string.home_inbox_description),
                    remainingTaskCount = uiModel.inboxRemainingTaskCount,
                    onClick = onInboxClick,
                    modifier = Modifier.weight(1f),
                )
                BuiltInListCard(
                    icon = Icons.Outlined.Today,
                    name = stringResource(R.string.home_today),
                    description = stringResource(R.string.home_today_description),
                    remainingTaskCount = uiModel.todayRemainingTaskCount,
                    onClick = onTodayClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        uiModel.taskLists?.let { taskLists ->
            item(key = "my lists heading") {
                Text(
                    text = stringResource(R.string.home_my_lists),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(top = WaypointSpacing.gutterXl - WaypointSpacing.gutterMd)
                        .semantics { heading() },
                )
            }
            items(taskLists, key = { it.id }) { taskList ->
                TaskListRow(taskList = taskList, onClick = { onTaskListClick(taskList.id) })
            }
        }
    }
}

@Composable
private fun HomeHeader(listCount: Int, remainingTaskCount: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterXs)) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(
                R.string.home_summary,
                pluralStringResource(R.plurals.home_list_count, listCount, listCount),
                pluralStringResource(R.plurals.home_remaining_task_count, remainingTaskCount, remainingTaskCount),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BuiltInListCard(
    icon: ImageVector,
    name: String,
    description: String,
    remainingTaskCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(WaypointSpacing.gutterLg),
            verticalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterMd),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ListIconBadge(icon = icon, badgeSize = BuiltInListIconBadgeSize)
                Spacer(Modifier.weight(1f))
                Text(
                    text = remainingTaskCount.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column {
                Text(text = name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TaskListRow(taskList: TaskListRowUiModel, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(WaypointSpacing.gutterLg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterMd),
        ) {
            ListIconBadge(icon = taskList.icon.imageVector, badgeSize = TaskListIconBadgeSize)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = taskList.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = pluralStringResource(
                        R.plurals.home_remaining_task_count,
                        taskList.remainingTaskCount,
                        taskList.remainingTaskCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
private fun ListIconBadge(icon: ImageVector, badgeSize: Dp) {
    Box(
        modifier = Modifier
            .size(badgeSize)
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(ListIconSize),
        )
    }
}

private val BuiltInListIconBadgeSize = 40.dp
private val TaskListIconBadgeSize = 44.dp
private val ListIconSize = 20.dp

/** Room below the last list so the New list button doesn't cover it. */
private val FabClearance = 96.dp

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeContentPreview() {
    WaypointTheme {
        HomeContent(
            uiModel = HomeUiModel(
                listCount = 4,
                remainingTaskCount = 12,
                inboxRemainingTaskCount = 2,
                todayRemainingTaskCount = 1,
                taskLists = listOf(
                    TaskListRowUiModel(
                        id = 1,
                        name = "Groceries",
                        icon = TaskListIcon.Shopping,
                        remainingTaskCount = 6,
                    ),
                    TaskListRowUiModel(id = 2, name = "Reading list", icon = TaskListIcon.Book, remainingTaskCount = 1),
                ),
            ),
            onInboxClick = {},
            onTodayClick = {},
            onTaskListClick = {},
            onNewListClick = {},
        )
    }
}
