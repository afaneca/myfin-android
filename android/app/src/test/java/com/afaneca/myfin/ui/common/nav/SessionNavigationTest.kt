package com.afaneca.myfin.ui.common.nav

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.afaneca.myfin.ui.main.AppRoute
import org.junit.Assert.*
import org.junit.Test

class SessionNavigationTest {
    @Test fun logoutClearsEveryStackIncludingInactiveDestinationsAndPendingEditors() {
        val state = NavigationState(mutableStateOf<NavKey>(AppRoute.Home), mutableStateOf<NavKey>(AppRoute.Accounts),
            mapOf(AppRoute.Home to NavBackStack<NavKey>(AppRoute.Home),
                AppRoute.Accounts to NavBackStack<NavKey>(AppRoute.Accounts, AppRoute.Settings),
                AppRoute.Transactions to NavBackStack<NavKey>(AppRoute.Transactions, AppRoute.AddTransaction),
                AppRoute.Budgets to NavBackStack<NavKey>(AppRoute.Budgets, AppRoute.BudgetDetails(1)),
                AppRoute.Login to NavBackStack<NavKey>(AppRoute.Login)))
        val navigator = Navigator(state)
        navigator.reset(AppRoute.Login)
        assertEquals(AppRoute.Login, state.startRoute)
        assertEquals(AppRoute.Login, state.topLevelRoute)
        assertEquals(listOf(AppRoute.Login), state.backStacks.getValue(AppRoute.Login).toList())
        assertTrue(state.backStacks.filterKeys { it != AppRoute.Login }.values.all { it.isEmpty() })
        assertFalse(navigator.goBack())
        navigator.reset(AppRoute.Home)
        navigator.navigate(AppRoute.Transactions)
        assertEquals(listOf(AppRoute.Transactions), state.backStacks.getValue(AppRoute.Transactions).toList())
        assertTrue(state.backStacks.getValue(AppRoute.Accounts).isEmpty())
        assertEquals(2, state.generation)
    }
}
