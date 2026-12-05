package com.afaneca.myfin.ui.budgets

import androidx.compose.ui.test.*
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoriesScreen
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsScreen
import com.afaneca.myfin.ui.main.AppRoute
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.formatAsCurrency
import org.junit.Assert.*
import org.junit.Test

class BudgetNavigationUiTest : BudgetUiTest() {
    @Test fun editingAPlanInAFilteredDestinationRefreshesBudgetDetailsWhenGoingBack() {
        val gateway = FakeBudgetGateway()
        val details = own(gateway.detailsViewModel())
        val categories = own(gateway.categoriesViewModel())
        content {
            val backStack = rememberNavBackStack(AppRoute.BudgetDetails(42))
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                entryProvider = entryProvider {
                    entry<AppRoute.BudgetDetails> { route ->
                        BudgetDetailsScreen(route.budgetId, "EUR", {},
                            goToBudgetCategories = { expenses, id, filter ->
                                backStack.add(AppRoute.BudgetCategories(route.budgetId, expenses, id, filter))
                            }, goToTransactions = {}, viewModel = details)
                    }
                    entry<AppRoute.BudgetCategories> { route ->
                        BudgetCategoriesScreen(route.budgetId, "EUR", route.showExpenses,
                            initialCategoryId = route.categoryId, initialFilter = route.filter,
                            goBack = { backStack.removeLastOrNull() },
                            goToCategoryTransactions = { _, _, _, _, _, _ -> }, viewModel = categories)
                    }
                },
            )
        }
        compose.onNodeWithText("Over budget").performScrollTo().performClick()
        compose.onNodeWithText("Groceries").performClick()
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextReplacement("150")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("No categories in this budget").assertIsDisplayed()
        compose.onNodeWithContentDescription("Go back").performClick()
        compose.onNodeWithText("Budget details").assertExists()
        val expected = "of " + "150".toBigDecimal().formatAsCurrency("EUR", SigningBehaviour.NEGATIVE_ONLY)
        compose.onNodeWithText(expected).performScrollTo().assertIsDisplayed()
        compose.runOnIdle {
            assertEquals("150", details.mainState.value.budget?.categories?.first()?.plannedExpenses?.toPlainString())
            assertTrue(gateway.detailRequests.size >= 4)
        }
    }
}
