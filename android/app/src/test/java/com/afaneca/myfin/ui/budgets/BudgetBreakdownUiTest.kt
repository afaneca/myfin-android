package com.afaneca.myfin.ui.budgets

import androidx.compose.runtime.remember
import androidx.compose.ui.test.*
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownScreen
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoriesScreen
import com.afaneca.myfin.ui.main.AppRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Assert.*
import org.junit.Test

class BudgetBreakdownUiTest : BudgetUiTest() {
    private val withItems = budgetDetails(categories = listOf(budgetCategory(
        expenseItems = listOf(budgetItem("Electricity", "62.50"), budgetItem("Water", "37.50")),
    )))

    /** The categories screen with the category's sheet open, and the editor behind it as in the app. */
    private fun show(budget: BudgetDetails): FakeBudgetGateway {
        val gateway = FakeBudgetGateway().apply { storedBudget = budget }
        val categories = own(gateway.categoriesViewModel())
        val breakdown = own(gateway.breakdownViewModel())
        content {
            val backStack = rememberNavBackStack(AppRoute.BudgetCategories(42, true))
            val saved = remember { Channel<Unit>(Channel.CONFLATED) }
            val savedEvents = remember { saved.receiveAsFlow() }
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                entryProvider = entryProvider {
                    entry<AppRoute.BudgetCategories> { route ->
                        BudgetCategoriesScreen(route.budgetId, "EUR", route.showExpenses, goBack = {},
                            goToCategoryTransactions = { _, _, _, _, _, _ -> },
                            goToBreakdown = { id, name, expenses ->
                                backStack.add(AppRoute.BudgetBreakdown(route.budgetId, id, name, expenses))
                            },
                            breakdownSavedEvents = savedEvents, viewModel = categories)
                    }
                    entry<AppRoute.BudgetBreakdown> { route ->
                        BudgetBreakdownScreen(route.budgetId, route.categoryId, route.categoryName, route.showExpenses,
                            "EUR", goBack = { backStack.removeLastOrNull() }, onSaved = { saved.trySend(Unit) },
                            viewModel = breakdown)
                    }
                },
            )
        }
        compose.onNodeWithText("Groceries").performClick()
        return gateway
    }

    @Test fun splittingAPlannedAmountReturnsToTheRefreshedListOnTheSameTab() {
        val gateway = show(budgetDetails(categories = listOf(budgetCategory())))
        compose.onNodeWithContentDescription("Cancel").performClick()
        compose.onNode(hasText("Income") and hasClickAction()).performClick()
        compose.onNodeWithText("Groceries").performClick()
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNodeWithText("Split into items").performClick()

        compose.onNodeWithText("Breakdown").assertIsDisplayed()
        compose.onNodeWithText("Groceries, income").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("Item name").performTextInput("Salary")
        compose.onNodeWithText("Add item").performScrollTo().performClick()
        compose.onAllNodesWithText("Item name")[1].assertIsFocused().performTextInput("Bonus")
        compose.onAllNodesWithText("Amount")[1].performTextInput("50")
        compose.onNodeWithText("2 items").assertExists()
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithText("Planned amount updated").assertIsDisplayed()
        compose.onNodeWithText("Income categories").assertIsDisplayed()
        compose.runOnIdle {
            val category = gateway.storedBudget.categories.single()
            assertEquals("250", category.plannedIncome.toPlainString())
            assertEquals(listOf("Salary", "Bonus"), category.incomeItems.map { it.label })
            assertEquals("100", category.plannedExpenses.toPlainString())
        }
    }

    @Test fun theSheetListsTheItemsAndItsPencilOpensTheEditor() {
        show(withItems)
        compose.onNodeWithText("Electricity").assertIsDisplayed()
        compose.onNodeWithText("Water").assertIsDisplayed()
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNodeWithText("Groceries, expenses").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test fun closedBudgetsShowTheItemsWithoutAPencil() {
        show(withItems.copy(isOpen = false))
        compose.onNodeWithText("Electricity").assertIsDisplayed()
        compose.onNodeWithContentDescription("Edit").assertDoesNotExist()
    }

    @Test fun instancesWithoutItemsDoNotOfferToSplit() {
        show(budgetDetails(categories = listOf(budgetCategory(supportsItems = false))))
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNodeWithText("Save").assertIsDisplayed()
        compose.onNodeWithText("Split into items").assertDoesNotExist()
    }

    @Test fun theItemMenuReordersAndRemovesButKeepsTheLastItem() {
        show(withItems)
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onAllNodesWithContentDescription("Item options")[0].performClick()
        compose.onNodeWithText("Move up").assertIsNotEnabled()
        compose.onNodeWithText("Move down").performClick()
        compose.onNodeWithText("Save").assertIsEnabled()
        compose.onAllNodesWithContentDescription("Item options")[0].performClick()
        compose.onNodeWithText("Remove item").performClick()
        compose.onNodeWithText("Water").assertDoesNotExist()
        compose.onNodeWithText("1 item").assertExists()
        compose.onNodeWithContentDescription("Item options").performClick()
        compose.onNodeWithText("Remove item").assertIsNotEnabled()
    }

    @Test fun leavingANameBlankShowsAnErrorOnceTheFieldWasVisited() {
        show(withItems)
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNodeWithText("Electricity").performTextClearance()
        compose.onNodeWithText("Enter a name").assertDoesNotExist()
        compose.onNodeWithText("Water").performClick()
        compose.onNodeWithText("Enter a name").assertExists()
        compose.onNodeWithText("Save").assertIsNotEnabled()
    }

    @Test fun usingASingleAmountAsksFirstAndKeepsTheTotal() {
        val gateway = show(withItems)
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNodeWithText("Use a single amount").performClick()
        compose.runOnIdle { assertTrue(gateway.updates.isEmpty()) }
        compose.onNodeWithText("Remove items").performClick()
        compose.onNodeWithText("Planned amount updated").assertIsDisplayed()
        compose.runOnIdle {
            val category = gateway.storedBudget.categories.single()
            assertTrue(category.expenseItems.isEmpty())
            assertEquals(0, "100".toBigDecimal().compareTo(category.plannedExpenses))
        }
    }

    @Test fun aFailedSaveStaysInTheEditorWithTheEdits() {
        val gateway = show(withItems)
        gateway.updateResult = Result.Error(DomainError.Network)
        compose.onNodeWithContentDescription("Edit").performClick()
        compose.onNodeWithText("Electricity").performTextReplacement("Power")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Something went wrong. Please try again.").assertIsDisplayed()
        compose.onNodeWithText("Power").assertExists()
        compose.onNodeWithText("Save").assertIsEnabled()
    }
}
