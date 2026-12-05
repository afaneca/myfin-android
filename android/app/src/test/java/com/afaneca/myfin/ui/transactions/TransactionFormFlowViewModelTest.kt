package com.afaneca.myfin.ui.transactions

import com.afaneca.myfin.testing.*
import com.afaneca.myfin.budgets.budgetTransaction
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import com.afaneca.myfin.ui.transactions.add.AddTransactionContract.Event
import com.afaneca.myfin.ui.transactions.add.AddTransactionContract.Effect
import com.afaneca.myfin.ui.transactions.add.AddTransactionViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionFormFlowViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private fun valid(vm: AddTransactionViewModel) {
        vm.triggerEvent(Event.AmountUpdated("25.50".toBigDecimal()))
        vm.triggerEvent(Event.AccountFromUpdated(account()))
    }

    @Test fun initialFormLoadsOnlyActiveAccountsAndCategoriesOnce() = runTest {
        val gateway = FakeTransactions().apply { form = form.copy(accounts = form.accounts + account(3, "Inactive").copy(status = "Inativa")) }
        val vm = gateway.formViewModel()
        vm.triggerEvent(Event.Init()); runCurrent()
        vm.triggerEvent(Event.Init()); runCurrent()
        assertEquals(1, gateway.formLoads)
        assertEquals(listOf(1, 2), vm.mainState.value.availableAccounts.map { it.id })
        assertEquals(listOf(1), vm.mainState.value.availableCategories.map { it.categoryId })
        assertEquals(TransactionType.EXPENSE, vm.mainState.value.type)
        assertFalse(vm.mainState.value.hasChanges)
        assertFalse(vm.mainState.value.isSubmitButtonEnabled)
    }

    @Test fun invalidAmountsAndMissingAccountsCannotBeSaved() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.formViewModel()
        vm.triggerEvent(Event.Init()); runCurrent()
        listOf(null, "0".toBigDecimal(), "-1".toBigDecimal()).forEach {
            vm.triggerEvent(Event.AmountUpdated(it)); vm.triggerEvent(Event.SaveClicked); runCurrent()
            assertFalse(vm.mainState.value.isSubmitButtonEnabled)
        }
        vm.triggerEvent(Event.AmountUpdated("10".toBigDecimal()))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertTrue(gateway.writes.isEmpty())
    }

    @Test fun typeChangesClearHiddenAccountsAndValidateTheCorrectDirection() = runTest {
        val vm = FakeTransactions().formViewModel()
        vm.triggerEvent(Event.Init()); runCurrent(); valid(vm)
        assertTrue(vm.mainState.value.isSubmitButtonEnabled)
        vm.triggerEvent(Event.TypeUpdated(TransactionType.INCOME))
        assertNull(vm.mainState.value.accountFrom)
        assertFalse(vm.mainState.value.isAccountFromVisible)
        assertTrue(vm.mainState.value.isAccountToVisible)
        assertFalse(vm.mainState.value.isSubmitButtonEnabled)
        vm.triggerEvent(Event.AccountToUpdated(account(2)))
        assertTrue(vm.mainState.value.isSubmitButtonEnabled)
        vm.triggerEvent(Event.TypeUpdated(TransactionType.TRANSFER))
        assertFalse(vm.mainState.value.isSubmitButtonEnabled)
        vm.triggerEvent(Event.AccountFromUpdated(account()))
        assertTrue(vm.mainState.value.isSubmitButtonEnabled)
    }

    @Test fun createForwardsAllFieldsAndNavigatesBackAsANewTransaction() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.formViewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init()); runCurrent(); valid(vm)
        vm.triggerEvent(Event.DescriptionUpdated("Groceries"))
        vm.triggerEvent(Event.CategoryUpdated(category()))
        vm.triggerEvent(Event.EntityUpdated(entity()))
        vm.triggerEvent(Event.DateUpdated(1791028800))
        vm.triggerEvent(Event.IsEssentialUpdated(true))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        val write = gateway.writes.single()
        assertNull(write.id); assertEquals("25.50", write.amount.toPlainString())
        assertEquals(1, write.from); assertNull(write.to)
        assertEquals(1, write.categoryId); assertEquals(1, write.entityId)
        assertEquals("Groceries", write.description); assertTrue(write.essential)
        assertEquals(1791028800, write.date)
        assertEquals(listOf(Effect.GoBackToList(false)), effects)
    }

    @Test fun editingRestoresSelectionsAndUpdatesTheOriginalTransactionId() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.formViewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init(budgetTransaction())); runCurrent()
        assertEquals(1, vm.mainState.value.accountFrom?.id)
        assertEquals(1, vm.mainState.value.category?.categoryId)
        assertEquals(1, vm.mainState.value.entity?.entityId)
        assertFalse(vm.mainState.value.hasChanges)
        vm.triggerEvent(Event.AmountUpdated("40".toBigDecimal()))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertEquals(1, gateway.writes.single().id)
        assertEquals(listOf(Effect.GoBackToList(true)), effects)
    }

    @Test fun failedSavePreservesFormAndReenablesRetry() = runTest {
        val gateway = FakeTransactions().apply { writeResult = Result.Error(DomainError.Network) }
        val vm = gateway.formViewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init()); runCurrent(); valid(vm)
        vm.triggerEvent(Event.DescriptionUpdated("Draft"))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertFalse(vm.mainState.value.isLoading)
        assertTrue(vm.mainState.value.isSubmitButtonEnabled)
        assertEquals("Draft", vm.mainState.value.description)
        assertEquals(listOf(Effect.ShowGenericError()), effects)
        gateway.writeResult = Result.Success(Unit)
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertEquals(2, gateway.writes.size)
    }

    @Test fun failedFormLoadEndsLoadingAndReportsError() = runTest {
        val gateway = FakeTransactions().apply { formResult = Result.Error(DomainError.ServerError) }
        val vm = gateway.formViewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init()); runCurrent()
        assertFalse(vm.mainState.value.isLoadingFormData)
        assertEquals(listOf(Effect.ShowGenericError()), effects)
    }

    @Test fun autoCategorizationUsesKnownSuggestionsAndPreservesUnknownSelections() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.formViewModel()
        vm.triggerEvent(Event.Init()); runCurrent(); valid(vm)
        vm.triggerEvent(Event.DescriptionUpdated("Shopping"))
        vm.triggerEvent(Event.AutoCategorizeClicked); runCurrent()
        assertEquals(1, vm.mainState.value.category?.categoryId)
        assertEquals(1, vm.mainState.value.entity?.entityId)
        gateway.suggestion = Result.Success(AutoCatSuggestion(999, 999))
        vm.triggerEvent(Event.AutoCategorizeClicked); runCurrent()
        assertEquals(1, vm.mainState.value.category?.categoryId)
        assertEquals(1, vm.mainState.value.entity?.entityId)
    }

    @Test fun autoCategorizationErrorsPreserveFormAndRestoreSubmit() = runTest {
        val gateway = FakeTransactions().apply { suggestion = Result.Error(DomainError.Network) }
        val vm = gateway.formViewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init()); runCurrent(); valid(vm)
        vm.triggerEvent(Event.DescriptionUpdated("Shopping"))
        vm.triggerEvent(Event.AutoCategorizeClicked); runCurrent()
        assertFalse(vm.mainState.value.isLoadingAutoCategorization)
        assertTrue(vm.mainState.value.isSubmitButtonEnabled)
        assertEquals(listOf(Effect.ShowGenericError()), effects)
    }

    @Test fun invalidAutoCategorizationInputDoesNotCallTheGateway() = runTest {
        val gateway = FakeTransactions()
        val vm = gateway.formViewModel()
        vm.triggerEvent(Event.AutoCategorizeClicked)
        vm.triggerEvent(Event.DescriptionUpdated("Shopping"))
        vm.triggerEvent(Event.AmountUpdated("0".toBigDecimal()))
        vm.triggerEvent(Event.AutoCategorizeClicked); runCurrent()
        assertEquals(0, gateway.autoCalls)
    }

    @Test fun duplicateSubmitWhilePendingDoesNotCreateTwoTransactions() = runTest {
        val gateway = FakeTransactions()
        val pending = CompletableDeferred<Unit>()
        gateway.beforeWrite = { pending.await() }
        val vm = gateway.formViewModel()
        vm.triggerEvent(Event.Init()); runCurrent(); valid(vm)
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertFalse(vm.mainState.value.isSubmitButtonEnabled)
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        val count = gateway.writes.size
        pending.complete(Unit); runCurrent()
        assertEquals(1, count)
    }
}
