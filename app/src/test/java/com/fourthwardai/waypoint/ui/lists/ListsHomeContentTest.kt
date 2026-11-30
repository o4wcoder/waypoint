package com.fourthwardai.waypoint.ui.lists

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import com.fourthwardai.waypoint.domain.TaskListIcon
import com.fourthwardai.waypoint.ui.theme.WaypointTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ListsHomeContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val uiModel = ListsHomeUiModel(
        listCount = 3,
        remainingTaskCount = 7,
        inboxRemainingTaskCount = 2,
        todayRemainingTaskCount = 1,
        taskLists = listOf(
            TaskListRowUiModel(id = 5, name = "Groceries", icon = TaskListIcon.Shopping, remainingTaskCount = 1),
        ),
    )

    @Test
    fun `shows the totals, the built-in lists and the user's lists`() {
        showContent(uiModel)

        composeRule.onNodeWithText("3 lists · 7 tasks remaining").assertIsDisplayed()
        composeRule.onNodeWithText("Inbox").assertIsDisplayed()
        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("My lists").assertIsDisplayed()
        composeRule.onNodeWithText("Groceries").assertIsDisplayed()
        composeRule.onNodeWithText("1 task remaining").assertIsDisplayed()
        composeRule.onNodeWithText("New list", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `my lists heading is hidden when there are no lists`() {
        showContent(uiModel.copy(listCount = 2, taskLists = null))

        composeRule.onNodeWithText("My lists").assertDoesNotExist()
    }

    @Test
    fun `tapping a list reports its id`() {
        val clickedTaskListIds = mutableListOf<Long>()
        var newListClickCount = 0
        showContent(uiModel, onTaskListClick = { clickedTaskListIds += it }, onNewListClick = { newListClickCount++ })

        composeRule.onNodeWithText("Groceries").performClick()
        composeRule.onNodeWithText("New list", useUnmergedTree = true).performClick()

        assertThat(clickedTaskListIds).containsExactly(5L)
        assertThat(newListClickCount).isEqualTo(1)
    }

    private fun showContent(
        uiModel: ListsHomeUiModel?,
        onTaskListClick: (Long) -> Unit = {},
        onNewListClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            WaypointTheme {
                ListsHomeContent(
                    uiModel = uiModel,
                    onInboxClick = {},
                    onTodayClick = {},
                    onTaskListClick = onTaskListClick,
                    onNewListClick = onNewListClick,
                )
            }
        }
    }
}
