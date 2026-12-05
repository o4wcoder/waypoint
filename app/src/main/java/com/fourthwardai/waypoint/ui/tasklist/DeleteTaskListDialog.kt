package com.fourthwardai.waypoint.ui.tasklist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import com.fourthwardai.waypoint.R
import com.fourthwardai.waypoint.ui.components.DialogCancelAndConfirmButtons
import com.fourthwardai.waypoint.ui.components.WaypointDialogSurface
import com.fourthwardai.waypoint.ui.theme.WaypointSpacing
import com.fourthwardai.waypoint.ui.theme.WaypointTheme

@Composable
fun DeleteTaskListDialog(taskListName: String, onDeleteConfirmed: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        DeleteTaskListDialogContent(
            taskListName = taskListName,
            onDeleteConfirmed = onDeleteConfirmed,
            onCancelClick = onDismiss,
        )
    }
}

@Composable
private fun DeleteTaskListDialogContent(
    taskListName: String,
    onDeleteConfirmed: () -> Unit,
    onCancelClick: () -> Unit,
) {
    WaypointDialogSurface(title = stringResource(R.string.delete_task_list_dialog_title, taskListName)) {
        DialogCancelAndConfirmButtons(
            cancelLabel = stringResource(R.string.delete_task_list_dialog_cancel),
            confirmLabel = stringResource(R.string.delete_task_list_dialog_ok),
            isConfirmEnabled = true,
            onCancelClick = onCancelClick,
            onConfirmClick = onDeleteConfirmed,
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DeleteTaskListDialogContentPreview() {
    WaypointTheme {
        Box(modifier = Modifier.padding(WaypointSpacing.gutterLg)) {
            DeleteTaskListDialogContent(taskListName = "Groceries", onDeleteConfirmed = {}, onCancelClick = {})
        }
    }
}
