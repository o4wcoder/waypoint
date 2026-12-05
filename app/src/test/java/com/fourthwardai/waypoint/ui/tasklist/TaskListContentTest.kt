package com.fourthwardai.waypoint.ui.tasklist

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import com.fourthwardai.waypoint.R
import com.fourthwardai.waypoint.ui.UiText
import com.fourthwardai.waypoint.ui.theme.WaypointTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskListContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sentEvents = mutableListOf<TaskListEvent>()

    private val uiModel = TaskListUiModel(
        title = UiText.UserText("Groceries"),
        tasks = listOf(
            TaskRowUiModel(id = 1, title = "Oat milk", isCompleted = false),
            TaskRowUiModel(id = 2, title = "Sparkling water", isCompleted = true),
        ),
        emptyTasksMessage = null,
        canDeleteTaskList = true,
        alert = null,
        eventSink = { sentEvents += it },
    )

    @Test
    fun `shows the list name and each task with its completion`() {
        showContent(uiModel)

        composeRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeRule.onNodeWithText("Oat milk").assertIsDisplayed().assertIsOff()
        composeRule.onNodeWithText("Sparkling water").assertIsDisplayed().assertIsOn()
    }

    @Test
    fun `tapping a task reports the opposite of its completion`() {
        showContent(uiModel)

        composeRule.onNodeWithText("Oat milk").performClick()
        composeRule.onNodeWithText("Sparkling water").performClick()

        assertThat(sentEvents).containsExactly(
            TaskListEvent.TaskCompletedChanged(taskId = 1, isCompleted = true),
            TaskListEvent.TaskCompletedChanged(taskId = 2, isCompleted = false),
        )
    }

    @Test
    fun `a list without tasks shows the empty message`() {
        showContent(
            uiModel.copy(tasks = emptyList(), emptyTasksMessage = UiText.StringResource(R.string.task_list_no_tasks)),
        )

        composeRule.onNodeWithText("No tasks yet").assertIsDisplayed()
    }

    @Test
    fun `the Today title is read from its string resource`() {
        showContent(uiModel.copy(title = UiText.StringResource(R.string.task_list_today)))

        composeRule.onNodeWithText("Today").assertIsDisplayed()
    }

    @Test
    fun `back and add task buttons report taps`() {
        var backClickCount = 0
        showContent(uiModel, onBackClick = { backClickCount++ })

        composeRule.onNodeWithContentDescription("Back to lists").performClick()
        composeRule.onNodeWithContentDescription("Add task").performClick()

        assertThat(backClickCount).isEqualTo(1)
        assertThat(sentEvents).containsExactly(TaskListEvent.AddTaskClicked)
    }

    @Test
    fun `the delete button reports taps`() {
        showContent(uiModel)

        composeRule.onNodeWithContentDescription("Delete list").performClick()

        assertThat(sentEvents).containsExactly(TaskListEvent.DeleteTaskListClicked)
    }

    @Test
    fun `the delete button is hidden when the list can't be deleted`() {
        showContent(uiModel.copy(canDeleteTaskList = false))

        composeRule.onNodeWithContentDescription("Delete list").assertDoesNotExist()
    }

    @Test
    fun `only the back button shows before the list loads`() {
        showContent(uiModel = null)

        composeRule.onNodeWithContentDescription("Back to lists").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add task").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Delete list").assertDoesNotExist()
        composeRule.onNodeWithText("No tasks yet").assertDoesNotExist()
    }

    private fun showContent(uiModel: TaskListUiModel?, onBackClick: () -> Unit = {}) {
        composeRule.setContent {
            WaypointTheme {
                TaskListContent(uiModel = uiModel, onBackClick = onBackClick)
            }
        }
    }
}
