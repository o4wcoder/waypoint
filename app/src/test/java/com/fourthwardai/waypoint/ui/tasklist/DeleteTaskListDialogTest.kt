package com.fourthwardai.waypoint.ui.tasklist

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.fourthwardai.waypoint.ui.theme.WaypointTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeleteTaskListDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var deleteConfirmedCount = 0
    private var dismissCount = 0

    @Test
    fun `asks to delete the list by name`() {
        showDialog(taskListName = "Groceries")

        composeRule.onNodeWithText("Delete Groceries?").assertIsDisplayed()
    }

    @Test
    fun `OK confirms the delete`() {
        showDialog()

        composeRule.onNodeWithText("OK").performClick()

        assertThat(deleteConfirmedCount).isEqualTo(1)
        assertThat(dismissCount).isEqualTo(0)
    }

    @Test
    fun `cancel dismisses without deleting`() {
        showDialog()

        composeRule.onNodeWithText("Cancel").performClick()

        assertThat(dismissCount).isEqualTo(1)
        assertThat(deleteConfirmedCount).isEqualTo(0)
    }

    private fun showDialog(taskListName: String = "Groceries") {
        composeRule.setContent {
            WaypointTheme {
                DeleteTaskListDialog(
                    taskListName = taskListName,
                    onDeleteConfirmed = { deleteConfirmedCount++ },
                    onDismiss = { dismissCount++ },
                )
            }
        }
    }
}
