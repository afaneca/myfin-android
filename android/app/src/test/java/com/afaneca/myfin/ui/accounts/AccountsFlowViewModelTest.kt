package com.afaneca.myfin.ui.accounts

import com.afaneca.myfin.testing.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import com.afaneca.myfin.ui.accounts.AccountsContract.Event
import com.afaneca.myfin.ui.accounts.AccountsContract.Effect

@OptIn(ExperimentalCoroutinesApi::class)
class AccountsFlowViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun initializesOnceAndLoadsAllItems() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.Init); vm.triggerEvent(Event.Init)
        runCurrent()
        assertEquals(1, gateway.loads)
        assertEquals(gateway.items, vm.mainState.value.accounts)
        assertFalse(vm.mainState.value.isLoading)
    }

    @Test fun loadFailureShowsAnErrorAndRefreshCanRecover() = runTest {
        val gateway = FakeAccounts().apply { loadResponse = { Result.Error(DomainError.Network) } }
        val vm = gateway.viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init); runCurrent()
        assertFalse(vm.mainState.value.isLoading)
        assertEquals(listOf(Effect.ShowGenericError()), effects)
        gateway.loadResponse = { Result.Success(gateway.items) }
        vm.triggerEvent(Event.Refresh); runCurrent()
        assertEquals(gateway.items, vm.mainState.value.accounts)
    }

    @Test fun failedRefreshPreservesExistingContent() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.Init); runCurrent()
        gateway.loadResponse = { Result.Error(DomainError.ServerError) }
        vm.triggerEvent(Event.Refresh); runCurrent()
        assertEquals(gateway.items, vm.mainState.value.accounts)
        assertFalse(vm.mainState.value.isRefreshing)
    }

    @Test fun searchAndClearDoNotRefetchTheList() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.QueryUpdated("query"))
        assertEquals("query", vm.mainState.value.query)
        vm.triggerEvent(Event.ClearQueryClicked)
        assertEquals("", vm.mainState.value.query)
        assertEquals(1, gateway.loads)
    }

    @Test fun blankNameIsRejectedAtTheViewModelBoundary() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.AddAccountClicked)
        vm.triggerEvent(Event.EditorNameUpdated("  "))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertTrue(gateway.writes.isEmpty())
        assertTrue(effects.single() is Effect.ShowValidationError)
        assertFalse(vm.mainState.value.isSaving)
    }

    @Test fun createTrimsTheNameClosesTheEditorAndReloadsTheList() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.AddAccountClicked)
        vm.triggerEvent(Event.EditorNameUpdated("  Created item  "))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertEquals("Created item", gateway.writes.single().name)
        assertNull(vm.mainState.value.editor)
        assertEquals(3, vm.mainState.value.accounts.size)
        assertEquals(Effect.ShowAccountSaved(false), effects.last())
    }

    @Test fun editUsesTheExistingIdInsteadOfCreatingAnotherItem() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.EditAccountClicked(gateway.items.first()))
        assertTrue(vm.mainState.value.editor!!.isEditing)
        vm.triggerEvent(Event.EditorNameUpdated("Updated item"))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertEquals(1, gateway.writes.single().id)
        assertEquals(2, vm.mainState.value.accounts.size)
        assertEquals("Updated item", vm.mainState.value.accounts.first().name)
    }

    @Test fun cancellingTheEditorDoesNotWrite() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.AddAccountClicked)
        vm.triggerEvent(Event.EditorNameUpdated("Draft"))
        vm.triggerEvent(Event.DismissEditor); runCurrent()
        assertNull(vm.mainState.value.editor)
        assertTrue(gateway.writes.isEmpty())
    }

    @Test fun failedSavePreservesTheDraftAndCanBeRetried() = runTest {
        val gateway = FakeAccounts().apply { writeResult = Result.Error(DomainError.Network) }
        val vm = gateway.viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.AddAccountClicked)
        vm.triggerEvent(Event.EditorNameUpdated("Draft"))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertEquals("Draft", vm.mainState.value.editor?.name)
        assertFalse(vm.mainState.value.isSaving)
        assertEquals(listOf(Effect.ShowGenericError()), effects)
        gateway.writeResult = Result.Success(Unit)
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertNull(vm.mainState.value.editor)
        assertEquals(2, gateway.writes.size)
    }

    @Test fun cancellingDeleteDoesNotWrite() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.RemoveAccountClicked(gateway.items.first()))
        vm.triggerEvent(Event.DismissRemoveConfirmation)
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        assertTrue(gateway.deletions.isEmpty())
    }

    @Test fun confirmedDeleteRemovesOnlyTheSelectedItemAndReloads() = runTest {
        val gateway = FakeAccounts()
        val vm = gateway.viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.RemoveAccountClicked(gateway.items.first()))
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        assertEquals(listOf(1), gateway.deletions)
        assertEquals(listOf(2), vm.mainState.value.accounts.map { it.id })
        assertNull(vm.mainState.value.accountPendingDeletion)
        assertEquals(Effect.ShowAccountDeleted, effects.last())
    }

    @Test fun failedDeletePreservesTheItemAndConfirmation() = runTest {
        val gateway = FakeAccounts().apply { writeResult = Result.Error(DomainError.ServerError) }
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.RemoveAccountClicked(gateway.items.first()))
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        assertEquals(2, vm.mainState.value.accounts.size)
        assertNotNull(vm.mainState.value.accountPendingDeletion)
        assertFalse(vm.mainState.value.isDeleting)
    }

    @Test fun duplicateSaveEventsWhilePendingDoNotWriteTwice() = runTest {
        val gateway = FakeAccounts()
        val pending = CompletableDeferred<Unit>()
        gateway.beforeWrite = { pending.await() }
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.AddAccountClicked)
        vm.triggerEvent(Event.EditorNameUpdated("Draft"))
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        val count = gateway.writes.size
        pending.complete(Unit); runCurrent()
        assertEquals(1, count)
    }

    @Test fun duplicateDeleteEventsWhilePendingDoNotWriteTwice() = runTest {
        val gateway = FakeAccounts()
        val pending = CompletableDeferred<Unit>()
        gateway.beforeWrite = { pending.await() }
        val vm = gateway.viewModel()
        vm.triggerEvent(Event.RemoveAccountClicked(gateway.items.first()))
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        vm.triggerEvent(Event.ConfirmRemoveClicked); runCurrent()
        val count = gateway.deletions.size
        pending.complete(Unit); runCurrent()
        assertEquals(1, count)
    }

    @Test fun toolbarActionsEmitTheirDestinations() = runTest {
        val vm = FakeAccounts().viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.NavigationIconClicked)
        vm.triggerEvent(Event.ToolbarSettingsClicked)
        assertEquals(listOf(Effect.OpenNavigationDrawer, Effect.GoToSettings), effects)
    }
}
