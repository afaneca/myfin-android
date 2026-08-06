package com.afaneca.myfin.ui.budgets

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.Budget
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object BudgetsContract {
    const val DEFAULT_PAGE_SIZE = 5

    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isInitialized: Boolean = false,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val isLoadingAdditionalPage: Boolean = false,
        val page: Int = 0,
        val query: String = "",
        val canRequestMoreItems: Boolean = false,
        val items: List<Budget>? = null,
    ) {
        val shouldShowEmptyState: Boolean
            get() = items?.isEmpty() == true && !isLoading && !isRefreshing
    }

    sealed interface Event {
        data object Init : Event
        data object Refresh : Event
        data object NavigationIconClicked : Event
        data object ToolbarSettingsClicked : Event
        data class QueryInputUpdated(val query: String) : Event
        data object ClearQueryClicked : Event
        data object EndOfListReached : Event
    }

    sealed interface Effect {
        data object OpenNavigationDrawer : Effect
        data object GoToSettings : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
