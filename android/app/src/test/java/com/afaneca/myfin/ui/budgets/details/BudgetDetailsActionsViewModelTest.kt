package com.afaneca.myfin.ui.budgets.details

import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetDetailsActionsViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun descriptionEditorIsUnavailableBeforeLoading() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.detailsViewModel()
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionEditClicked)
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionSaveClicked)
        vm.triggerEvent(BudgetDetailsContract.Event.BudgetStatusClicked)
        runCurrent()
        assertNull(vm.mainState.value.descriptionEditor)
        assertTrue(gateway.updates.isEmpty())
        assertTrue(gateway.statusUpdates.isEmpty())
    }

    @Test fun editingAndDismissingDescriptionDoesNotSave() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.detailsViewModel()
        vm.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionEditClicked)
        assertEquals("Monthly plan", vm.mainState.value.descriptionEditor)
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionUpdated("Changed notes"))
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionDismissed)
        assertNull(vm.mainState.value.descriptionEditor)
        assertTrue(gateway.updates.isEmpty())
    }

    @Test fun successfulDescriptionSavePreservesThePlanAndRefetchesDetails() = runTest {
        val gateway = FakeBudgetGateway()
        val original = gateway.storedBudget
        val vm = gateway.detailsViewModel()
        vm.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionEditClicked)
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionUpdated("Updated notes"))
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionSaveClicked)
        runCurrent()
        assertEquals("Updated notes", gateway.updates.single().observations)
        assertEquals(original.categories, gateway.updates.single().budget.categories)
        assertEquals("Updated notes", vm.mainState.value.budget?.observations)
        assertNull(vm.mainState.value.descriptionEditor)
        assertFalse(vm.mainState.value.isSavingDescription)
        assertEquals(listOf(42, 42), gateway.detailRequests)
    }

    @Test fun failedDescriptionSavePreservesDraftAndAllowsRetry() = runTest {
        val gateway = FakeBudgetGateway().apply { updateResult = Result.Error(DomainError.Network) }
        val vm = gateway.detailsViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionEditClicked)
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionUpdated("Draft"))
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionSaveClicked)
        runCurrent()
        assertEquals("Draft", vm.mainState.value.descriptionEditor)
        assertEquals("Monthly plan", vm.mainState.value.budget?.observations)
        assertFalse(vm.mainState.value.isSavingDescription)
        assertEquals(listOf(BudgetDetailsContract.Effect.ShowGenericError()), effects)
        gateway.updateResult = Result.Success(Unit)
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionSaveClicked)
        runCurrent()
        assertNull(vm.mainState.value.descriptionEditor)
    }

    @Test fun closeAndReopenBudgetArePersistedAndRefetched() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.detailsViewModel()
        vm.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()
        vm.triggerEvent(BudgetDetailsContract.Event.BudgetStatusClicked)
        runCurrent()
        assertFalse(vm.mainState.value.budget!!.isOpen)
        vm.triggerEvent(BudgetDetailsContract.Event.BudgetStatusClicked)
        runCurrent()
        assertTrue(vm.mainState.value.budget!!.isOpen)
        assertEquals(listOf(42 to false, 42 to true), gateway.statusUpdates)
        assertEquals(3, gateway.detailRequests.size)
    }

    @Test fun failedStatusUpdateKeepsTheStatusAndReportsAnError() = runTest {
        val gateway = FakeBudgetGateway().apply { statusResult = Result.Error(DomainError.ServerError) }
        val vm = gateway.detailsViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()
        vm.triggerEvent(BudgetDetailsContract.Event.BudgetStatusClicked)
        runCurrent()
        assertTrue(vm.mainState.value.budget!!.isOpen)
        assertFalse(vm.mainState.value.isSavingStatus)
        assertEquals(listOf(BudgetDetailsContract.Effect.ShowGenericError()), effects)
    }

    @Test fun duplicateDescriptionSaveWhilePendingDoesNotWriteTwice() = runTest {
        val gateway = FakeBudgetGateway()
        val pending = CompletableDeferred<Unit>()
        gateway.beforeUpdate = { pending.await() }
        val vm = gateway.detailsViewModel()
        vm.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionEditClicked)
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionUpdated("Draft"))
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionSaveClicked)
        runCurrent()
        vm.triggerEvent(BudgetDetailsContract.Event.DescriptionSaveClicked)
        runCurrent()
        val count = gateway.updates.size
        pending.complete(Unit)
        runCurrent()
        assertEquals(1, count)
    }

    @Test fun transactionsShortcutEmitsTheMainTransactionsDestination() = runTest {
        val vm = FakeBudgetGateway().detailsViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(BudgetDetailsContract.Event.TransactionsClicked)
        assertEquals(listOf(BudgetDetailsContract.Effect.GoToTransactions), effects)
    }
}
