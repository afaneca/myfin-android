package com.afaneca.myfin.ui.transactions

import com.afaneca.myfin.testing.*
import com.afaneca.myfin.budgets.budgetTransaction
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import com.afaneca.myfin.ui.transactions.list.TransactionListContract.Event
import com.afaneca.myfin.ui.transactions.list.TransactionListContract.Effect
import com.afaneca.myfin.ui.transactions.list.TransactionListViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionListFlowViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private fun TestScope.observe(vm: TransactionListViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.mainState.collect {} }
    }

    @Test fun initialLoadIsNotDuplicatedByInitOrTheSearchDebouncer() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.listViewModel(); observe(vm)
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.Init); runCurrent()
        advanceTimeBy(500); runCurrent()
        assertEquals(1, gateway.pages.size)
        assertEquals(2, vm.mainState.value.items?.size)
        assertEquals(1, vm.mainState.value.groupedItems?.size)
    }

    @Test fun paginationAppendsAndStopsAtTheFilteredCount() = runTest {
        val gateway = FakeTransactions().apply {
            pageResponse = { Result.Success(FilteredResultsByPage(listOf(budgetTransaction(it.page + 1)), 2, 2)) }
        }
        val vm = gateway.listViewModel(); observe(vm)
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.EndOfListReached); runCurrent()
        assertEquals(listOf(1, 2), vm.mainState.value.items?.map { it.transactionId })
        assertFalse(vm.mainState.value.canRequestMoreItems)
        vm.triggerEvent(Event.EndOfListReached); runCurrent()
        assertEquals(listOf(0, 1), gateway.pages.map { it.page })
    }

    @Test fun searchIsDebouncedAndClearingRestoresTheUnfilteredList() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.listViewModel(); observe(vm)
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.QueryInputUpdated("Lunch"))
        advanceTimeBy(499)
        assertEquals(1, gateway.pages.size)
        advanceTimeBy(1); runCurrent()
        assertEquals(listOf("Lunch"), vm.mainState.value.items?.map { it.description })
        vm.triggerEvent(Event.ClearQueryClicked)
        advanceTimeBy(500); runCurrent()
        assertEquals(2, vm.mainState.value.items?.size)
        assertEquals("", gateway.pages.last().query)
    }

    @Test fun failedRefreshPreservesExistingItemsAndEndsAllLoadingStates() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.listViewModel(); observe(vm)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init); runCurrent()
        gateway.pageResponse = { Result.Error(DomainError.Network) }
        vm.triggerEvent(Event.Refresh); runCurrent()
        assertEquals(2, vm.mainState.value.items?.size)
        assertFalse(vm.mainState.value.isRefreshing)
        assertFalse(vm.mainState.value.isLoading)
        assertEquals(listOf(Effect.ShowGenericError()), effects)
    }

    @Test fun editAndToolbarActionsEmitTheirDestinations() = runTest {
        val vm = FakeTransactions().listViewModel(); observe(vm)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.TransactionClicked(budgetTransaction())); runCurrent()
        vm.triggerEvent(Event.EditTransactionClicked(budgetTransaction())); runCurrent()
        vm.triggerEvent(Event.AddTransactionClicked)
        vm.triggerEvent(Event.ToolbarSettingsClicked)
        vm.triggerEvent(Event.NavigationIconClicked)
        assertNull(vm.mainState.value.selectedTransaction)
        assertEquals(listOf(Effect.GoToEditTransaction(budgetTransaction()), Effect.GoToAddTransaction,
            Effect.GoToSettings, Effect.OpenNavigationDrawer), effects)
    }

    @Test fun deletionRequiresConfirmationAndRemovesOnlyTheConfirmedTransaction() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.listViewModel(); observe(vm)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.RemoveTransactionClicked(budgetTransaction()))
        vm.triggerEvent(Event.DismissRemoveConfirmation)
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        assertTrue(gateway.deletions.isEmpty())
        vm.triggerEvent(Event.RemoveTransactionClicked(budgetTransaction()))
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        assertEquals(listOf(2), vm.mainState.value.items?.map { it.transactionId })
        assertNull(vm.mainState.value.transactionPendingDeletion)
        assertEquals(listOf(Effect.ShowTransactionDeleted), effects)
    }

    @Test fun failedDeleteRetainsTheConfirmationAndCanBeRetried() = runTest {
        val gateway = FakeTransactions().apply { writeResult = Result.Error(DomainError.Network) }
        val vm = gateway.listViewModel(); observe(vm)
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.RemoveTransactionClicked(budgetTransaction()))
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        assertNotNull(vm.mainState.value.transactionPendingDeletion)
        assertEquals(2, vm.mainState.value.items?.size)
        assertFalse(vm.mainState.value.isDeleting)
        gateway.writeResult = Result.Success(Unit)
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        assertNull(vm.mainState.value.transactionPendingDeletion)
    }

    @Test fun duplicateDeleteWhilePendingWritesOnlyOnce() = runTest {
        val gateway = FakeTransactions()
        val pending = CompletableDeferred<Unit>()
        gateway.beforeWrite = { pending.await() }
        val vm = gateway.listViewModel(); observe(vm)
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.RemoveTransactionClicked(budgetTransaction()))
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        val count = gateway.deletions.size
        pending.complete(Unit); runCurrent()
        assertEquals(1, count)
    }
}
