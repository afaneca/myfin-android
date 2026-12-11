package com.afaneca.myfin.ui.dashboard

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.BalanceDigest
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
    )

    sealed interface Event {
        data object Init : Event
        data object Refresh : Event
        data object NavigationIconClicked : Event
        data object ToolbarSettingsClicked : Event
        data object AddTransactionShortcutClicked : Event
        data object TransactionsShortcutClicked : Event
        data object AccountsShortcutClicked : Event
        data object BudgetsShortcutClicked : Event
        data object MonthBudgetClicked : Event
    }

    sealed interface Effect {
        data object OpenNavigationDrawer : Effect
        data object GoToSettings : Effect
        data object GoToAddTransaction : Effect
        data object GoToTransactions : Effect
        data object GoToAccounts : Effect
        data object GoToBudgets : Effect
        data class GoToBudgetDetails(val budgetId: Int) : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
