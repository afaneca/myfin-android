package com.afaneca.myfin.ui.budgets.year

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import org.junit.Test

class YearHeroUiTest : ComposeFlowTest() {
    @Test fun withMarginsTheTopSaysWhatIsLeftAndOverHowManyCategoriesOnTwoLines() {
        val state = BudgetYearContract.MainState(
            year = 2026,
            summary = yearSummary(
                categories = listOf(
                    yearSummaryCategory(id = 1, name = "Car", plannedYtd = "500", actualYtd = "500"),
                    yearSummaryCategory(id = 2, name = "Fun", plannedYtd = "300", actualYtd = "400"),
                ),
            ),
            plan = annualPlanDetails(
                categories = listOf(
                    annualPlanCategory(id = 1, name = "Car", pace = AnnualPlanPace.GREEN, freeNow = "400", spentYtd = "400"),
                    annualPlanCategory(id = 2, name = "Fun", pace = AnnualPlanPace.RED, freeNow = "100", spentYtd = "600"),
                ),
            ),
            thisYear = 2026,
            thisMonth = 6,
        )
        content { BudgetYearContent(uiState = state, currency = "EUR", onEvent = {}) }

        compose.onNodeWithText("2026").assertIsDisplayed()
        compose.onNodeWithText("€1,700").assertIsDisplayed()
        compose.onNodeWithText("left until December").assertIsDisplayed()
        compose.onNodeWithText("in 2 categories with a margin").assertIsDisplayed()
        compose.onNodeWithText("1 below plan").assertIsDisplayed()
    }
}
