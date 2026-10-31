package com.afaneca.myfin.ui.common.nav

import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.ui.main.AppRoute
import org.junit.Assert.*
import org.junit.Test

class SessionNavigationUiTest : ComposeFlowTest() {
    @Test fun privateContentIsHiddenImmediatelyWhenAuthenticationIsLost() {
        lateinit var navigator: Navigator
        val authenticated = mutableStateOf(true)
        content {
            val state = rememberNavigationState(AppRoute.Home, setOf(AppRoute.Home, AppRoute.Login))
            navigator = remember(state) { Navigator(state) }
            val provider = entryProvider<NavKey> {
                entry<AppRoute.Home> { Text("Private financial data") }
                entry<AppRoute.Login> { Text("Fresh login") }
            }
            NavDisplay(entries = state.toEntries(provider) { authenticated.value || it == AppRoute.Login },
                onBack = { navigator.goBack() })
        }
        compose.onNodeWithText("Private financial data").assertIsDisplayed()
        compose.runOnIdle { authenticated.value = false }
        compose.onNodeWithText("Private financial data").assertDoesNotExist()
        compose.runOnIdle { navigator.reset(AppRoute.Login) }
        compose.onNodeWithText("Fresh login").assertIsDisplayed()
    }

    @Test fun resettingTheSessionDisposesCachedViewModelsInEveryStack() {
        lateinit var state: NavigationState
        lateinit var navigator: Navigator
        val created = mutableListOf<CacheViewModel>()
        content {
            state = rememberNavigationState(AppRoute.Home,
                setOf(AppRoute.Home, AppRoute.Accounts, AppRoute.Transactions, AppRoute.Login))
            navigator = remember(state) { Navigator(state) }
            val provider = entryProvider<NavKey> {
                entry<AppRoute.Home> { val vm = viewModel { CacheViewModel().also { created += it } }; Text("home-${vm.hashCode()}") }
                entry<AppRoute.Accounts> { val vm = viewModel { CacheViewModel().also { created += it } }; Text("accounts-${vm.hashCode()}") }
                entry<AppRoute.Transactions> { val vm = viewModel { CacheViewModel().also { created += it } }; Text("transactions-${vm.hashCode()}") }
                entry<AppRoute.Login> { Text("login") }
            }
            NavDisplay(entries = state.toEntries(provider), onBack = { navigator.goBack() })
        }
        compose.runOnIdle { navigator.navigate(AppRoute.Accounts) }
        compose.runOnIdle { navigator.navigate(AppRoute.Transactions) }
        compose.runOnIdle { assertEquals(3, created.size); navigator.reset(AppRoute.Login) }
        compose.runOnIdle { assertTrue("Every previous session ViewModel must be cleared", created.all { it.cleared }) }
        compose.runOnIdle { navigator.reset(AppRoute.Home) }
        compose.runOnIdle { assertEquals(4, created.size); assertFalse(created.last().cleared) }
    }

    class CacheViewModel : ViewModel() {
        var cleared = false
        override fun onCleared() { cleared = true }
    }
}
