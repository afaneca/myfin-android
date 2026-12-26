package com.afaneca.myfin.ui.goals

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onAllNodesWithText
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.GoalUnallocatedFunding
import com.afaneca.myfin.domain.model.GoalsOverview
import com.afaneca.myfin.domain.model.monthlyAmountNeeded
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.testing.account
import com.afaneca.myfin.testing.goal
import com.afaneca.myfin.ui.goals.details.GoalDetailsContent
import com.afaneca.myfin.ui.goals.details.GoalDetailsContract
import com.afaneca.myfin.ui.goals.editor.GoalEditorContent
import com.afaneca.myfin.ui.goals.editor.GoalEditorContract
import com.afaneca.myfin.ui.goals.list.GoalsContent
import com.afaneca.myfin.ui.goals.list.GoalsContract
import java.math.BigDecimal
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalsUiTest : ComposeFlowTest() {
    private val opened = mutableListOf<Int>()

    private fun hasClickLabel(label: String) = SemanticsMatcher("click label is $label") {
        it.config.getOrElseNullable(SemanticsActions.OnClick) { null }?.label == label
    }

    private fun list(goals: List<Goal>) {
        val state = GoalsContract.MainState(
            isInitialized = true,
            overview = GoalsOverview(
                goals = goals,
                unallocatedTotal = BigDecimal("1240"),
                unallocatedAccounts = listOf(
                    GoalUnallocatedFunding(1, BigDecimal("1000")),
                    GoalUnallocatedFunding(2, BigDecimal("240")),
                ),
                supportsAppearance = true,
            ),
            accounts = listOf(account(), account(2, "Revolut")).associateBy { it.id },
        )
        content {
            GoalsContent(
                uiState = state,
                currency = "EUR",
                onRefresh = {},
                onQueryUpdated = {},
                onClearQueryClicked = {},
                onGoalClicked = { opened += it.id },
                onAddGoalClicked = { opened += 0 },
            )
        }
    }

    @Test fun tilesShowProgressAndOpenTheGoal() {
        list(listOf(goal(1, amount = "10000", funded = "8000"), goal(3, name = "Bike", amount = "300", funded = "300")))

        compose.onNodeWithText("€8,300", substring = true, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("saved toward 2 goals", substring = true, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("80%").assertIsDisplayed()
        compose.onNodeWithText("€8,000 of €10,000").assertIsDisplayed()
        compose.onNodeWithText("Done").assertIsDisplayed()
        compose.onNodeWithText("Bike").assertIsDisplayed()
        compose.onNodeWithText("100%").assertDoesNotExist()
        compose.onNodeWithText("€1,240 not in any goal").assertIsDisplayed()
        compose.onNodeWithText("In Everyday account and Revolut").assertIsDisplayed()

        compose.onNodeWithText("Holiday").performClick()
        compose.runOnIdle { assertEquals(listOf(1), opened) }
    }

    @Test fun theUnallocatedRowOpensItsSheet() {
        list(listOf(goal(1)))
        compose.onNodeWithText("€1,240 not in any goal").performClick()
        compose.onNodeWithText("Not in any goal yet").assertIsDisplayed()
        compose.onNodeWithText("Total").assertIsDisplayed()
    }

    @Test fun noGoalsShowsTheEmptyState() {
        list(emptyList())
        compose.onNodeWithText("No goals yet").assertIsDisplayed()
        compose.onNodeWithText("New goal").performClick()
        compose.runOnIdle { assertEquals(listOf(0), opened) }
    }

    /** Local midnight on the 15th of February, two years from now. */
    private val dueYear = Calendar.getInstance().get(Calendar.YEAR) + 2
    private val dueDate = Calendar.getInstance().apply {
        clear()
        set(dueYear, Calendar.FEBRUARY, 15)
    }.timeInMillis / 1000

    @Test fun aTileWithADueDateShowsTheMonthlyAmountUntilThatMonth() {
        val goal = goal(1, amount = "10000", funded = "2000", dueDate = dueDate)
        val monthly = monthlyAmountNeeded(goal.remainingAmount, dueDate)!!.toPlainString()
        list(listOf(goal))
        compose.onNodeWithText("€$monthly/month until Feb $dueYear").assertIsDisplayed()
    }

    private fun details(goal: Goal) {
        content {
            GoalDetailsContent(
                uiState = GoalDetailsContract.MainState(goalId = goal.id, goal = goal),
                currency = "EUR",
                onBackClicked = {},
                onEditClicked = {},
                onArchiveToggled = {},
                onDeleteClicked = {},
            )
        }
    }

    @Test fun detailsShowTheDueDateApartFromTheMonthlyAmount() {
        val goal = goal(1, amount = "10000", funded = "2000", dueDate = dueDate)
        val monthly = monthlyAmountNeeded(goal.remainingAmount, dueDate)!!
        details(goal)
        compose.onNodeWithText("Due date: February $dueYear").assertExists()
        compose.onNodeWithText("€%,d a month needed to make it".format(monthly.toInt())).assertExists()
    }

    @Test fun theMilestoneTrackSaysWhatIsLeftToTheNextMilestone() {
        details(goal(1, amount = "1000", funded = "480"))
        compose.onNodeWithText("€20 to go to 50%").assertIsDisplayed()
        compose.onNodeWithContentDescription("25%, reached").assertExists()
        compose.onNodeWithContentDescription("50%, not reached yet").assertExists()
    }

    @Test fun aFundedGoalSaysItIsReached() {
        details(goal(1, amount = "300", funded = "300"))
        compose.onNodeWithText("Goal reached!").assertIsDisplayed()
        compose.onNodeWithContentDescription("100%, reached").assertExists()
    }

    @Test fun detailsSayWhenTheDueDateHasPassed() {
        details(goal(1, amount = "10000", funded = "2000", dueDate = 1_600_000_000L))
        compose.onNodeWithText("Past the due date").assertExists()
    }

    @Test fun detailsSayWhenAGoalWithADueDateIsFunded() {
        details(goal(1, amount = "300", funded = "300", dueDate = dueDate))
        compose.onNodeWithText("Already funded").assertExists()
    }

    private fun editor(supportsAppearance: Boolean) {
        val state = GoalEditorContract.MainState(
            isInitialized = true,
            activeGoals = listOf(goal(1, name = "Holiday", priority = 50), goal(4, priority = 10)),
            accounts = listOf(account()),
            supportsAppearance = supportsAppearance,
            priority = "50",
        )
        content { GoalEditorContent(uiState = state, currency = "EUR", onEvent = {}) }
    }

    @Test fun theEditorExplainsWhereTheGoalSits() {
        editor(supportsAppearance = true)
        compose.onNodeWithText("2nd of 3, higher goes first").assertExists()
        compose.onNodeWithText("Optional. Leave empty if there is no deadline.").assertIsDisplayed()
        compose.onNodeWithText("No accounts yet. Progress shows once an account pays into this goal.")
            .assertExists()
        compose.onNodeWithText("Add goal", useUnmergedTree = true).assertExists()
        compose.onAllNodes(hasClickLabel("Change icon and colour")).assertCountEquals(1)
    }

    @Test fun thePriorityInfoButtonExplainsTheOrder() {
        editor(supportsAppearance = true)
        compose.onNodeWithContentDescription("About priority").performClick()
        compose.onNodeWithText(
            "Higher numbers get money first. With 50, this goal is 2nd of 3. " +
                "With the same number, the older goal goes first.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("With the same number", substring = true).assertDoesNotExist()
    }

    @Test fun theAccountPickerSearchesTheAccountsNotUsedYet() {
        val state = GoalEditorContract.MainState(
            isInitialized = true,
            accounts = listOf(account(), account(2, "Revolut"), account(3, "Savings")),
            funding = listOf(GoalEditorContract.FundingRow(accountId = 1, amount = "10")),
            priority = "1",
        )
        content { GoalEditorContent(uiState = state, currency = "EUR", onEvent = {}) }

        compose.onNodeWithText("Add account").performScrollTo().performClick()
        compose.onNodeWithText("Revolut").assertIsDisplayed()
        compose.onAllNodesWithText("Balance €100.50").assertCountEquals(3)
        compose.onNodeWithText("Search").performTextInput("every")
        compose.onNodeWithText("No matches found").assertIsDisplayed()
        compose.onNodeWithText("Search").performTextClearance()
        compose.onNodeWithText("Search").performTextInput("sav")
        compose.onNodeWithText("Savings").assertIsDisplayed()
        compose.onNodeWithText("Revolut").assertDoesNotExist()
    }

    @Test fun anOlderApiHasNoIconPicker() {
        editor(supportsAppearance = false)
        compose.onAllNodes(hasClickLabel("Change icon and colour")).assertCountEquals(0)
    }
}
