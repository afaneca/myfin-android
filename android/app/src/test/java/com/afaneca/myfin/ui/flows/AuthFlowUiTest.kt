package com.afaneca.myfin.ui.flows

import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.test.*
import com.afaneca.myfin.testing.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.ui.login.LoginScreen
import com.afaneca.myfin.ui.main.MainContract
import org.junit.Assert.*
import org.junit.Test

class AuthFlowUiTest : ComposeFlowTest() {
    private fun credentials() {
        compose.onNode(hasText("Username") and hasSetTextAction()).performTextInput(FIXTURE_USERNAME)
        compose.onNode(hasText("Password") and hasSetTextAction()).performTextInput(FIXTURE_PASSWORD)
    }

    @Test fun signInRequiresBothFieldsAndNavigatesAfterSuccess() {
        val auth = FakeAuth()
        val vm = own(auth.loginViewModel())
        var homes = 0
        content { LoginScreen(vm, { homes++ }, { _, _ -> error("Biometrics unavailable") }, {}) }
        compose.onNodeWithText("Sign in").assertIsNotEnabled()
        compose.onNode(hasText("Username") and hasSetTextAction()).performTextInput(FIXTURE_USERNAME)
        compose.onNodeWithText("Sign in").assertIsNotEnabled()
        compose.onNode(hasText("Password") and hasSetTextAction()).performTextInput(FIXTURE_PASSWORD)
        compose.onNodeWithText("Sign in").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, homes); assertTrue(auth.authenticated.value) }
    }

    @Test fun rejectedCredentialsShowFeedbackAndAllowCorrection() {
        val auth = FakeAuth().apply { result = Result.Error(DomainError.Unauthorized) }
        val vm = own(auth.loginViewModel())
        var homes = 0
        content { LoginScreen(vm, { homes++ }, { _, _ -> }, {}) }
        credentials()
        compose.onNodeWithText("Sign in").performClick()
        compose.onNodeWithText("Invalid credentials").assertIsDisplayed()
        compose.onNodeWithText("Sign in").assertIsEnabled()
        compose.runOnIdle { assertEquals(0, homes); assertNull(auth.session) }
    }

    @Test fun networkFailureKeepsCredentialsForRetry() {
        val auth = FakeAuth().apply { result = Result.Error(DomainError.Network) }
        val vm = own(auth.loginViewModel())
        content { LoginScreen(vm, {}, { _, _ -> }, {}) }
        credentials()
        compose.onNodeWithText("Sign in").performClick()
        compose.onNodeWithText("Something went wrong. Please try again.").assertIsDisplayed()
        compose.onNode(hasText("Username") and hasSetTextAction()).assertTextContains(FIXTURE_USERNAME)
        compose.onNodeWithText("Sign in").assertIsEnabled()
        compose.runOnIdle { assertNull(auth.session) }
    }

    @Test fun logoutClearsTheSessionAndAllowsAnotherLogin() {
        val auth = FakeAuth()
        val bio = FakeBiometrics()
        var login by mutableStateOf(own(auth.loginViewModel(bio = bio)))
        var signedIn by mutableStateOf(false)
        val main = own(auth.mainViewModel(bio = bio))
        // This harness supplies only the navigation host; both auth screens use their real VMs.
        content {
            LaunchedEffect(main) {
                main.effect.collect {
                    if (it == MainContract.Effect.GoToLogin) {
                        login = own(auth.loginViewModel(bio = bio))
                        signedIn = false
                    }
                }
            }
            if (signedIn) {
                TextButton(onClick = { main.triggerEvent(MainContract.Event.LogoutClicked) }) { Text("Logout") }
            } else {
                LoginScreen(login, { signedIn = true }, { _, _ -> }, {})
            }
        }
        credentials()
        compose.onNodeWithText("Sign in").performClick()
        compose.onNodeWithText("Logout").assertIsDisplayed().performClick()
        compose.onNodeWithText("Sign in").assertIsDisplayed()
        compose.runOnIdle {
            assertNull(auth.session)
            assertFalse(auth.authenticated.value)
            assertEquals(1, auth.logoutCalls)
            assertEquals(1, bio.disables)
        }
        compose.onNodeWithText("Sign in").assertIsNotEnabled()
        credentials()
        compose.onNodeWithText("Sign in").performClick()
        compose.onNodeWithText("Logout").assertIsDisplayed()
        compose.runOnIdle { assertEquals(2, auth.attempts.size); assertTrue(auth.authenticated.value) }
    }
}
