package com.fourthwardai.waypoint.ui.home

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
    fun `add reports the trimmed list name`() {
        val addedListNames = mutableListOf<String>()
        showDialog(onAddClick = { addedListNames += it })

        composeRule.onNode(hasSetTextAction()).performTextInput("  Packing checklist ")
        composeRule.onNodeWithText("Add").performClick()

        assertThat(addedListNames).containsExactly("Packing checklist")
    }

    @Test
    fun `typing stops at the list name limit`() {
        val addedListNames = mutableListOf<String>()
        showDialog(onAddClick = { addedListNames += it })

        composeRule.onNode(hasSetTextAction()).performTextInput("a".repeat(TaskList.MAX_NAME_LENGTH + 5))
        composeRule.onNodeWithText("Add").performClick()

        assertThat(addedListNames).containsExactly("a".repeat(TaskList.MAX_NAME_LENGTH))
    }

    @Test
    fun `cancel dismisses the dialog`() {
        var dismissCount = 0
        showDialog(onDismiss = { dismissCount++ })

        composeRule.onNodeWithText("Cancel").performClick()

        assertThat(dismissCount).isEqualTo(1)
    }

    private fun showDialog(onAddClick: (String) -> Unit = {}, onDismiss: () -> Unit = {}) {
        composeRule.setContent {
            WaypointTheme {
                NewListDialog(onAddClick = onAddClick, onDismiss = onDismiss)
            }
        }
    }
}
