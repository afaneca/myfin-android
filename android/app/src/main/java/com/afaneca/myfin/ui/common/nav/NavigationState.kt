package com.afaneca.myfin.ui.common.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer

/**
 * Create a navigation state that persists config changes and process death.
 */
@Composable
fun rememberNavigationState(
    initialStartRoute: NavKey,
    topLevelRoutes: Set<NavKey>
): NavigationState {
    val startRoute = rememberSerializable(
        initialStartRoute, topLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer())
    ) {
        mutableStateOf(initialStartRoute)
    }

    val topLevelRoute = rememberSerializable(
        initialStartRoute, topLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer())
    ) {
        mutableStateOf(startRoute.value)
    }

    val generation = rememberSaveable(initialStartRoute, topLevelRoutes) { mutableStateOf(0) }
    val backStacks = topLevelRoutes.associateWith { route ->
        rememberNavBackStack(*if (route == initialStartRoute) arrayOf(route) else emptyArray())
    }

    return remember(initialStartRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks,
            generation = generation,
        )
    }
}

/**
 * State holder for navigation state.
 *
 * @param startRoute - the start route. The user will exit the app through this route.
 * @param topLevelRoute - the current top level route
 * @param backStacks - the back stacks for each top level route
 */
class NavigationState(
    startRoute: MutableState<NavKey>,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
    generation: MutableState<Int> = mutableStateOf(0),
) {
    var generation by generation
        internal set

    var startRoute: NavKey by startRoute
    var topLevelRoute: NavKey by topLevelRoute

    val stacksInUse: List<NavKey>
        get() = if (topLevelRoute == startRoute) {
            listOf(startRoute)
        } else {
            listOf(startRoute, topLevelRoute)
        }

    val currentRoute: NavKey
        get() = backStacks[topLevelRoute]?.lastOrNull() ?: topLevelRoute
}

/**
 * Convert NavigationState into NavEntries.
 */
@Composable
fun NavigationState.toEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
    canShowEntry: (NavKey) -> Boolean = { true },
): SnapshotStateList<NavEntry<NavKey>> {
    val allowEntry by rememberUpdatedState(canShowEntry)
    val entryGeneration = generation
    val decoratedEntries = backStacks.mapValues { (_, stack) ->
        val decorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
            rememberViewModelStoreNavEntryDecorator(),
        )
        val entries = remember(stack.toList(), entryGeneration) {
            stack.map { route ->
                val entry = entryProvider(route)
                NavEntry(route, "$entryGeneration:${entry.contentKey}", entry.metadata) {
                    if (entryGeneration == generation && allowEntry(route)) entry.Content()
                }
            }
        }
        rememberDecoratedNavEntries(entries, decorators)
    }

    return stacksInUse
        .flatMap { decoratedEntries[it] ?: emptyList() }
        .toMutableStateList()
}
