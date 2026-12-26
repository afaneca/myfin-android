package com.afaneca.myfin.ui.goals.list

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.GoalsOverview
import com.afaneca.myfin.domain.model.UserAccount
import java.math.BigDecimal
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object GoalsContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isInitialized: Boolean = false,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val showArchived: Boolean = false,
        val isSearchOpen: Boolean = false,
        val query: String = "",
        val overview: GoalsOverview? = null,
        val accounts: Map<Int, UserAccount> = emptyMap(),
    ) {
        /** Active goals, or archived ones when [showArchived], in the order the API returns them. */
        val goals: List<Goal>
            get() = overview?.goals.orEmpty().filter { it.isArchived == showArchived }

        val visibleGoals: List<Goal>
            get() {
                val normalizedQuery = query.trim()
                if (normalizedQuery.isBlank()) return goals
                return goals.filter { it.name.contains(normalizedQuery, ignoreCase = true) }
            }

        val savedTotal: BigDecimal
            get() = goals.fold(BigDecimal.ZERO) { total, goal -> total + goal.currentlyFundedAmount }
    }

    sealed interface Event {
        data object Init : Event
        /** The screen came back into view, such as after saving a goal. */
        data object Resumed : Event
        data object Refresh : Event
        data object NavigationIconClicked : Event
        data object SearchClicked : Event
        data class QueryUpdated(val query: String) : Event
        data object ClearQueryClicked : Event
        data object ShowArchivedToggled : Event
        data class GoalClicked(val goal: Goal) : Event
        data object AddGoalClicked : Event
    }

    sealed interface Effect {
        data object OpenNavigationDrawer : Effect
        data class GoToGoal(val goalId: Int) : Effect
        data object GoToNewGoal : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
