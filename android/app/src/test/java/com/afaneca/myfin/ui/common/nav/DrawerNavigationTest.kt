package com.afaneca.myfin.ui.common.nav

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.afaneca.myfin.ui.main.AppRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerNavigationTest {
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
