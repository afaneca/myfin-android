package com.afaneca.myfin.ui.budgets

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import org.junit.Assert.*
import org.junit.Test

class BudgetListUiTest : BudgetUiTest() {
    @Test fun emptyListShowsTheEmptyStateAndSearchInputCanBeCleared() {
        val state = mutableStateOf(BudgetsContract.MainState(items = emptyList()))
        content {
            BudgetsContent(state.value, "EUR", onQueryUpdated = { state.value = state.value.copy(query = it) },
                onEndOfListReached = {}, onClearQueryClicked = { state.value = state.value.copy(query = "") },
                onRefresh = {}, onBudgetClicked = {})
        }
        compose.onNodeWithText("No budgets yet").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("missing")
        compose.onNodeWithText("No budgets match your search").assertIsDisplayed()
        compose.onNodeWithContentDescription("Clear").performClick()
        compose.onNodeWithText("No budgets yet").assertIsDisplayed()
    }

    @Test fun tappingABudgetNavigatesWithItsId() {
        val gateway = FakeBudgetGateway()
        val vm = own(gateway.listViewModel())
        var id: Int? = null
        content {
            BudgetsScreen(currency = "EUR", viewModel = vm, openNavigationDrawer = {}, goToSettings = {}, goToBudgetDetails = { id = it }, goToBudgetYear = {})
        }
        compose.onNodeWithText("Monthly plan 42").performClick()
        compose.runOnIdle { assertEquals(42, id) }
    }

    @Test fun reachingTheEndRequestsTheNextPageWithoutDuplicatingExistingItems() {
        val gateway = FakeBudgetGateway().apply {
            pageResponse = { Result.Success(FilteredResultsByPage(listOf(budget(it.page + 1, it.page + 1)), 2, 2)) }
        }
        val vm = own(gateway.listViewModel())
        content { BudgetsScreen(currency = "EUR", viewModel = vm, openNavigationDrawer = {}, goToSettings = {}, goToBudgetDetails = {}, goToBudgetYear = {}) }
        compose.waitUntil { gateway.pageRequests.size >= 2 }
        compose.runOnIdle {
            assertEquals(listOf(0, 1), gateway.pageRequests.map { it.page })
            assertEquals(listOf(1, 2), vm.mainState.value.items?.map { it.id })
        }
    }
}
