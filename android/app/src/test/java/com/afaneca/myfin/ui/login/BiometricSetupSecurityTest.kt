package com.afaneca.myfin.ui.login

import android.app.Application
import androidx.fragment.app.FragmentActivity
import com.afaneca.myfin.data.biometric.BiometricAuthManager
import com.afaneca.myfin.domain.model.BiometricAuthResult
import com.afaneca.myfin.domain.model.BiometricCredentials
import com.afaneca.myfin.domain.model.BiometricSetupCredentials
import com.afaneca.myfin.domain.usecase.*
import com.afaneca.myfin.testing.*
import com.afaneca.myfin.ui.login.biometric.BiometricSetupContract
import com.afaneca.myfin.ui.login.biometric.BiometricSetupViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class BiometricSetupSecurityTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun restoredSetupWithoutMemoryCredentialsRequiresFreshLogin() = runTest {
        val bio = FakeBiometrics().apply { available = true; enrolled = true }
        val vm = setupViewModel(bio)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(BiometricSetupContract.Event.Init)
        runCurrent()
        assertEquals(listOf(BiometricSetupContract.Effect.GoToLogin), effects)
        assertTrue(bio.savedSetups.isEmpty())
    }

    @Test fun setupConsumesTheHandoffAndAllowsRetryWithoutPersistingCredentials() = runTest {
        val bio = prepared().apply { setupResult = BiometricAuthResult.Cancelled }
        val vm = setupViewModel(bio)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(BiometricSetupContract.Event.Init)
        runCurrent()
        assertNull(bio.pendingSetup)
        assertTrue(vm.mainState.value.isInitialized)
        vm.triggerEvent(BiometricSetupContract.Event.EnableBiometricClicked(FragmentActivity()))
        runCurrent()
        assertTrue(effects.isEmpty())
        bio.setupResult = BiometricAuthResult.EncryptionSuccess("synthetic", "synthetic")
        vm.triggerEvent(BiometricSetupContract.Event.EnableBiometricClicked(FragmentActivity()))
        runCurrent()
        assertEquals(2, bio.savedSetups.size)
        assertEquals(17L, bio.savedSetups.last().sessionVersion)
        assertEquals(FIXTURE_PASSWORD, bio.savedSetups.last().password)
        assertEquals(listOf(BiometricSetupContract.Effect.GoToHome), effects)
        vm.triggerEvent(BiometricSetupContract.Event.EnableBiometricClicked(FragmentActivity()))
        runCurrent()
        assertEquals(2, bio.savedSetups.size)
    }

    @Test fun skippingSetupDropsTheMemoryCredential() = runTest {
        val bio = prepared()
        val vm = setupViewModel(bio)
        vm.triggerEvent(BiometricSetupContract.Event.Init)
        runCurrent()
        vm.triggerEvent(BiometricSetupContract.Event.SkipClicked)
        vm.triggerEvent(BiometricSetupContract.Event.EnableBiometricClicked(FragmentActivity()))
        runCurrent()
        assertTrue(bio.savedSetups.isEmpty())
        assertNull(bio.pendingSetup)
    }

    @Test fun missingOrInvalidatedDeviceKeyAllowsPasswordLoginToOfferEnrollmentAgain() = runTest {
        val bio = FakeBiometrics().apply {
            available = true; enrolled = true; enabled = true
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/")
            authentication = BiometricAuthResult.Failure(errorCode = BiometricAuthManager.ERROR_KEY_INVALIDATED)
        }
        val vm = FakeAuth().apply { savedUser = FIXTURE_USERNAME }.loginViewModel(bio = bio)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(LoginContract.Event.Init(FragmentActivity()))
        runCurrent()
        assertTrue(vm.mainState.value.isBiometricEnabled)
        vm.triggerEvent(LoginContract.Event.BiometricLoginClicked(FragmentActivity()))
        runCurrent()
        assertFalse(vm.mainState.value.isBiometricEnabled)
        vm.triggerEvent(LoginContract.Event.PasswordUpdated(FIXTURE_PASSWORD))
        vm.triggerEvent(LoginContract.Event.LoginClicked)
        runCurrent()
        assertEquals(LoginContract.Effect.GoToBiometricSetup, effects.last())
        assertNotNull(bio.pendingSetup)
        assertNull(vm.mainState.value.passwordInput)
    }

    private fun prepared() = FakeBiometrics().apply {
        available = true; enrolled = true
        pendingSetup = BiometricSetupCredentials(FIXTURE_USERNAME, FIXTURE_PASSWORD, 17L)
    }
    private fun setupViewModel(bio: FakeBiometrics) = BiometricSetupViewModel(
        CheckLoginStatusUseCase(FakeAuth(), bio), SaveBiometricCredentialsUseCase(bio), TakeBiometricSetupCredentialsUseCase(bio))
}
