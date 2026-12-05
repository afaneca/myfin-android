package com.afaneca.myfin.ui.budgets.categorytransactions

import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetCategoryTransactionsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val init = BudgetCategoryTransactionsContract.Event.Init(10, 2026, 1, TransactionType.EXPENSE)

    @Test fun loadsOnlyTheRequestedMonthCategoryAndTypeAndCachesRepeatedInit() = runTest {
        val gateway = FakeBudgetTransactionGateway()
        val vm = gateway.transactionsViewModel()
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(init)
        runCurrent()
        assertEquals(listOf(FakeBudgetTransactionGateway.Request(10, 2026, 1, TransactionType.EXPENSE)), gateway.requests)
        assertEquals(gateway.transactions, vm.mainState.value.transactions)
        vm.triggerEvent(init.copy(type = TransactionType.INCOME))
        runCurrent()
        assertEquals(TransactionType.INCOME, gateway.requests.last().type)
    }

    @Test fun failedLoadCanBeRetried() = runTest {
        val gateway = FakeBudgetTransactionGateway().apply { response = { Result.Error(DomainError.Network) } }
        val vm = gateway.transactionsViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(init)
        runCurrent()
        assertFalse(vm.mainState.value.isLoading)
        assertEquals(listOf(BudgetCategoryTransactionsContract.Effect.ShowGenericError()), effects)
        gateway.response = { Result.Success(gateway.transactions) }
        vm.triggerEvent(init)
        runCurrent()
        assertEquals(2, vm.mainState.value.transactions?.size)
    }

    @Test fun searchIsLocalAndRefreshKeepsItsQueryAndContentWhileLoading() = runTest {
        val gateway = FakeBudgetTransactionGateway()
        val vm = gateway.transactionsViewModel()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.Refresh)
        runCurrent()
        assertTrue(gateway.requests.isEmpty())
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.QueryInputUpdated("weekly"))
        assertEquals(listOf(1), vm.mainState.value.filteredTransactions.map { it.transactionId })
        val pending = CompletableDeferred<Result<List<Transaction>, DomainError>>()
        gateway.response = { pending.await() }
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.Refresh)
        runCurrent()
        assertEquals("weekly", vm.mainState.value.query)
        assertEquals(gateway.transactions, vm.mainState.value.transactions)
        pending.complete(Result.Success(gateway.transactions.take(1)))
        runCurrent()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.ClearQueryClicked)
        assertEquals("", vm.mainState.value.query)
        assertEquals(2, gateway.requests.size)
    }

    @Test fun editClosesTheSheetAndEmitsTheSelectedTransaction() = runTest {
        val vm = FakeBudgetTransactionGateway().transactionsViewModel()
        val effects = captureEffects(vm.effect)
        val transaction = budgetTransaction()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.TransactionClicked(transaction))
        assertEquals(transaction, vm.mainState.value.selectedTransaction)
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.EditTransactionClicked(transaction))
        assertNull(vm.mainState.value.selectedTransaction)
        assertEquals(listOf(BudgetCategoryTransactionsContract.Effect.GoToEditTransaction(transaction)), effects)
    }

    @Test fun cancellingDeleteDoesNotDeleteAnything() = runTest {
        val gateway = FakeBudgetTransactionGateway()
        val vm = gateway.transactionsViewModel()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.RemoveTransactionClicked(budgetTransaction()))
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.DismissRemoveConfirmation)
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.ConfirmRemoveClicked)
        runCurrent()
        assertTrue(gateway.deletions.isEmpty())
    }

    @Test fun successfulDeleteRemovesOnlyTheSelectedTransactionAndClosesTheSheet() = runTest {
        val gateway = FakeBudgetTransactionGateway()
        val vm = gateway.transactionsViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.TransactionClicked(budgetTransaction()))
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.RemoveTransactionClicked(budgetTransaction()))
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.ConfirmRemoveClicked)
        runCurrent()
        assertEquals(listOf(1), gateway.deletions)
        assertEquals(listOf(2), vm.mainState.value.transactions?.map { it.transactionId })
        assertNull(vm.mainState.value.selectedTransaction)
        assertNull(vm.mainState.value.transactionPendingDeletion)
        assertEquals(listOf(BudgetCategoryTransactionsContract.Effect.ShowTransactionDeleted), effects)
    }

    @Test fun failedDeletePreservesTheTransactionAndConfirmationForRetry() = runTest {
        val gateway = FakeBudgetTransactionGateway().apply { deleteResult = Result.Error(DomainError.Network) }
        val vm = gateway.transactionsViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.RemoveTransactionClicked(budgetTransaction()))
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.ConfirmRemoveClicked)
        runCurrent()
        assertFalse(vm.mainState.value.isDeleting)
        assertEquals(2, vm.mainState.value.transactions?.size)
        assertEquals(budgetTransaction(), vm.mainState.value.transactionPendingDeletion)
        assertEquals(listOf(BudgetCategoryTransactionsContract.Effect.ShowGenericError()), effects)
    }

    @Test fun duplicateDeleteWhilePendingDoesNotWriteTwice() = runTest {
        val gateway = FakeBudgetTransactionGateway()
        val pending = CompletableDeferred<Unit>()
        gateway.beforeDelete = { pending.await() }
        val vm = gateway.transactionsViewModel()
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.RemoveTransactionClicked(budgetTransaction()))
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.ConfirmRemoveClicked)
        runCurrent()
        vm.triggerEvent(BudgetCategoryTransactionsContract.Event.ConfirmRemoveClicked)
        runCurrent()
        val count = gateway.deletions.size
        pending.complete(Unit)
        runCurrent()
        assertEquals(1, count)
    }
}
