package com.afaneca.myfin.ui.budgets

import androidx.compose.ui.test.*
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.ui.budgets.categories.*
import org.junit.Assert.*
import org.junit.Test

class BudgetCategoriesUiTest : BudgetUiTest() {
    private fun show(gateway: FakeBudgetGateway, filter: BudgetCategoryFilter = BudgetCategoryFilter.ALL,
        navigate: (Int, Int, Int, String, String?, Boolean) -> Unit = { _, _, _, _, _, _ -> }) {
        val vm = own(gateway.categoriesViewModel())
        content {
            BudgetCategoriesScreen(42, "EUR", true, initialFilter = filter,
                goBack = {}, goToCategoryTransactions = navigate, viewModel = vm)
        }
    }

    @Test fun searchAndClearShowOnlyMatchingNonExcludedCategories() {
        show(FakeBudgetGateway())
        compose.onNodeWithText("Groceries").assertIsDisplayed()
        compose.onNodeWithText("Excluded").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextInput("groceries")
        compose.onNodeWithText("Transport").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clear").performClick()
        compose.onNodeWithText("Transport").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("missing")
        compose.onNodeWithText("No categories match your search").assertIsDisplayed()
    }

    @Test fun overBudgetFilterChangesWithTheSelectedIncomeTab() {
        show(FakeBudgetGateway(), BudgetCategoryFilter.OVER_BUDGET)
        compose.onNodeWithText("Over budget").assertIsDisplayed()
        compose.onNodeWithText("Groceries").assertIsDisplayed()
        compose.onNodeWithText("Transport").assertDoesNotExist()
        compose.onNode(hasText("Income") and hasClickAction()).performClick()
        compose.onNodeWithText("Transport").assertIsDisplayed()
        compose.onNodeWithText("Groceries").assertDoesNotExist()
    }

    @Test fun plannedAmountSaveUpdatesTheListAndRemovesCategoriesThatNoLongerMatch() {
        val gateway = FakeBudgetGateway()
        show(gateway, BudgetCategoryFilter.OVER_BUDGET)
        compose.onNodeWithText("Groceries").performClick()
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextReplacement("150.50")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("No categories in this budget").assertIsDisplayed()
        compose.runOnIdle {
            assertEquals("150.50", gateway.storedBudget.categories.first().plannedExpenses.toPlainString())
            assertEquals(1, gateway.updates.size)
        }
    }

    @Test fun cancellingTheAmountDialogDoesNotSaveOrCloseTheCategorySheet() {
        val gateway = FakeBudgetGateway()
        show(gateway)
        compose.onNodeWithText("Groceries").performClick()
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextReplacement("150")
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("View transactions").assertIsDisplayed()
        compose.runOnIdle { assertTrue(gateway.updates.isEmpty()) }
    }

    @Test fun failedSaveShowsAnErrorAndKeepsTheCategorySheetAvailableForRetry() {
        val gateway = FakeBudgetGateway().apply { updateResult = Result.Error(DomainError.Network) }
        show(gateway)
        compose.onNodeWithText("Groceries").performClick()
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextReplacement("150")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Something went wrong. Please try again.").assertIsDisplayed()
        compose.onNodeWithText("View transactions").assertIsDisplayed()
        gateway.updateResult = Result.Success(Unit)
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.runOnIdle { assertEquals(2, gateway.updates.size) }
    }

    @Test fun categoryTransactionsNavigationPreservesTheSelectedCategoryMonthAndIncomeMode() {
        var route: Triple<Int, Int, Int>? = null
        var expenses: Boolean? = null
        show(FakeBudgetGateway(), navigate = { month, year, id, _, _, mode ->
            route = Triple(month, year, id)
            expenses = mode
        })
        compose.onNode(hasText("Income") and hasClickAction()).performClick()
        compose.onNodeWithText("Transport").performClick()
        compose.onNodeWithText("View transactions").performClick()
        compose.runOnIdle {
            assertEquals(Triple(10, 2026, 2), route)
            assertEquals(false, expenses)
        }
    }
}
