package com.fourthwardai.waypoint.ui.tasklist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fourthwardai.waypoint.R
import com.fourthwardai.waypoint.domain.Task
import com.fourthwardai.waypoint.ui.components.DialogCancelAndConfirmButtons
import com.fourthwardai.waypoint.ui.components.WaypointDialogSurface
import com.fourthwardai.waypoint.ui.theme.WaypointSpacing
import com.fourthwardai.waypoint.ui.theme.WaypointTheme
import com.fourthwardai.waypoint.ui.truncatedToChars

@Composable
fun NewTaskDialog(onTaskTitleSubmitted: (taskTitle: String) -> Unit, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
    ) {
        NewTaskDialogContent(onTaskTitleSubmitted = onTaskTitleSubmitted, onCancelClick = onDismiss)
    }
}

@Composable
private fun NewTaskDialogContent(onTaskTitleSubmitted: (taskTitle: String) -> Unit, onCancelClick: () -> Unit) {
    var taskTitle by rememberSaveable { mutableStateOf("") }
    val canAdd = taskTitle.isNotBlank()

    WaypointDialogSurface(title = stringResource(R.string.new_task_dialog_title)) {
        TaskTitleField(
            taskTitle = taskTitle,
            onTaskTitleChange = {
                taskTitle = it.withLineBreaksAsSpaces().truncatedToChars(Task.MAX_TITLE_LENGTH_CHARS)
            },
            onDone = { if (canAdd) onTaskTitleSubmitted(taskTitle.trim()) },
        )
        DialogCancelAndConfirmButtons(
            cancelLabel = stringResource(R.string.new_task_dialog_cancel),
            confirmLabel = stringResource(R.string.new_task_dialog_add),
            isConfirmEnabled = canAdd,
            onCancelClick = onCancelClick,
            onConfirmClick = { onTaskTitleSubmitted(taskTitle.trim()) },
        )
    }
}

/**
 * Wraps long titles over several lines, as the design's text box does, but keeps the title itself on one line.
 * Past [TASK_TITLE_FIELD_MAX_LINES] it scrolls.
 */
@Composable
private fun TaskTitleField(taskTitle: String, onTaskTitleChange: (String) -> Unit, onDone: () -> Unit) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    OutlinedTextField(
        value = taskTitle,
        onValueChange = onTaskTitleChange,
        placeholder = { Text(stringResource(R.string.new_task_dialog_title_placeholder)) },
        minLines = TASK_TITLE_FIELD_MIN_LINES,
        maxLines = TASK_TITLE_FIELD_MAX_LINES,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedPlaceholderColor = MaterialTheme.colorScheme.outline,
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.outline,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
    )
}

private fun String.withLineBreaksAsSpaces(): String = replace(LineBreak, " ")

private val LineBreak = Regex("\r\n|\r|\n")

private const val TASK_TITLE_FIELD_MIN_LINES = 3

/** Longer titles scroll inside the field, so Cancel, Add and the save error stay on screen in short windows. */
private const val TASK_TITLE_FIELD_MAX_LINES = 5

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NewTaskDialogContentPreview() {
    WaypointTheme {
        Box(modifier = Modifier.padding(WaypointSpacing.gutterLg)) {
            NewTaskDialogContent(
                onTaskTitleSubmitted = {},
                onCancelClick = {},
            )
        }
    }
}
