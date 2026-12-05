package com.afaneca.myfin.ui.onboarding

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.*
import androidx.lifecycle.SavedStateHandle
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.usecase.*
import com.afaneca.myfin.testing.*
import org.junit.Assert.*
import org.junit.Test

class OnboardingScreenUiTest : ComposeFlowTest() {
    @Test fun welcomeThemeAndVerifiedInstanceLeadToLogin() {
        val gateway = FakeOnboarding()
        val settings = FakeSettings()
        val vm = own(OnboardingViewModel(SavedStateHandle(), CompleteOnboardingUseCase(gateway),
            SetUseDynamicThemeUseCase(settings), ObserveUseDynamicThemeUseCase(settings)))
        var login = false
        content { OnboardingScreen(goToLogin = { login = true }, viewModel = vm) }
        compose.onNodeWithText("Welcome to\nMyFin Budget").assertIsDisplayed()
        compose.onNodeWithText("Get started").performClick()
        compose.onNodeWithText("Follow phone colors").performScrollTo().performClick()
        compose.onNodeWithText("Continue").performClick()
        compose.runOnIdle { assertEquals(OnboardingContract.Step.Instance, vm.mainState.value.step) }
        compose.onNodeWithText("Connect your MyFin").assertIsDisplayed()
        compose.onNodeWithText("Connect and continue").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextInput("api.example.com")
        compose.onNodeWithText("Connect and continue").performClick()
        compose.runOnIdle {
            assertTrue(login)
            assertTrue(gateway.completed)
            assertTrue(settings.dynamicTheme.value)
        }
    }

    @Test fun demoShortcutFillsThePublicInstanceAndConnects() {
        val gateway = FakeOnboarding()
        val settings = FakeSettings()
        val vm = own(OnboardingViewModel(SavedStateHandle(mapOf("step" to 2)),
            CompleteOnboardingUseCase(gateway), SetUseDynamicThemeUseCase(settings), ObserveUseDynamicThemeUseCase(settings)))
        var login = false
        content { OnboardingScreen(goToLogin = { login = true }, viewModel = vm) }
        compose.onNodeWithText("Connect and continue").assertIsNotEnabled()
        compose.onNodeWithText("Use the demo instance").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).assertTextContains("https://api.demo.myfinbudget.com")
        compose.runOnIdle { assertTrue(gateway.checked.isEmpty()) }
        compose.onNodeWithText("Connect and continue").performClick()
        compose.runOnIdle {
            assertTrue(login)
            assertEquals(listOf("https://api.demo.myfinbudget.com/"), gateway.checked)
            assertEquals(gateway.checked, gateway.saved)
        }
    }

    @Test fun failedProbeOffersSetupGuideAndKeepsTheAddress() {
        val gateway = FakeOnboarding().apply { response = Result.Error(DomainError.Network) }
        val settings = FakeSettings()
        val vm = own(OnboardingViewModel(SavedStateHandle(mapOf("step" to 2, "apiUrl" to "api.example.com")),
            CompleteOnboardingUseCase(gateway), SetUseDynamicThemeUseCase(settings), ObserveUseDynamicThemeUseCase(settings)))
        val opened = mutableListOf<String>()
        val handler = object : UriHandler { override fun openUri(uri: String) { opened += uri } }
        content {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                OnboardingScreen(goToLogin = { fail("Failed probe cannot navigate") }, viewModel = vm)
            }
        }
        compose.onNodeWithText("Read the setup guide").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("http://myfinbudget.com/goto/wiki-initial-setup", opened.single()) }
        compose.onNodeWithText("Connect and continue").performClick()
        compose.onNodeWithText("Instance isn’t accessible").assertIsDisplayed()
        compose.onAllNodesWithText("Read the setup guide").onLast().performClick()
        compose.onNodeWithText("Review address").performClick()
        compose.onNode(hasSetTextAction()).assertTextContains("api.example.com")
        compose.runOnIdle { assertFalse(gateway.completed); assertEquals(2, opened.size) }
    }
}
