package com.afaneca.myfin.ui.budgets

import androidx.compose.ui.test.*
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.ui.budgets.categorytransactions.BudgetCategoryTransactionsScreen
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.*
import org.junit.Test

class BudgetTransactionsUiTest : BudgetUiTest() {
    private fun show(gateway: FakeBudgetTransactionGateway, edit: (Transaction) -> Unit = {}) {
        val vm = own(gateway.transactionsViewModel())
        content {
            BudgetCategoryTransactionsScreen(10, 2026, 1, "Groceries", "groceries", true,
                goBack = {}, transactionAddedEvents = emptyFlow(), goToEditTransaction = edit, viewModel = vm)
        }
    }

    @Test fun searchFiltersTransactionsLocallyAndCanBeCleared() {
        val gateway = FakeBudgetTransactionGateway()
        show(gateway)
        compose.onNode(hasSetTextAction()).performTextInput("weekly")
        compose.onNodeWithText("Weekly shopping").assertIsDisplayed()
        compose.onNodeWithText("Bus ticket").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clear").performClick()
        compose.onNodeWithText("Bus ticket").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("missing")
        compose.onNodeWithText("No transactions match your search").assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, gateway.requests.size) }
    }

    @Test fun rowOpensTheSharedDetailSheetAndEditPassesTheSelectedTransaction() {
        var edited: Transaction? = null
        show(FakeBudgetTransactionGateway()) { edited = it }
        compose.onNodeWithText("Weekly shopping").performClick()
        compose.onNodeWithText("Edit").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, edited?.transactionId) }
    }

    @Test fun cancellingDeleteDoesNotWriteOrRemoveTheTransaction() {
        val gateway = FakeBudgetTransactionGateway()
        show(gateway)
        compose.onNodeWithText("Weekly shopping").performClick()
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        compose.onNodeWithText("Delete transaction?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertTrue(gateway.deletions.isEmpty()) }
        compose.onNodeWithText("Delete transaction?").assertDoesNotExist()
    }

    @Test fun confirmingDeleteRemovesTheSelectedTransaction() {
        val gateway = FakeBudgetTransactionGateway()
        show(gateway)
        compose.onNodeWithText("Weekly shopping").performClick()
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        compose.onNodeWithText("Delete transaction?").assertIsDisplayed()
        val confirmation = isDialog() and hasAnyDescendant(hasText("Delete transaction?"))
        compose.onNode(hasText("Delete") and hasAnyAncestor(confirmation)).performClick()
        compose.onNodeWithText("Weekly shopping").assertDoesNotExist()
        compose.onNodeWithText("Bus ticket").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(1), gateway.deletions) }
    }
}
