package com.fourthwardai.waypoint.ui.tasklist

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import com.fourthwardai.waypoint.ui.theme.WaypointTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NewTaskDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `add is disabled until a task title is typed`() {
        showDialog()

        composeRule.onNodeWithText("Add").assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextInput("Oat milk")
        composeRule.onNodeWithText("Add").assertIsEnabled()
    }

    @Test
    fun `add submits the trimmed task title`() {
        val submittedTaskTitles = mutableListOf<String>()
        showDialog(onTaskTitleSubmitted = { submittedTaskTitles += it })

        composeRule.onNode(hasSetTextAction()).performTextInput("  Oat milk ")
        composeRule.onNodeWithText("Add").performClick()

        assertThat(submittedTaskTitles).containsExactly("Oat milk")
    }

    @Test
    fun `the keyboard's done action submits the task title`() {
        val submittedTaskTitles = mutableListOf<String>()
        showDialog(onTaskTitleSubmitted = { submittedTaskTitles += it })

        composeRule.onNode(hasSetTextAction()).performTextInput("Oat milk")
        composeRule.onNode(hasSetTextAction()).performImeAction()

        assertThat(submittedTaskTitles).containsExactly("Oat milk")
    }

    @Test
    fun `line breaks in a pasted title become spaces`() {
        val submittedTaskTitles = mutableListOf<String>()
        showDialog(onTaskTitleSubmitted = { submittedTaskTitles += it })

        composeRule.onNode(hasSetTextAction()).performTextInput("Oat milk\nand cold brew")
        composeRule.onNodeWithText("Add").performClick()

        assertThat(submittedTaskTitles).containsExactly("Oat milk and cold brew")
    }

    @Test
    fun `unicode line and paragraph separators in a pasted title become spaces`() {
        val submittedTaskTitles = mutableListOf<String>()
        showDialog(onTaskTitleSubmitted = { submittedTaskTitles += it })

        composeRule.onNode(hasSetTextAction()).performTextInput("Oat milk\u2028and cold\u2029brew")
        composeRule.onNodeWithText("Add").performClick()

        assertThat(submittedTaskTitles).containsExactly("Oat milk and cold brew")
    }

    @Test
    fun `add and cancel are disabled while the task is saving`() {
        showDialog(uiModel = NewTaskDialogUiModel(isSaving = true, hasSaveFailed = false))

        composeRule.onNodeWithText("Add").assertIsNotEnabled()
        composeRule.onNodeWithText("Cancel").assertIsNotEnabled()
    }

    @Test
    fun `a failed save shows an error`() {
        showDialog(uiModel = NewTaskDialogUiModel(isSaving = false, hasSaveFailed = true))

        composeRule.onNodeWithText("Couldn't save the task. Try again.", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `cancel dismisses the dialog`() {
        var dismissCount = 0
        showDialog(onDismiss = { dismissCount++ })

        composeRule.onNodeWithText("Cancel").performClick()

        assertThat(dismissCount).isEqualTo(1)
    }

    private fun showDialog(
        uiModel: NewTaskDialogUiModel = NewTaskDialogUiModel(isSaving = false, hasSaveFailed = false),
        onTaskTitleSubmitted: (String) -> Unit = {},
        onDismiss: () -> Unit = {},
    ) {
        composeRule.setContent {
            WaypointTheme {
                NewTaskDialog(uiModel = uiModel, onTaskTitleSubmitted = onTaskTitleSubmitted, onDismiss = onDismiss)
            }
        }
    }
}
