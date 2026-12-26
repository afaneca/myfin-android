package com.afaneca.myfin.ui.budgets.year.category

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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

    @Test fun theCurrentMonthShowsOnlyItsNameAndWhatIsLeftAndThePillSaysItIsAboutTheYear() {
        content { YearCategoryContent(state(juneSpent = "4"), "EUR", onEvent = {}) }

        compose.onNodeWithText("€20 under budget this year").assertIsDisplayed()
        compose.onNodeWithText("€40 spent of €120 this year").assertIsDisplayed()
        compose.onNodeWithText("€6 left").performScrollTo().assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText("in progress", substring = true).fetchSemanticsNodes().size)
    }

    @Test fun anOverspentCurrentMonthShowsWhatWentOverWithoutAMinus() {
        content { YearCategoryContent(state(juneSpent = "13"), "EUR", onEvent = {}) }

        compose.onNodeWithText("€3 over").performScrollTo().assertIsDisplayed()
    }

    @Test fun aYearOverItsBudgetSaysHowMuchWasOverspent() {
        content { YearCategoryContent(state(juneSpent = "4", spentYtd = "150"), "EUR", onEvent = {}) }

        compose.onNodeWithText("€30 over budget this year: €150 of €120").assertIsDisplayed()
    }
}
