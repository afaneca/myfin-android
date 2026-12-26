package com.afaneca.myfin.ui.budgets.year

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.afaneca.myfin.domain.model.YearPhase
import com.afaneca.myfin.domain.model.YearTime
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummaryCategory
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteCategoryCardUiTest : ComposeFlowTest() {
    @Test fun anOverspentMonthLeadsThenTheYearsTotalsAndItsPill() {
        val category = yearSummaryCategory(1, "Fun", plannedYtd = "120", actualYtd = "150").let { summary ->
            summary.copy(months = summary.months.map { if (it.month == 12) it.copy(actual = money("15")) else it })
        }
        val item = YearCategoryItem(category, plan = null, isFavorite = true)
        var opened = false
        content {
            FavoriteCategoryCard(
                item = item,
                figures = item.figures(YearTime(YearPhase.RUNNING, 12)),
                year = 2026,
                currency = "EUR",
                onClick = { opened = true },
            )
        }

        compose.onNodeWithText("€5").assertIsDisplayed()
        compose.onNodeWithText("over budget in December").assertIsDisplayed()
        compose.onNodeWithText("€30 over the €120 for 2026").assertIsDisplayed()
        // Over this month's budget: no pace badge.
        compose.onAllNodesWithText("Spending fast").assertCountEquals(0)
        compose.onNodeWithText("Fun").performClick()
        compose.runOnIdle { assertTrue(opened) }
    }
}
