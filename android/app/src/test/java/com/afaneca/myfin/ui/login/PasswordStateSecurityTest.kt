package com.afaneca.myfin.ui.login

import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import com.afaneca.myfin.data.source.InMemoryDataSource
import com.afaneca.myfin.domain.model.SessionData
import com.afaneca.myfin.testing.*
import com.afaneca.myfin.ui.main.AppRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PasswordStateSecurityTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun typingAPasswordDoesNotPutItInSavedStateAndRecreationStartsWithABlankPassword() {
        val handle = SavedStateHandle()
        val vm = FakeAuth().loginViewModel(handle = handle)
        vm.triggerEvent(LoginContract.Event.UsernameUpdated(FIXTURE_USERNAME))
        vm.triggerEvent(LoginContract.Event.PasswordUpdated(FIXTURE_PASSWORD))
        assertEquals(FIXTURE_PASSWORD, vm.mainState.value.passwordInput)
        assertFalse(handle.contains("mainState"))
        assertFalse(handle.keys().any { handle.get<Any>(it)?.toString()?.contains(FIXTURE_PASSWORD) == true })
        assertFalse(Parcelable::class.java.isAssignableFrom(LoginContract.MainState::class.java))
        val restored = SavedStateHandle(handle.keys().associateWith { handle.get<Any>(it) })
        val recreated = FakeAuth().loginViewModel(handle = restored)
        assertNull(recreated.mainState.value.passwordInput)
        assertEquals(FIXTURE_USERNAME, recreated.mainState.value.usernameInput)
        assertFalse(recreated.mainState.value.isLoginButtonEnabled)
    }

    @Test fun biometricSetupRouteContainsNoCredentials() {
        val json = kotlinx.serialization.json.Json.encodeToString(AppRoute.BiometricSetup.serializer(), AppRoute.BiometricSetup)
        assertEquals("{}", json)
        assertFalse(AppRoute.BiometricSetup.toString().contains(FIXTURE_PASSWORD))
    }

    @Test fun successfulLoginClearsTheFormPasswordBeforeEmittingNavigation() = runTest {
        val bio = FakeBiometrics().apply { available = true; enrolled = true }
        val vm = FakeAuth().loginViewModel(bio = bio)
        // The existing availability initialization is exercised by AuthFlowViewModelTest.
        vm.triggerEvent(LoginContract.Event.UsernameUpdated(FIXTURE_USERNAME))
        vm.triggerEvent(LoginContract.Event.PasswordUpdated(FIXTURE_PASSWORD))
        vm.triggerEvent(LoginContract.Event.LoginClicked)
        runCurrent()
        assertNull(vm.mainState.value.passwordInput)
    }

    @Test fun setupHandoffIsSingleUseAndCannotSurviveLogoutOrAnotherLogin() {
        val memory = InMemoryDataSource().apply {
            setSessionData(SessionData(FIXTURE_USERNAME, "synthetic", "EUR", "https://first.invalid/"))
            setAuthenticated()
        }
        val version = memory.sessionVersion
        assertTrue(memory.prepareBiometricSetup(FIXTURE_USERNAME, FIXTURE_PASSWORD, version))
        val setup = requireNotNull(memory.takeBiometricSetup())
        assertEquals(FIXTURE_PASSWORD, setup.password)
        assertEquals(version, setup.sessionVersion)
        assertNull(memory.takeBiometricSetup())
        assertTrue(memory.prepareBiometricSetup(FIXTURE_USERNAME, FIXTURE_PASSWORD, version))
        memory.clearUserData()
        assertNull(memory.takeBiometricSetup())
        memory.setSessionData(SessionData(FIXTURE_USERNAME, "new-synthetic", "EUR", "https://first.invalid/"))
        memory.setAuthenticated()
        assertFalse(memory.prepareBiometricSetup(FIXTURE_USERNAME, FIXTURE_PASSWORD, version))
        assertNull(memory.takeBiometricSetup())
    }
}
