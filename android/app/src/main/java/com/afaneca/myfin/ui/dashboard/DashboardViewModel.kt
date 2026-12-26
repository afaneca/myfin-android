package com.afaneca.myfin.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase
import com.afaneca.myfin.domain.usecase.GetMonthBudgetSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetTransactionListByPageUseCase
import com.afaneca.myfin.domain.usecase.ObserveBalanceDigestUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getAccountsUseCase: GetAccountsUseCase,
    private val getTransactionListByPageUseCase: GetTransactionListByPageUseCase,
    private val getMonthBudgetSummaryUseCase: GetMonthBudgetSummaryUseCase,
    private val getFavoriteCategoriesUseCase: GetFavoriteCategoriesUseCase,
    private val getAnnualPlanningEnabledUseCase: GetAnnualPlanningEnabledUseCase,
    observeBalanceDigestUseCase: ObserveBalanceDigestUseCase,
) : ViewModel(), DashboardContract.ViewModel {
    private val _mainState = MutableStateFlow(DashboardContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<DashboardContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private var loadJob: Job? = null

    init {
        observeBalanceDigestUseCase()
            .onEach { balanceDigest ->
                _mainState.update { it.copy(balanceDigest = balanceDigest) }
            }
            .launchIn(viewModelScope)
    }

    override fun triggerEvent(event: DashboardContract.Event) {
        when (event) {
            DashboardContract.Event.Init -> init()
            DashboardContract.Event.Refresh -> loadDashboard(showRefreshIndicator = true)
            DashboardContract.Event.RefreshSilently -> loadDashboard()
            DashboardContract.Event.NavigationIconClicked -> {
                _effect.tryEmit(DashboardContract.Effect.OpenNavigationDrawer)
            }
            DashboardContract.Event.ToolbarSettingsClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToSettings)
            }
            DashboardContract.Event.AddTransactionClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToAddTransaction)
            }
            DashboardContract.Event.TransactionsClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToTransactions)
            }
            DashboardContract.Event.AccountsClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToAccounts)
            }
            DashboardContract.Event.BudgetsClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToBudgets)
            }
            DashboardContract.Event.YearPlanClicked -> _effect.tryEmit(
                DashboardContract.Effect.GoToBudgetYear(mainState.value.favorites?.year ?: currentYear()),
            )
            is DashboardContract.Event.FavoriteClicked -> _effect.tryEmit(
                DashboardContract.Effect.GoToYearCategory(
                    mainState.value.favorites?.year ?: currentYear(),
                    event.categoryId,
                ),
            )
            DashboardContract.Event.MonthBudgetClicked -> {
                val budgetId = mainState.value.monthBudget?.budgetId
                _effect.tryEmit(
                    if (budgetId != null) {
                        DashboardContract.Effect.GoToBudgetDetails(budgetId)
                    } else {
                        DashboardContract.Effect.GoToBudgets
                    },
                )
            }
        }
    }

    /** Runs every time the screen resumes: blocks on the first load, then reloads behind the content. */
    private fun init() {
        if (loadJob?.isActive == true) return
        val isFirstLoad = !mainState.value.isInitialized
        _mainState.update { it.copy(isInitialized = true) }
        loadDashboard(isFirstLoad = isFirstLoad)
    }

    /** Replaces any load in progress, which may have read data from before the latest change. */
    private fun loadDashboard(
        isFirstLoad: Boolean = false,
        showRefreshIndicator: Boolean = false,
    ) {
        loadJob?.cancel()
        _mainState.update {
            it.copy(
                isLoading = isFirstLoad || it.isLoading,
                isRefreshing = showRefreshIndicator || it.isRefreshing,
            )
        }
        loadJob = viewModelScope.launch { load(isFirstLoad) }
    }

    private suspend fun load(isFirstLoad: Boolean) = coroutineScope {
        val monthBudgetLoaded = async { loadMonthBudget() }
        // Favourites are stored on the device: cheap, and they only filter the month already loaded.
        launch { loadFavorites() }
        val accountsResult = async { getAccountsUseCase(Unit) }
        val transactionsResult = async {
            getTransactionListByPageUseCase(
                GetTransactionListByPageUseCase.Params(
                    page = 0,
                    pageSize = RECENT_TRANSACTION_LIMIT,
                ),
            )
        }

        val accounts = accountsResult.await()
        val transactions = transactionsResult.await()
        val hasError = accounts is Result.Error || transactions is Result.Error

        _mainState.update { state ->
            state.copy(
                isLoading = false,
                accountCount = when (accounts) {
                    is Result.Success -> accounts.data.size
                    is Result.Error -> state.accountCount
                },
                recentTransactions = when (transactions) {
                    is Result.Success -> transactions.data.results
                    is Result.Error -> state.recentTransactions
                },
            )
        }

        if (hasError) {
            _effect.tryEmit(DashboardContract.Effect.ShowGenericError())
        }

        // The budget card loads on its own so it never holds back the rest of the dashboard.
        val isMonthBudgetLoaded = monthBudgetLoaded.await()
        _mainState.update { it.copy(isRefreshing = false) }
        if (!isMonthBudgetLoaded && !hasError && !isFirstLoad) {
            _effect.tryEmit(DashboardContract.Effect.ShowGenericError())
        }
    }

    private suspend fun loadFavorites() {
        val isOn = getAnnualPlanningEnabledUseCase() == true
        val ids = if (isOn) getFavoriteCategoriesUseCase() else emptySet()
        _mainState.update { it.copy(isYearPlannerOn = isOn, favoriteIds = ids) }
    }

    private fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    /** Returns whether the budget could be loaded. */
    private suspend fun loadMonthBudget(): Boolean {
        val today = Calendar.getInstance()
        val result = getMonthBudgetSummaryUseCase(
            GetMonthBudgetSummaryUseCase.Params(
                day = today.get(Calendar.DAY_OF_MONTH),
                month = today.get(Calendar.MONTH) + 1,
                year = today.get(Calendar.YEAR),
            ),
        )
        _mainState.update { state ->
            state.copy(
                isFirstMonthBudgetLoad = false,
                monthBudget = when (result) {
                    is Result.Success -> result.data
                    is Result.Error -> state.monthBudget
                },
            )
        }
        return result.isSuccess()
    }

    private companion object {
        const val RECENT_TRANSACTION_LIMIT = 5
    }
}
