package com.fourthwardai.waypoint.ui.home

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
import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.ui.components.DialogCancelAndConfirmButtons
import com.fourthwardai.waypoint.ui.components.WaypointDialogSurface
import com.fourthwardai.waypoint.ui.theme.WaypointSpacing
import com.fourthwardai.waypoint.ui.theme.WaypointTheme

@Composable
fun NewListDialog(
    uiModel: NewListDialogUiModel,
    onListNameSubmitted: (listName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = !uiModel.isSaving,
            dismissOnClickOutside = !uiModel.isSaving,
        ),
    ) {
        NewListDialogContent(uiModel = uiModel, onListNameSubmitted = onListNameSubmitted, onCancelClick = onDismiss)
    }
}

@Composable
private fun NewListDialogContent(
    uiModel: NewListDialogUiModel,
    onListNameSubmitted: (listName: String) -> Unit,
    onCancelClick: () -> Unit,
) {
    var listName by rememberSaveable { mutableStateOf("") }
    val canAdd = listName.isNotBlank() && !uiModel.isSaving

    WaypointDialogSurface(title = stringResource(R.string.new_list_dialog_title)) {
        ListNameField(
            listName = listName,
            isSaving = uiModel.isSaving,
            hasSaveFailed = uiModel.hasSaveFailed,
            onListNameChange = { listName = it.truncatedToListNameLimit() },
            onDone = { if (canAdd) onListNameSubmitted(listName.trim()) },
        )
        DialogCancelAndConfirmButtons(
            cancelLabel = stringResource(R.string.new_list_dialog_cancel),
            confirmLabel = stringResource(R.string.new_list_dialog_add),
            isCancelEnabled = !uiModel.isSaving,
            isConfirmEnabled = canAdd,
            onCancelClick = onCancelClick,
            onConfirmClick = { onListNameSubmitted(listName.trim()) },
        )
    }
}

@Composable
private fun ListNameField(
    listName: String,
    isSaving: Boolean,
    hasSaveFailed: Boolean,
    onListNameChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    OutlinedTextField(
        value = listName,
        onValueChange = onListNameChange,
        label = { Text(stringResource(R.string.new_list_dialog_name_label)) },
        placeholder = { Text(stringResource(R.string.new_list_dialog_name_placeholder)) },
        readOnly = isSaving,
        isError = hasSaveFailed,
        supportingText = if (hasSaveFailed) {
            { Text(stringResource(R.string.new_list_dialog_save_failed)) }
        } else {
            null
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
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

/** Caps the name at [TaskList.MAX_NAME_LENGTH_CHARS] without splitting an emoji's surrogate pair. */
private fun String.truncatedToListNameLimit(): String {
    val maxChars = TaskList.MAX_NAME_LENGTH_CHARS
    if (length <= maxChars) return this
    val endIndex = if (this[maxChars - 1].isHighSurrogate()) maxChars - 1 else maxChars
    return substring(0, endIndex)
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NewListDialogContentPreview() {
    WaypointTheme {
        Box(modifier = Modifier.padding(WaypointSpacing.gutterLg)) {
            NewListDialogContent(
                uiModel = NewListDialogUiModel(isSaving = false, hasSaveFailed = false),
                onListNameSubmitted = {},
                onCancelClick = {},
            )
        }
    }
}
