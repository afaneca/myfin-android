package com.afaneca.myfin.ui.login

import android.app.Application
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.SavedStateHandle
import com.afaneca.myfin.testing.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import com.afaneca.myfin.domain.usecase.*
import com.afaneca.myfin.ui.main.MainContract
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import android.os.Looper

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class AuthFlowViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private fun credentials(vm: LoginViewModel) {
        vm.triggerEvent(LoginContract.Event.UsernameUpdated(FIXTURE_USERNAME))
        vm.triggerEvent(LoginContract.Event.PasswordUpdated(FIXTURE_PASSWORD))
    }

    @Test fun biometricLoginPassesItsSavedOriginToTheAuthenticationBoundary() = runTest {
        val auth = FakeAuth()
        val bio = FakeBiometrics().apply {
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://first.invalid/")
            authentication = BiometricAuthResult.Success(FIXTURE_PASSWORD)
        }
        val result = BiometricLoginUseCase(bio, LoginUseCase(auth, FakeAccounts()))(BiometricLoginUseCase.Params(FragmentActivity()))
        assertTrue(result is Result.Success)
        assertEquals(listOf("https://first.invalid/"), auth.expectedOrigins)
    }

    @Test fun biometricPromptCannotSubmitCredentialsAfterTheyChange() = runTest {
        val auth = FakeAuth()
        val bio = FakeBiometrics().apply {
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://first.invalid/")
            authentication = BiometricAuthResult.Success(FIXTURE_PASSWORD)
            beforeAuthentication = { credential = null }
        }
        val result = BiometricLoginUseCase(bio, LoginUseCase(auth, FakeAccounts()))(BiometricLoginUseCase.Params(FragmentActivity()))
        assertTrue(result is Result.Error)
        assertTrue(auth.attempts.isEmpty())
    }

    @Test fun instanceChangeWhileLoggedOutIsDurableWithoutANavigationEffectCollector() = runTest {
        val auth = FakeAuth()
        val vm = auth.mainViewModel()
        runCurrent()
        val initial = vm.mainState.value.sessionInvalidation
        auth.invalidation.value++
        runCurrent()
        assertFalse(vm.mainState.value.isAuthenticated)
        assertEquals(initial + 1, vm.mainState.value.sessionInvalidation)
    }

    @Test fun authenticationLossIsDurableEvenWithoutANavigationEffectCollector() = runTest {
        val auth = FakeAuth().apply { authenticated.value = true }
        val vm = auth.mainViewModel()
        runCurrent()
        assertTrue(vm.mainState.value.isAuthenticated)
        auth.authenticated.value = false
        runCurrent()
        assertFalse(vm.mainState.value.isAuthenticated)
    }

    @Test fun initializationPrefillsTheSavedUserAndReportsAvailableBiometrics() = runTest {
        val auth = FakeAuth().apply { savedUser = FIXTURE_USERNAME }
        val bio = FakeBiometrics().apply {
            available = true; enrolled = true; enabled = true
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/")
        }
        val vm = auth.loginViewModel(bio = bio)
        vm.triggerEvent(LoginContract.Event.Init(FragmentActivity())); runCurrent()
        assertEquals(FIXTURE_USERNAME, vm.mainState.value.usernameInput)
        assertTrue(vm.mainState.value.isBiometricEnabled)
        assertFalse(vm.mainState.value.isLoginButtonEnabled)
        vm.triggerEvent(LoginContract.Event.UsernameUpdated("different-user"))
        assertFalse(vm.mainState.value.isBiometricEnabled)
        vm.triggerEvent(LoginContract.Event.UsernameUpdated(FIXTURE_USERNAME))
        assertTrue(vm.mainState.value.isBiometricEnabled)
    }

    @Test fun rejectedSavedPasswordIsForgottenAndTheNextPasswordLoginOffersBiometricSetupAgain() = runTest {
        // The password was changed elsewhere, so the password saved for biometrics is now wrong.
        val auth = FakeAuth().apply { savedUser = FIXTURE_USERNAME; result = Result.Error(DomainError.Unauthorized) }
        val bio = FakeBiometrics().apply {
            available = true; enrolled = true; enabled = true
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/")
            authentication = BiometricAuthResult.Success("outdated-synthetic-password")
        }
        val vm = auth.loginViewModel(bio = bio)
        val effects = captureFlowEffects(vm.effect)
        val activity = FragmentActivity()
        vm.triggerEvent(LoginContract.Event.Init(activity)); runCurrent()
        vm.triggerEvent(LoginContract.Event.BiometricLoginClicked(activity)); runCurrent()

        assertEquals(LoginContract.Effect.ShowBiometricSavedLoginRejectedError, effects.single())
        assertEquals(1, bio.disables)
        assertNull(bio.credential)
        assertFalse(vm.mainState.value.isBiometricEnabled)

        // Logging in with the new password asks to set biometrics up again with that password.
        auth.result = Result.Success(LoginResult("synthetic-session", FIXTURE_USERNAME, 0, listOf(account()), "EUR"))
        credentials(vm)
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        assertEquals(LoginContract.Effect.GoToBiometricSetup, effects.last())
        val setup = bio.takeSetupCredentials()
        assertEquals(FIXTURE_USERNAME, setup?.username)
        assertEquals(FIXTURE_PASSWORD, setup?.password)
    }

    @Test fun biometricsAreNotOfferedWhenTheLastUserIsNotTheBiometricUser() = runTest {
        // Another user logged in with a password since biometrics were set up.
        val auth = FakeAuth().apply { savedUser = "different-user" }
        val bio = FakeBiometrics().apply {
            available = true; enrolled = true; enabled = true
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/")
            authentication = BiometricAuthResult.Success(FIXTURE_PASSWORD)
        }
        val vm = auth.loginViewModel(bio = bio)
        val activity = FragmentActivity()
        vm.triggerEvent(LoginContract.Event.Init(activity)); runCurrent()
        vm.triggerEvent(LoginContract.Event.ScreenResumed(activity)); runCurrent()
        assertEquals("different-user", vm.mainState.value.usernameInput)
        assertFalse(vm.mainState.value.isBiometricEnabled)
        assertEquals(0, bio.prompts)
        assertTrue(auth.attempts.isEmpty())
    }

    @Test fun blankCredentialsDoNotCallLogin() = runTest {
        val auth = FakeAuth()
        val vm = auth.loginViewModel()
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        vm.triggerEvent(LoginContract.Event.UsernameUpdated("  "))
        vm.triggerEvent(LoginContract.Event.PasswordUpdated(FIXTURE_PASSWORD))
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        assertFalse(vm.mainState.value.isLoginButtonEnabled)
        assertTrue(auth.attempts.isEmpty())
    }

    @Test fun validLoginRefreshesAccountDigestAndNavigatesHome() = runTest {
        val auth = FakeAuth()
        val accounts = FakeAccounts()
        val vm = auth.loginViewModel(accounts)
        val effects = captureFlowEffects(vm.effect)
        credentials(vm)
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        assertEquals(listOf(FIXTURE_USERNAME to FIXTURE_PASSWORD), auth.attempts)
        assertNotNull(auth.session)
        assertTrue(auth.authenticated.value)
        assertEquals((auth.result as Result.Success).data.accounts, accounts.refreshedAccounts)
        assertEquals(listOf(LoginContract.Effect.GoToHome), effects)
        assertFalse(vm.mainState.value.isLoading)
    }

    @Test fun invalidCredentialsAndNetworkFailuresHaveDistinctFeedback() = runTest {
        val auth = FakeAuth().apply { result = Result.Error(DomainError.Unauthorized) }
        val vm = auth.loginViewModel()
        val effects = captureFlowEffects(vm.effect)
        credentials(vm)
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        assertEquals(LoginContract.Effect.ShowInvalidCredentialsError, effects.single())
        assertFalse(vm.mainState.value.isLoading)
        assertNull(auth.session)
        auth.result = Result.Error(DomainError.Network)
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        assertEquals(LoginContract.Effect.ShowGenericError, effects.last())
        assertFalse(vm.mainState.value.isLoading)
    }

    @Test fun duplicateLoginWhilePendingDoesNotCreateMultipleSessions() = runTest {
        val auth = FakeAuth()
        val pending = CompletableDeferred<Unit>()
        auth.beforeLogin = { pending.await() }
        val vm = auth.loginViewModel()
        credentials(vm)
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        assertTrue(vm.mainState.value.isLoading)
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        val count = auth.attempts.size
        pending.complete(Unit); runCurrent()
        assertEquals(1, count)
    }

    @Test fun firstLoginWithBiometricHardwareNavigatesToSetup() = runTest {
        val auth = FakeAuth()
        val bio = FakeBiometrics().apply { available = true; enrolled = true }
        val vm = auth.loginViewModel(bio = bio)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(LoginContract.Event.Init(FragmentActivity())); runCurrent()
        credentials(vm)
        vm.triggerEvent(LoginContract.Event.LoginClicked); runCurrent()
        assertEquals(listOf(LoginContract.Effect.GoToBiometricSetup), effects)
        assertTrue(vm.mainState.value.isFirstLogin)
    }

    @Test fun automaticBiometricAuthenticationIsAttemptedOncePerScreenInstance() = runTest {
        val auth = FakeAuth().apply { savedUser = FIXTURE_USERNAME }
        val bio = FakeBiometrics().apply {
            available = true; enrolled = true; enabled = true
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/")
            authentication = BiometricAuthResult.Cancelled
        }
        val vm = auth.loginViewModel(bio = bio)
        val effects = captureFlowEffects(vm.effect)
        val activity = FragmentActivity()
        vm.triggerEvent(LoginContract.Event.Init(activity)); runCurrent()
        vm.triggerEvent(LoginContract.Event.ScreenResumed(activity)); runCurrent()
        vm.triggerEvent(LoginContract.Event.ScreenResumed(activity)); runCurrent()
        assertEquals(1, bio.prompts)
        assertTrue(effects.isEmpty())
        assertTrue(auth.attempts.isEmpty())
        assertFalse(vm.mainState.value.isLoading)
    }

    @Test fun biometricSuccessUsesTheDecryptedCredentialAndNavigatesHome() = runTest {
        val auth = FakeAuth()
        val bio = FakeBiometrics().apply {
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/")
            authentication = BiometricAuthResult.Success(FIXTURE_PASSWORD)
        }
        val vm = auth.loginViewModel(bio = bio)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(LoginContract.Event.BiometricLoginClicked(FragmentActivity())); runCurrent()
        assertEquals(listOf(FIXTURE_USERNAME to FIXTURE_PASSWORD), auth.attempts)
        assertEquals(listOf(LoginContract.Effect.GoToHome), effects)
    }

    @Test fun biometricFailureAndMissingCredentialsUseBiometricErrorFeedback() = runTest {
        val auth = FakeAuth()
        val bio = FakeBiometrics()
        val vm = auth.loginViewModel(bio = bio)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(LoginContract.Event.BiometricLoginClicked(FragmentActivity())); runCurrent()
        assertEquals(LoginContract.Effect.ShowBiometricError, effects.single())
        bio.credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/")
        bio.authentication = BiometricAuthResult.Failure(errorCode = 7)
        vm.triggerEvent(LoginContract.Event.BiometricLoginClicked(FragmentActivity())); runCurrent()
        assertEquals(LoginContract.Effect.ShowBiometricError, effects.last())
        assertTrue(auth.attempts.isEmpty())
    }

    @Test fun logoutClearsSessionBiometricsAndNavigatesToLoginWithoutUnauthorizedFeedback() = runTest {
        val auth = FakeAuth().apply {
            session = SessionData(FIXTURE_USERNAME, "synthetic-session", "EUR")
            authenticated.value = true
        }
        val bio = FakeBiometrics().apply { enabled = true; credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/") }
        val vm = auth.mainViewModel(bio = bio)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(MainContract.Event.Init); runCurrent()
        assertTrue(effects.isEmpty())
        vm.triggerEvent(MainContract.Event.LogoutClicked); runCurrent()
        assertNull(auth.session)
        assertFalse(auth.authenticated.value)
        assertFalse(bio.enabled)
        assertNull(bio.credential)
        assertEquals(1, auth.logoutCalls)
        assertEquals(listOf(MainContract.Effect.GoToLogin), effects)
        assertFalse(vm.mainState.value.isLoading)
    }

    @Test fun unexpectedAuthenticationLossShowsUnauthorizedFeedbackAndReturnsToLogin() = runTest {
        val auth = FakeAuth().apply { session = SessionData(FIXTURE_USERNAME, "synthetic", "EUR"); authenticated.value = true }
        val vm = auth.mainViewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(MainContract.Event.Init); runCurrent()
        auth.authenticated.value = false; runCurrent()
        assertEquals(listOf(MainContract.Effect.ShowUnauthorizedError, MainContract.Effect.GoToLogin), effects)
    }

    @Test fun processDeathWithNoSessionRedirectsInsteadOfShowingAuthenticatedContent() = runTest {
        val auth = FakeAuth()
        val vm = auth.mainViewModel()
        val effects = captureFlowEffects(vm.effect)
        runCurrent(); effects.clear()
        vm.triggerEvent(MainContract.Event.Init); runCurrent()
        shadowOf(Looper.getMainLooper()).idle(); runCurrent()
        assertTrue(effects.contains(MainContract.Effect.GoToLogin))
        assertFalse(vm.mainState.value.isInitialized)
        assertFalse(vm.mainState.value.isLoading)
    }

    @Test fun accountDigestThemeAndDrawerActionsReachTheMainState() = runTest {
        val auth = FakeAuth().apply { authenticated.value = true }
        val accounts = FakeAccounts()
        val settings = FakeSettings()
        val vm = auth.mainViewModel(accounts = accounts, settings = settings)
        val effects = captureFlowEffects(vm.effect)
        runCurrent()
        settings.dynamicTheme.value = true
        accounts.digest.value = BalanceDigest(netWorth = "250".toBigDecimal())
        vm.triggerEvent(MainContract.Event.NavDrawerIconClicked); runCurrent()
        assertTrue(vm.mainState.value.useDynamicTheme)
        assertEquals("250", vm.mainState.value.balanceDigest.netWorth.toPlainString())
        assertEquals(listOf(MainContract.Effect.OpenNavigationDrawer), effects)
    }
}
