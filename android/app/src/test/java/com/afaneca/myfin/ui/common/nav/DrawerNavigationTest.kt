package com.afaneca.myfin.ui.common.nav

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.afaneca.myfin.ui.main.AppRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerNavigationTest {
    private fun appState(): NavigationState = NavigationState(
        startRoute = mutableStateOf<NavKey>(AppRoute.Home),
        topLevelRoute = mutableStateOf<NavKey>(AppRoute.Home),
        backStacks = mapOf(
            AppRoute.Home to NavBackStack<NavKey>(AppRoute.Home),
            AppRoute.Transactions to NavBackStack<NavKey>(),
            AppRoute.Budgets to NavBackStack<NavKey>(),
            AppRoute.Stats to NavBackStack<NavKey>(),
        ),
    )

    @Test
    fun selectingBudgetsAfterGoalsAndAGoalOpensBudgets() {
        val state = appState()
        val navigator = Navigator(state)
        navigator.navigateFromDrawer(AppRoute.Budgets)
        navigator.navigateFromDrawer(AppRoute.Goals)
        navigator.navigate(AppRoute.GoalDetails(1))
        assertTrue(navigator.goBack())
        assertEquals(AppRoute.Goals, state.currentRoute)

        navigator.navigateFromDrawer(AppRoute.Budgets)

        assertEquals(AppRoute.Budgets, state.currentRoute)
        assertEquals(listOf<NavKey>(AppRoute.Budgets), state.backStacks.getValue(AppRoute.Budgets).toList())
    }

    @Test
    fun selectingHomeAfterCategoriesOrEntitiesOpensHome() {
        listOf(AppRoute.Categories, AppRoute.Entities).forEach { screen ->
            val state = appState()
            val navigator = Navigator(state)
            navigator.navigateFromDrawer(screen)
            assertEquals(screen, state.currentRoute)

            navigator.navigateFromDrawer(AppRoute.Home)

            assertEquals(AppRoute.Home, state.currentRoute)
            assertFalse(navigator.goBack())
        }
    }

    @Test
    fun selectingTheCurrentScreenAgainDoesNotStackASecondCopy() {
        val state = appState()
        val navigator = Navigator(state)
        navigator.navigateFromDrawer(AppRoute.Goals)
        navigator.navigateFromDrawer(AppRoute.Goals)
        assertEquals(listOf<NavKey>(AppRoute.Home, AppRoute.Goals), state.backStacks.getValue(AppRoute.Home).toList())

        navigator.navigate(AppRoute.GoalDetails(1))
        navigator.navigateFromDrawer(AppRoute.Goals)

        assertEquals(AppRoute.Goals, state.currentRoute)
        assertEquals(listOf<NavKey>(AppRoute.Home, AppRoute.Goals), state.backStacks.getValue(AppRoute.Home).toList())
    }

    @Test
    fun selectingStatsFromCategoriesOpensStatsRoot() {
        val state = NavigationState(
            startRoute = mutableStateOf<NavKey>(AppRoute.Home),
            topLevelRoute = mutableStateOf<NavKey>(AppRoute.Home),
            backStacks = mapOf(
                AppRoute.Home to NavBackStack<NavKey>(AppRoute.Home),
                AppRoute.Stats to NavBackStack<NavKey>(),
            ),
        )
        val navigator = Navigator(state)

        navigator.navigateToTopLevelRoot(AppRoute.Stats)
        assertEquals(AppRoute.Stats, state.currentRoute)
        navigator.navigate(AppRoute.Categories)
        assertEquals(AppRoute.Categories, state.currentRoute)

        navigator.navigateToTopLevelRoot(AppRoute.Stats)

        assertEquals(AppRoute.Stats, state.currentRoute)
        assertTrue(navigator.goBack())
        assertEquals(AppRoute.Home, state.currentRoute)
    }
}
