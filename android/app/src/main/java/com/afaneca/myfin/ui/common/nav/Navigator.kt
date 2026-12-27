package com.afaneca.myfin.ui.common.nav

import androidx.navigation3.runtime.NavKey
import kotlin.collections.last
import kotlin.collections.removeLastOrNull

/**
 * Handles navigation events (forward and back) by updating the navigation state.
 */
class Navigator(val state: NavigationState) {
    fun reset(route: NavKey) {
        require(route in state.backStacks)
        state.backStacks.values.forEach { it.clear() }
        state.backStacks.getValue(route).add(route)
        state.startRoute = route
        state.topLevelRoute = route
        state.generation++
    }

    fun navigate(
        route: NavKey,
        removeCurrentFromBackStack: Boolean = false,
        forceAdd: Boolean = false
    ) {
        if (removeCurrentFromBackStack) {
            state.backStacks[state.topLevelRoute]?.removeLastOrNull()
        }
        if (!forceAdd && route in state.backStacks.keys) {
            // This is a top level route, just switch to it.
            if(state.backStacks[route]?.isEmpty() == true){
                state.backStacks[route]?.add(route)
            }
            state.topLevelRoute = route
        } else {
            state.backStacks[state.topLevelRoute]?.add(route)
        }
    }

    fun navigateToTopLevelRoot(route: NavKey) {
        val stack = state.backStacks.getValue(route)
        if (stack.size > 1) {
            stack.subList(1, stack.size).clear()
        }
        navigate(route)
    }

    /**
     * Opens a screen picked in the drawer. A top-level route opens at its root, even when it is already the current
     * top-level route with other screens on top. Any other screen is pushed on the current stack, unless it is already
     * there: then the screens above it are closed instead of pushing a second copy.
     */
    fun navigateFromDrawer(route: NavKey) {
        if (route in state.backStacks.keys) {
            navigateToTopLevelRoot(route)
            return
        }
        val stack = state.backStacks.getValue(state.topLevelRoute)
        val index = stack.lastIndexOf(route)
        if (index >= 0) {
            stack.subList(index + 1, stack.size).clear()
        } else {
            navigate(route)
        }
    }

    /**
     * Tries to go back in the backstack. If it can't (already at the start route), it returns false.
     * Returns true otherwise.
     */
    fun goBack(): Boolean {
        val currentStack = state.backStacks[state.topLevelRoute]
            ?: error("Stack for ${state.topLevelRoute} not found")
        val currentRoute = currentStack.last()


        return when (currentRoute) {
            state.startRoute -> {
                // If we're already at the start route, then we can't go back.
                false
            }

            state.topLevelRoute -> {
                // If we're at the base of the current route, go back to the start route stack.
                state.topLevelRoute = state.startRoute
                return true
            }

            else -> {
                val result = currentStack.removeLastOrNull()
                return result != null
            }
        }
    }
}
