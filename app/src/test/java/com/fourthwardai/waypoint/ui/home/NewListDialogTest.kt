package com.fourthwardai.waypoint.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import com.fourthwardai.waypoint.domain.TaskList
import com.fourthwardai.waypoint.ui.theme.WaypointTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NewListDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `add is disabled until a list name is typed`() {
        showDialog()

        composeRule.onNodeWithText("Add").assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextInput("Packing")
        composeRule.onNodeWithText("Add").assertIsEnabled()
    }

    @Test
    fun `add submits the trimmed list name`() {
        val submittedListNames = mutableListOf<String>()
        showDialog(onListNameSubmitted = { submittedListNames += it })

        composeRule.onNode(hasSetTextAction()).performTextInput("  Packing checklist ")
        composeRule.onNodeWithText("Add").performClick()

        assertThat(submittedListNames).containsExactly("Packing checklist")
    }

    @Test
    fun `typing stops at the list name limit`() {
        val submittedListNames = mutableListOf<String>()
        showDialog(onListNameSubmitted = { submittedListNames += it })

        composeRule.onNode(hasSetTextAction()).performTextInput("a".repeat(TaskList.MAX_NAME_LENGTH_CHARS + 5))
        composeRule.onNodeWithText("Add").performClick()

        assertThat(submittedListNames).containsExactly("a".repeat(TaskList.MAX_NAME_LENGTH_CHARS))
    }

    @Test
    fun `typing stops before an emoji that would cross the list name limit`() {
        val submittedListNames = mutableListOf<String>()
        showDialog(onListNameSubmitted = { submittedListNames += it })
        val nameBeforeEmoji = "a".repeat(TaskList.MAX_NAME_LENGTH_CHARS - 1)

        composeRule.onNode(hasSetTextAction()).performTextInput(nameBeforeEmoji + "\uD83E\uDDF3")
        composeRule.onNodeWithText("Add").performClick()

        assertThat(submittedListNames).containsExactly(nameBeforeEmoji)
    }

    @Test
    fun `add is disabled and the name can't be edited while the list is saving`() {
        var uiModel by mutableStateOf(NewListDialogUiModel(isSaving = false, hasSaveFailed = false))
        composeRule.setContent {
            WaypointTheme {
                NewListDialog(uiModel = uiModel, onListNameSubmitted = {}, onDismiss = {})
            }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("Packing")

        uiModel = uiModel.copy(isSaving = true)

        composeRule.onNodeWithText("Add").assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun `cancel is disabled while the list is saving`() {
        showDialog(uiModel = NewListDialogUiModel(isSaving = true, hasSaveFailed = false))

        composeRule.onNodeWithText("Cancel").assertIsNotEnabled()
    }

    @Test
    fun `a failed save shows an error`() {
        showDialog(uiModel = NewListDialogUiModel(isSaving = false, hasSaveFailed = true))

        composeRule.onNodeWithText("Couldn't save the list. Try again.", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `cancel dismisses the dialog`() {
        var dismissCount = 0
        showDialog(onDismiss = { dismissCount++ })

        composeRule.onNodeWithText("Cancel").performClick()

        assertThat(dismissCount).isEqualTo(1)
    }

    private fun showDialog(
        uiModel: NewListDialogUiModel = NewListDialogUiModel(isSaving = false, hasSaveFailed = false),
        onListNameSubmitted: (String) -> Unit = {},
        onDismiss: () -> Unit = {},
    ) {
        composeRule.setContent {
            WaypointTheme {
                NewListDialog(uiModel = uiModel, onListNameSubmitted = onListNameSubmitted, onDismiss = onDismiss)
            }
        }
    }
}
