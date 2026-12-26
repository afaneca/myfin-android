package com.afaneca.myfin.ui.dashboard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.afaneca.myfin.domain.model.MonthBudgetCategory
import com.afaneca.myfin.testing.ComposeFlowTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YearPlanCardUiTest : ComposeFlowTest() {
    private fun category(id: Int, name: String, planned: String, spent: String) =
        MonthBudgetCategory(id, name, null, null, planned.toBigDecimal(), spent.toBigDecimal())

    @Test fun tilesNameTheMonthAndSayWhatIsLeftOrOver() {
        var opened: Int? = null
        val card = DashboardContract.FavoritesCard(
            month = 12,
            year = 2026,
            items = listOf(category(2, "Fun", "100", "130"), category(1, "Groceries", "850", "702")),
            hasFavorites = true,
        )
        content { YearPlanCard(card, "EUR", onClick = {}, onFavoriteClick = { opened = it }) }

        compose.onNodeWithText("Year Plan").assertIsDisplayed()
        compose.onNodeWithText("Favorites in December").assertIsDisplayed()
        compose.onNodeWithText("€30").assertIsDisplayed()
        compose.onNodeWithText("over budget in December").assertIsDisplayed()
        compose.onNodeWithText("€130 of €100").assertIsDisplayed()
        compose.onNodeWithText("Fun").performClick()
        compose.runOnIdle { assertEquals(2, opened) }
    }

    @Test fun withoutFavoritesTheButtonOpensTheYear() {
        var clicked = false
        val card = DashboardContract.FavoritesCard(month = 12, year = 2026, items = emptyList(), hasFavorites = false)
        content { YearPlanCard(card, "EUR", onClick = { clicked = true }, onFavoriteClick = {}) }

        compose.onNodeWithText("No favorites").assertIsDisplayed()
        compose.onNodeWithText("Choose favorites").performClick()
        compose.runOnIdle { assertTrue(clicked) }
    }
}
