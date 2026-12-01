package com.fourthwardai.waypoint.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fourthwardai.waypoint.R
import com.fourthwardai.waypoint.domain.TaskList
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = DialogShadowElevation,
    ) {
        Column(
            modifier = Modifier.padding(WaypointSpacing.gutterXl),
            verticalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterLg),
        ) {
            Text(
                text = stringResource(R.string.new_list_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            ListNameField(
                listName = listName,
                isSaving = uiModel.isSaving,
                hasSaveFailed = uiModel.hasSaveFailed,
                onListNameChange = { listName = it.truncatedToListNameLimit() },
                onDone = { if (canAdd) onListNameSubmitted(listName.trim()) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WaypointSpacing.gutterSm, Alignment.End),
            ) {
                Button(
                    onClick = onCancelClick,
                    enabled = !uiModel.isSaving,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    contentPadding = PaddingValues(
                        horizontal = WaypointSpacing.gutterLg,
                        vertical = WaypointSpacing.gutterSm,
                    ),
                ) {
                    Text(stringResource(R.string.new_list_dialog_cancel), style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = { onListNameSubmitted(listName.trim()) },
                    enabled = canAdd,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(
                        horizontal = WaypointSpacing.gutterXl,
                        vertical = WaypointSpacing.gutterSm,
                    ),
                ) {
                    Text(stringResource(R.string.new_list_dialog_add), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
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

private val DialogShadowElevation = 6.dp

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
