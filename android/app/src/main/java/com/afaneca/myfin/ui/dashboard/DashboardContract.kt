package com.afaneca.myfin.ui.dashboard

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.domain.model.MonthBudgetCategory
import com.afaneca.myfin.domain.model.MonthBudgetSummary
import com.afaneca.myfin.domain.model.Transaction
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object DashboardContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isInitialized: Boolean = false,
        val isLoading: Boolean = false,
        val isRefreshing: Boolean = false,
        val balanceDigest: BalanceDigest = BalanceDigest(),
        val accountCount: Int = 0,
        val recentTransactions: List<Transaction> = emptyList(),
        val monthBudget: MonthBudgetSummary? = null,
        val isFirstMonthBudgetLoad: Boolean = true,
        /** Favourite categories of the Year planner; null until they load. */
        val favoriteIds: Set<Int>? = null,
        val isYearPlannerOn: Boolean = false,
    ) {
        val favorites: FavoritesCard?
            get() = favoritesCard(monthBudget, favoriteIds, isYearPlannerOn)
    }

    /** The Year plan card: this month's favourite categories, or an invitation to pick some. */
    data class FavoritesCard(
        val month: Int,
        val year: Int,
        val items: List<MonthBudgetCategory>,
        /** Whether any category is starred, even if none has a budget this month. */
        val hasFavorites: Boolean,
    )

    sealed interface Event {
        data object Init : Event
        data object Refresh : Event
        data object RefreshSilently : Event
        data object NavigationIconClicked : Event
        data object ToolbarSettingsClicked : Event
        data object AddTransactionClicked : Event
        data object TransactionsClicked : Event
        data object AccountsClicked : Event
        data object BudgetsClicked : Event
        data object MonthBudgetClicked : Event
        data object YearPlanClicked : Event
        data class FavoriteClicked(val categoryId: Int) : Event
    }

    sealed interface Effect {
        data object OpenNavigationDrawer : Effect
        data object GoToSettings : Effect
        data object GoToAddTransaction : Effect
        data object GoToTransactions : Effect
        data object GoToAccounts : Effect
        data object GoToBudgets : Effect
        data class GoToBudgetDetails(val budgetId: Int) : Effect
        data class GoToBudgetYear(val year: Int) : Effect
        data class GoToYearCategory(val year: Int, val categoryId: Int) : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}

/**
 * Hidden while the month or the favourites load, without a budget this month (the budget card already offers one)
 * and with the Year planner off, where Year to date and its favourites are hidden too.
 */
internal fun favoritesCard(
    monthBudget: com.afaneca.myfin.domain.model.MonthBudgetSummary?,
    favoriteIds: Set<Int>?,
    isYearPlannerOn: Boolean,
): DashboardContract.FavoritesCard? {
    if (!isYearPlannerOn || monthBudget == null || favoriteIds == null || !monthBudget.hasBudget) return null
    val items = monthBudget.categories
        .filter { it.id in favoriteIds && it.hasBudget }
        .sortedByDescending { it.spentShare }
    return DashboardContract.FavoritesCard(monthBudget.month, monthBudget.year, items, favoriteIds.isNotEmpty())
}
