package com.afaneca.myfin.ui.login

import android.app.Application
import androidx.fragment.app.FragmentActivity
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BiometricAuthResult
import com.afaneca.myfin.domain.model.BiometricCredentials
import com.afaneca.myfin.testing.*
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
class SecureConnectionLoginTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun passwordLoginReportsTlsFailureWithoutNavigatingOrAuthenticating() = runTest {
        val auth = FakeAuth().apply { result = Result.Error(DomainError.SecureConnection) }
        val vm = auth.loginViewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(LoginContract.Event.UsernameUpdated(FIXTURE_USERNAME))
        vm.triggerEvent(LoginContract.Event.PasswordUpdated(FIXTURE_PASSWORD))
        vm.triggerEvent(LoginContract.Event.LoginClicked)
        runCurrent()
        assertEquals(listOf(LoginContract.Effect.ShowSecureConnectionError), effects)
        assertFalse(vm.mainState.value.isLoading)
        assertNull(auth.session)
    }

    @Test fun biometricLoginReportsTheSameTlsFailure() = runTest {
        val auth = FakeAuth().apply { result = Result.Error(DomainError.SecureConnection) }
        val bio = FakeBiometrics().apply {
            credential = BiometricCredentials(FIXTURE_USERNAME, "synthetic", "synthetic", "https://example.invalid/")
            authentication = BiometricAuthResult.Success(FIXTURE_PASSWORD)
        }
        val vm = auth.loginViewModel(bio = bio)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(LoginContract.Event.BiometricLoginClicked(FragmentActivity()))
        runCurrent()
        assertEquals(listOf(LoginContract.Effect.ShowSecureConnectionError), effects)
        assertFalse(vm.mainState.value.isLoading)
        assertNull(auth.session)
    }
}
