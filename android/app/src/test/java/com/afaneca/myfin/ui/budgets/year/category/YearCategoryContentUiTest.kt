package com.afaneca.myfin.ui.budgets.year.category

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.afaneca.myfin.domain.model.Day
import com.afaneca.myfin.domain.model.YearSummaryMonth
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class YearCategoryContentUiTest : ComposeFlowTest() {
    private fun state(juneSpent: String, spentYtd: String = "40") = YearCategoryContract.MainState(
        year = 2026,
        categoryId = 1,
        thisYear = 2026,
        thisMonth = 6,
        summary = yearSummary(
            categories = listOf(
                yearSummaryCategory(1, "Café", plannedYtd = "60", actualYtd = spentYtd).let { category ->
                    category.copy(
                        months = category.months.map {
                            if (it.month == 6) YearSummaryMonth(6, hasBudget = true, planned = money("10"), actual = money(juneSpent)) else it
                        },
                    )
                },
            ),
        ),
    )

    @Test fun theCurrentMonthShowsOnlyItsNameAndWhatIsLeftAndTheYearShowsOnce() {
        content { YearCategoryContent(state(juneSpent = "4"), "EUR", onEvent = {}) }

        compose.onNodeWithText("€20 left of €60 so far").assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText("under budget this year", substring = true).fetchSemanticsNodes().size)
        compose.onNodeWithText("€6 left").performScrollTo().assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText("in progress", substring = true).fetchSemanticsNodes().size)
    }

    @Test fun anOverspentCurrentMonthShowsWhatWentOverWithoutAMinus() {
        content { YearCategoryContent(state(juneSpent = "13"), "EUR", onEvent = {}) }

        compose.onNodeWithText("€3 over").performScrollTo().assertIsDisplayed()
    }

    @Test fun aYearOverItsBudgetSaysHowFarOverOnce() {
        content { YearCategoryContent(state(juneSpent = "4", spentYtd = "150"), "EUR", onEvent = {}) }

        compose.onNodeWithText("€90 over the €60 so far").assertIsDisplayed()
    }

    @Test fun theProgressCardShowsTheWeekMonthAndYearAndAWeekOverBudgetWithoutAPercentage() {
        val within = state(juneSpent = "4").copy(today = Day(2026, 6, 17), weekSpentByDay = mapOf(16 to money("2")))
        content { YearCategoryContent(within, "EUR", onEvent = {}) }

        compose.onNodeWithText("Spent so far").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Today").assertIsDisplayed()
        compose.onNodeWithContentDescription("This week, €2 of €4, 46%").assertIsDisplayed()
        compose.onNodeWithContentDescription("June, 40%").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("2026 so far, 67%").performScrollTo().assertIsDisplayed()
    }

    @Test fun aWeekOverItsBudgetShowsOnlyItsAmounts() {
        val over = state(juneSpent = "8").copy(today = Day(2026, 6, 17), weekSpentByDay = mapOf(16 to money("8")))
        content { YearCategoryContent(over, "EUR", onEvent = {}) }

        compose.onNodeWithContentDescription("This week, €8 of €4").performScrollTo().assertIsDisplayed()
    }

    @Test fun withoutTheWeekOnlyTheMonthAndYearShow() {
        content { YearCategoryContent(state(juneSpent = "4").copy(today = Day(2026, 6, 17)), "EUR", onEvent = {}) }

        compose.onNodeWithContentDescription("June, 40%").performScrollTo().assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithContentDescription("This week", substring = true).fetchSemanticsNodes().size)
    }
}
