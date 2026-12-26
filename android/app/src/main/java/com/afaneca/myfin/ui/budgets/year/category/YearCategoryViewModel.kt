package com.afaneca.myfin.ui.budgets.year.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.domain.model.budgetSpendByDay
import com.afaneca.myfin.domain.model.budgetIdFor
import com.afaneca.myfin.domain.usecase.CreateBudgetUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanOverviewUseCase
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetYearSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetCategoryTransactionsUseCase
import com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase
import com.afaneca.myfin.domain.usecase.GetYearBudgetsUseCase
import com.afaneca.myfin.domain.usecase.ToggleFavoriteCategoryUseCase
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.Effect
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.Event
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.MainState
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class YearCategoryViewModel @Inject constructor(
    private val getBudgetYearSummaryUseCase: GetBudgetYearSummaryUseCase,
    private val getAnnualPlanOverviewUseCase: GetAnnualPlanOverviewUseCase,
    private val getFavoriteCategoriesUseCase: GetFavoriteCategoriesUseCase,
    private val toggleFavoriteCategoryUseCase: ToggleFavoriteCategoryUseCase,
    private val getYearBudgetsUseCase: GetYearBudgetsUseCase,
    private val createBudgetUseCase: CreateBudgetUseCase,
    private val getCategoryTransactionsUseCase: GetCategoryTransactionsUseCase,
    private val getAccountsUseCase: GetAccountsUseCase,
) : ViewModel(), YearCategoryContract.ViewModel {
    private val _mainState = MutableStateFlow(MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<Effect>()
    override val effect = _effect.asSharedFlow()

    private var loadJob: Job? = null
    private var weekJob: Job? = null

    override fun triggerEvent(event: Event) {
        when (event) {
            is Event.Init -> if (mainState.value.year == 0) {
                _mainState.update { it.copy(year = event.year, categoryId = event.categoryId) }
                load()
            } else if (mainState.value.summary != null) {
                // Back from a month's budget: its figures may have changed.
                load(isRefresh = true)
            }
            Event.Retry -> load()
            Event.Refresh -> load(isRefresh = true)
            Event.BackClicked -> _effect.tryEmit(Effect.GoBack)
            Event.FavoriteToggled -> viewModelScope.launch {
                val favorites = toggleFavoriteCategoryUseCase(mainState.value.categoryId)
                _mainState.update { it.copy(favoriteIds = favorites) }
            }
            Event.PlanClicked -> _effect.tryEmit(
                Effect.GoToYearPlan(mainState.value.year, mainState.value.categoryId.takeIf { mainState.value.item?.plan != null }),
            )
            is Event.MonthClicked -> openMonth(event.month)
            is Event.CreateBudgetConfirmed -> createBudget(event.month)
        }
    }

    /** Opens the month's budget, loading the year's budgets first when they are not there yet. */
    private fun openMonth(month: Int) {
        val state = mainState.value
        if (state.busyMonth != null) return
        val budgetId = state.budgets?.budgetIdFor(state.year, month)
        when {
            budgetId != null -> _effect.tryEmit(Effect.GoToBudget(budgetId))
            state.budgets != null -> _effect.tryEmit(Effect.ConfirmCreateBudget(state.year, month))
            else -> viewModelScope.launch {
                _mainState.update { it.copy(busyMonth = month) }
                val budgets = loadBudgets()
                _mainState.update { it.copy(busyMonth = null) }
                when (val id = budgets?.budgetIdFor(state.year, month)) {
                    null -> if (budgets == null) {
                        _effect.tryEmit(Effect.ShowGenericError())
                    } else {
                        _effect.tryEmit(Effect.ConfirmCreateBudget(state.year, month))
                    }
                    else -> _effect.tryEmit(Effect.GoToBudget(id))
                }
            }
        }
    }

    private fun createBudget(month: Int) {
        val state = mainState.value
        if (state.busyMonth != null) return
        viewModelScope.launch {
            _mainState.update { it.copy(busyMonth = month) }
            val result = createBudgetUseCase(CreateBudgetUseCase.Params(month = month, year = state.year))
            // The new budget joins the list the next time it loads.
            _mainState.update { it.copy(busyMonth = null, budgets = null) }
            when (result) {
                is Result.Success -> _effect.tryEmit(Effect.GoToBudget(result.data))
                is Result.Error -> _effect.tryEmit(Effect.ShowGenericError())
            }
        }
    }

    private suspend fun loadBudgets(): List<Budget>? {
        val year = mainState.value.year
        val budgets = (getYearBudgetsUseCase(year) as? Result.Success)?.data ?: return null
        _mainState.update { if (it.year == year) it.copy(budgets = budgets) else it }
        return budgets
    }

    /**
     * This month's spending of the category day by day, for the week's bar. It loads on its own: the screen does not
     * wait for it, and if it fails only the week is left out.
     */
    private fun loadWeek() {
        val state = mainState.value
        if (state.year != state.thisYear) return
        weekJob?.cancel()
        weekJob = viewModelScope.launch {
            val year = state.thisYear
            val month = state.thisMonth
            val accounts = async { (getAccountsUseCase(Unit) as? Result.Success)?.data }
            val transactions = getCategoryTransactionsUseCase(
                GetCategoryTransactionsUseCase.Params(month, year, state.categoryId, TransactionType.EXPENSE),
            )
            val accountsById = accounts.await()?.associateBy { it.id }
            val byDay = (transactions as? Result.Success)?.data?.takeIf { accountsById != null }
                ?.budgetSpendByDay(year, month, accountsById!!)
            _mainState.update { if (it.year == year) it.copy(weekSpentByDay = byDay) else it }
        }
    }

    private fun load(isRefresh: Boolean = false) {
        val year = mainState.value.year
        loadWeek()
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _mainState.update {
                it.copy(isLoading = !isRefresh, isRefreshing = isRefresh, hasLoadFailed = false)
            }
            val summary = async { getBudgetYearSummaryUseCase(year) }
            val overview = async { getAnnualPlanOverviewUseCase(year) }
            val favorites = async { getFavoriteCategoriesUseCase() }
            // The budgets only help to open a month, so they load alongside and may fail on their own.
            val budgets = async { (getYearBudgetsUseCase(year) as? Result.Success)?.data }
            val summaryResult = summary.await()
            val plan = (overview.await() as? Result.Success)?.data?.takeIf { it.isEnabled }?.plan
            val favoriteIds = favorites.await()
            val yearBudgets = budgets.await()
            _mainState.update {
                when (summaryResult) {
                    is Result.Success -> it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        summary = summaryResult.data,
                        plan = plan,
                        favoriteIds = favoriteIds,
                        budgets = yearBudgets ?: it.budgets,
                    )
                    is Result.Error -> it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        hasLoadFailed = it.summary == null,
                        favoriteIds = favoriteIds,
                    )
                }
            }
            if (summaryResult is Result.Error && mainState.value.summary != null) {
                _effect.tryEmit(Effect.ShowGenericError())
            }
        }
    }
}
