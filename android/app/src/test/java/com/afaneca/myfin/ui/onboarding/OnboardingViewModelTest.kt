package com.afaneca.myfin.ui.onboarding

import androidx.lifecycle.SavedStateHandle
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.usecase.*
import com.afaneca.myfin.testing.*
import com.afaneca.myfin.ui.main.MainContract
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private fun vm(gateway: FakeOnboarding, handle: SavedStateHandle = SavedStateHandle(), settings: FakeSettings = FakeSettings()) =
        OnboardingViewModel(handle, CompleteOnboardingUseCase(gateway), SetUseDynamicThemeUseCase(settings), ObserveUseDynamicThemeUseCase(settings))
    private fun instance(vm: OnboardingViewModel, url: String = "api.example.com") {
        vm.triggerEvent(OnboardingContract.Event.Continue)
        vm.triggerEvent(OnboardingContract.Event.Continue)
        vm.triggerEvent(OnboardingContract.Event.UrlChanged(url))
    }
    @Test fun stepsRestoreAndThemeSelectionPersists() = runTest {
        val handle = SavedStateHandle()
        val settings = FakeSettings()
        val vm = vm(FakeOnboarding(), handle, settings)
        vm.triggerEvent(OnboardingContract.Event.Init); runCurrent()
        assertFalse(vm.mainState.value.useDynamicTheme)
        vm.triggerEvent(OnboardingContract.Event.Continue)
        vm.triggerEvent(OnboardingContract.Event.ThemeChanged(true)); runCurrent()
        assertTrue(settings.dynamicTheme.value)
        vm.triggerEvent(OnboardingContract.Event.Continue)
        vm.triggerEvent(OnboardingContract.Event.UrlChanged("api.example.com"))
        val restored = vm(FakeOnboarding(), handle, settings)
        assertEquals(OnboardingContract.Step.Instance, restored.mainState.value.step)
        assertEquals("api.example.com", restored.mainState.value.apiUrl)
        assertFalse(restored.mainState.value.isLoading)
        restored.triggerEvent(OnboardingContract.Event.Back)
        assertEquals(OnboardingContract.Step.Theme, restored.mainState.value.step)
    }
    @Test fun successChecksBeforeSavingAndIgnoresDuplicateTaps() = runTest {
        val gateway = FakeOnboarding()
        val pending = CompletableDeferred<Unit>()
        gateway.beforeCheck = { pending.await() }
        val vm = vm(gateway)
        val effects = captureFlowEffects(vm.effect)
        instance(vm, "  api.example.com:8443/  ")
        vm.triggerEvent(OnboardingContract.Event.Continue); runCurrent()
        assertTrue(vm.mainState.value.isLoading)
        assertFalse(vm.mainState.value.canContinue)
        assertFalse(gateway.completed)
        vm.triggerEvent(OnboardingContract.Event.Continue)
        vm.triggerEvent(OnboardingContract.Event.Back)
        pending.complete(Unit); runCurrent()
        assertEquals(listOf("https://api.example.com:8443/"), gateway.checked)
        assertEquals(gateway.checked, gateway.saved)
        assertTrue(gateway.completed)
        assertEquals(listOf(OnboardingContract.Effect.GoToLogin), effects)
        assertFalse(vm.mainState.value.isLoading)
    }
    @Test fun inaccessibleInstancePreservesDraftAndCanBeRetried() = runTest {
        val gateway = FakeOnboarding().apply { response = Result.Error(DomainError.Network) }
        val vm = vm(gateway)
        val effects = captureFlowEffects(vm.effect)
        instance(vm)
        vm.triggerEvent(OnboardingContract.Event.Continue); runCurrent()
        assertEquals(listOf(OnboardingContract.Effect.ShowConnectionError), effects)
        assertEquals("api.example.com", vm.mainState.value.apiUrl)
        assertEquals(OnboardingContract.Step.Instance, vm.mainState.value.step)
        assertTrue(gateway.saved.isEmpty())
        assertFalse(gateway.completed)
        gateway.response = Result.Success(Unit)
        vm.triggerEvent(OnboardingContract.Event.Continue); runCurrent()
        assertEquals(OnboardingContract.Effect.GoToLogin, effects.last())
    }
    @Test fun malformedAddressAndSaveFailureNeverCompleteSetup() = runTest {
        val gateway = FakeOnboarding()
        val vm = vm(gateway)
        val effects = captureFlowEffects(vm.effect)
        instance(vm, "https://")
        assertFalse(vm.mainState.value.canContinue)
        vm.triggerEvent(OnboardingContract.Event.Continue); runCurrent()
        assertEquals(OnboardingContract.Effect.ShowInvalidUrl, effects.single())
        assertTrue(gateway.checked.isEmpty())
        vm.triggerEvent(OnboardingContract.Event.UrlChanged("https://api.example.com"))
        gateway.saveResponse = Result.Error(DomainError.Unknown)
        vm.triggerEvent(OnboardingContract.Event.Continue); runCurrent()
        assertFalse(gateway.completed)
        assertEquals(OnboardingContract.Effect.ShowGenericError, effects.last())
    }
    @Test fun newInstallStartsOnboardingWithoutUnauthorizedFeedback() = runTest {
        val vm = FakeAuth().mainViewModel(onboarding = FakeOnboarding())
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(MainContract.Event.Init); runCurrent()
        assertEquals(false, vm.mainState.value.hasCompletedOnboarding)
        assertTrue(effects.isEmpty())
    }
}
