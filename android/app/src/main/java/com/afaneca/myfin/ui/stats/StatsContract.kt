package com.afaneca.myfin.ui.stats

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.domain.model.StatsDashboardData
import com.afaneca.myfin.domain.model.StatsDimension
import com.afaneca.myfin.domain.model.StatsEvolutionPoint
import com.afaneca.myfin.domain.model.StatsYearlyItem
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object StatsContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isInitialized: Boolean = false,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val isEvolutionLoading: Boolean = false,
        val balanceDigest: BalanceDigest = BalanceDigest(),
        val dashboard: StatsDashboardData? = null,
        val selectedDimension: StatsDimension = StatsDimension.CATEGORY,
        val selectedItemId: Int? = null,
        val selectedEvolution: List<StatsEvolutionPoint> = emptyList(),
    ) {
        val selectedItems: List<StatsYearlyItem>
            get() = when (selectedDimension) {
                StatsDimension.CATEGORY -> dashboard?.yearlyDistribution?.categories.orEmpty()
                StatsDimension.ENTITY -> dashboard?.yearlyDistribution?.entities.orEmpty()
                StatsDimension.TAG -> dashboard?.yearlyDistribution?.tags.orEmpty()
            }.sortedByDescending { it.expense }

        val selectedItem: StatsYearlyItem?
            get() = selectedItems.firstOrNull { it.id == selectedItemId }

        val currentMonthCategories
            get() = dashboard?.monthlyDistribution.orEmpty()
                .filter { it.expense.signum() > 0 }
                .sortedByDescending { it.expense }
    }

    sealed interface Event {
        data object Init : Event
        data object Refresh : Event
        data object NavigationIconClicked : Event
        data object ToolbarSettingsClicked : Event
        data object AddTransactionClicked : Event
        data object TransactionsClicked : Event
        data object AccountsClicked : Event
        data object BudgetsClicked : Event
        data class DimensionSelected(val dimension: StatsDimension) : Event
        data class ItemSelected(val id: Int) : Event
    }

    sealed interface Effect {
        data object OpenNavigationDrawer : Effect
        data object GoToSettings : Effect
        data object GoToAddTransaction : Effect
        data object GoToTransactions : Effect
        data object GoToAccounts : Effect
        data object GoToBudgets : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
