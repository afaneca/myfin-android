package com.afaneca.myfin.ui.dashboard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.afaneca.myfin.domain.model.MonthBudgetSummary
import com.afaneca.myfin.testing.ComposeFlowTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config

class MonthBudgetCardUiTest : ComposeFlowTest() {
    private val clicks = mutableListOf<String>()

    @Test fun onTrackShowsWhatIsLeftAndTheDailyAmount() {
        card(planned = "1850", spent = "1214.35")

        listOf("December budget", "20 days left", "Left to spend", "€635.65", "€1,214.35", "€1,850.00",
            "€31.78 a day until the end of December").forEach { text ->
            compose.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed()
        }
        compose.onNode(hasText("December budget") and hasClickAction()).performClick()
        compose.runOnIdle { assertEquals(listOf("budget"), clicks) }
    }

    @Test fun overBudgetShowsTheOverrunWithoutADailyAmount() {
        card(planned = "1850", spent = "1986.20")

        compose.onNodeWithText("Over budget by", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("€136.20", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("a day until", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun lastDayOfTheMonthReplacesTheDayCount() {
        card(planned = "1850", spent = "1214.35", daysLeft = 0)

        compose.onNodeWithText("Last day of the month", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("a day until", substring = true, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun noBudgetLinksToTheBudgetsList() {
        card(planned = "0", spent = "0")

        compose.onNodeWithText("No budget for December").assertIsDisplayed()
        compose.onNodeWithText("Go to budgets").performClick()
        compose.runOnIdle { assertEquals(listOf("budgets"), clicks) }
    }

    @Test fun spendingWithNothingPlannedShowsNoBudgetInsteadOfOverBudget() {
        card(planned = "0", spent = "75")

        compose.onNodeWithText("No budget for December").assertIsDisplayed()
        compose.onNodeWithText("Over budget by", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test @Config(qualifiers = "pt-rPT") fun portugueseUsesTheMonthNameInsideTheSentence() {
        card(planned = "1850", spent = "1214.35", daysLeft = 1)

        compose.onNodeWithText("Orçamento de dezembro", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Falta 1 dia", useUnmergedTree = true).assertIsDisplayed()
    }

    private fun card(planned: String, spent: String, daysLeft: Int = 20) = content {
        MonthBudgetCard(
            summary = MonthBudgetSummary(
                month = 12, year = 2026, daysLeft = daysLeft,
                planned = planned.toBigDecimal(), spent = spent.toBigDecimal(),
            ),
            currency = "EUR",
            onClick = { clicks += "budget" },
            onGoToBudgetsClick = { clicks += "budgets" },
        )
    }
}
