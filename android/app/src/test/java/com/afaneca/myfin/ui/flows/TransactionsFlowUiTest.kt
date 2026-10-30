package com.afaneca.myfin.ui.flows

import androidx.compose.ui.test.*
import android.os.Looper
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import com.afaneca.myfin.testing.*
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.ui.transactions.list.TransactionListScreen
import com.afaneca.myfin.ui.transactions.add.AddTransactionScreen
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.*
import org.junit.Test

class TransactionsFlowUiTest : ComposeFlowTest() {
    private fun list(gateway: FakeTransactions, edit: (Transaction) -> Unit = {}, add: () -> Unit = {}) {
        val vm = own(gateway.listViewModel())
        content { TransactionListScreen(vm, {}, {}, add, emptyFlow(), edit) }
    }

    @Test fun rowDetailsEditTheSelectedTransaction() {
        var edited: Transaction? = null
        list(FakeTransactions(), { edited = it })
        compose.onNodeWithText("Weekly shopping").performClick()
        compose.onNodeWithText("Edit").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, edited?.transactionId) }
    }

    @Test fun cancellingDeletePreservesTheTransaction() {
        val gateway = FakeTransactions()
        list(gateway)
        compose.onNodeWithText("Weekly shopping").performClick()
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        compose.onNodeWithText("Delete transaction?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.runOnIdle { assertTrue(gateway.deletions.isEmpty()) }
    }

    @Test fun confirmedDeletionRefreshesTheList() {
        val gateway = FakeTransactions()
        list(gateway)
        compose.onNodeWithText("Weekly shopping").performClick()
        compose.onNodeWithText("Delete").performScrollTo().performClick()
        val dialog = isDialog() and hasAnyDescendant(hasText("Delete transaction?"))
        compose.onNode(hasText("Delete") and hasAnyAncestor(dialog)).performClick()
        compose.onNodeWithText("Weekly shopping").assertDoesNotExist()
        compose.onNode(hasText("Lunch") and !hasSetTextAction()).assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(1), gateway.deletions) }
    }

    @Test fun addButtonOpensTheTransactionFormDestination() {
        var adds = 0
        list(FakeTransactions(), add = { adds++ })
        compose.onNodeWithContentDescription("Add transaction").performClick()
        compose.runOnIdle { assertEquals(1, adds) }
    }

    @Test fun invalidAmountCannotBeSubmitted() {
        val gateway = FakeTransactions()
        val vm = own(gateway.formViewModel())
        content { AddTransactionScreen(vm, {}, {}) }
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("0")
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.runOnIdle { assertTrue(gateway.writes.isEmpty()) }
    }

    @Test fun changedTransactionRequiresDiscardConfirmation() {
        val gateway = FakeTransactions()
        val vm = own(gateway.formViewModel())
        var backs = 0
        content { AddTransactionScreen(vm, {}, { backs++ }) }
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("12.50")
        compose.onNodeWithContentDescription("Cancel").performClick()
        compose.onNodeWithText("Discard transaction?").assertIsDisplayed()
        compose.onNodeWithText("Discard").performClick()
        compose.runOnIdle { assertEquals(1, backs); assertTrue(gateway.writes.isEmpty()) }
    }

    @Test fun editingRestoresFieldsAndSavesTheOriginalId() {
        val gateway = FakeTransactions()
        val vm = own(gateway.formViewModel())
        var saved: Boolean? = null
        content { AddTransactionScreen(vm, { saved = it }, {}, gateway.items.first()) }
        compose.onNodeWithText("Edit transaction").assertIsDisplayed()
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals(true, saved)
            assertEquals(1, gateway.writes.single().id)
            assertEquals(gateway.items.first().amount, gateway.writes.single().amount)
        }
    }

    @Test fun searchRequestsFilteredResultsAndClearRestoresTheList() {
        val gateway = FakeTransactions()
        list(gateway)
        compose.onNode(hasSetTextAction()).performTextInput("Lunch")
        compose.runOnIdle { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600)) }
        compose.waitUntil(5_000) { gateway.pages.lastOrNull()?.query == "Lunch" }
        compose.onNode(hasText("Lunch") and !hasSetTextAction()).assertIsDisplayed()
        compose.onNodeWithText("Weekly shopping").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.runOnIdle { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600)) }
        compose.waitUntil(5_000) { gateway.pages.lastOrNull()?.query == "" }
        compose.onNodeWithText("Weekly shopping").assertIsDisplayed()
    }

    @Test fun createExpenseSelectsTheSenderAndSaves() = create("Expense", 1, null)
    @Test fun createIncomeSelectsTheDestinationAndSaves() = create("Income", null, 2)
    @Test fun createTransferRequiresBothAccountsAndSaves() = create("Transfer", 1, 2)

    private fun create(type: String, sender: Int?, destination: Int?) {
        val gateway = FakeTransactions()
        val vm = own(gateway.formViewModel())
        var saved: Boolean? = null
        content { AddTransactionScreen(vm, { saved = it }, {}) }
        compose.onNode(hasText(type) and hasClickAction()).performClick()
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("12.50")
        if (sender != null) {
            compose.onNodeWithText("Sender account").performScrollTo().performClick()
            compose.onNodeWithText("Everyday account").performClick()
        }
        if (destination != null) {
            compose.onNodeWithText("Destination account").performScrollTo().performClick()
            compose.onNodeWithText("Savings account").performClick()
        }
        compose.onNodeWithText("Save").assertIsEnabled().performClick()
        compose.runOnIdle {
            assertEquals(false, saved)
            val write = gateway.writes.single()
            assertNull(write.id)
            assertEquals("12.50".toBigDecimal(), write.amount)
            assertEquals(sender, write.from)
            assertEquals(destination, write.to)
        }
    }
}
