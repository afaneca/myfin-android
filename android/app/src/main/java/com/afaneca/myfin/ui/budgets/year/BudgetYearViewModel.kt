package com.afaneca.myfin.ui.budgets.year

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.CreateBudgetUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanConfigUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanOverviewUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetYearSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.MainState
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
class BudgetYearViewModel @Inject constructor(
    private val getBudgetYearSummaryUseCase: GetBudgetYearSummaryUseCase,
    private val getAnnualPlanOverviewUseCase: GetAnnualPlanOverviewUseCase,
    private val getFavoriteCategoriesUseCase: GetFavoriteCategoriesUseCase,
    private val getAnnualPlanConfigUseCase: GetAnnualPlanConfigUseCase,
    private val createBudgetUseCase: CreateBudgetUseCase,
) : ViewModel(), BudgetYearContract.ViewModel {
    private val _mainState = MutableStateFlow(MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<BudgetYearContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private var loadJob: Job? = null

    override fun triggerEvent(event: Event) {
        when (event) {
            is Event.Init -> when (mainState.value.year) {
                0 -> {
                    _mainState.update { it.copy(year = event.year) }
                    loadFavorites()
                    load()
                }
                // Back on the screen, for example after planning the year or starring a category: refresh quietly.
                else -> {
                    loadFavorites()
                    if (mainState.value.summary != null) load(isRefresh = true)
                }
            }
            Event.Refresh -> load(isRefresh = true)
            Event.Retry -> load()
            Event.PreviousYearClicked -> changeYear(mainState.value.year - 1)
            Event.NextYearClicked -> changeYear(mainState.value.year + 1)
            is Event.QueryUpdated -> _mainState.update { it.copy(query = event.query) }
            Event.ClearQueryClicked -> _mainState.update { it.copy(query = "") }
            is Event.CategoryClicked -> _effect.tryEmit(
                BudgetYearContract.Effect.GoToCategory(mainState.value.year, event.categoryId),
            )

            Event.PlanClicked -> _effect.tryEmit(BudgetYearContract.Effect.GoToYearPlan(mainState.value.year))
            Event.ActivityToggled ->
                _mainState.update { it.copy(activity = it.activity.copy(isOpen = !it.activity.isOpen)) }
            is Event.ActivityTypeSelected -> updateActivity { it.copy(type = event.type, page = 0) }
            is Event.ActivityCategorySelected -> updateActivity { it.copy(categoryId = event.categoryId, page = 0) }
            is Event.ActivityMonthSelected -> updateActivity { it.copy(month = event.month, page = 0) }
            is Event.ActivityPageChanged -> updateActivity { it.copy(page = event.page.coerceAtLeast(0)) }
            Event.CreateBudgetClicked -> if (!mainState.value.isCreatingBudget) {
                _effect.tryEmit(BudgetYearContract.Effect.ConfirmCreateBudget(mainState.value.year))
            }
            Event.CreateBudgetConfirmed -> createJanuaryBudget()
        }
    }

    private fun createJanuaryBudget() {
        val state = mainState.value
        if (state.isCreatingBudget) return
        viewModelScope.launch {
            _mainState.update { it.copy(isCreatingBudget = true) }
            val result = createBudgetUseCase(CreateBudgetUseCase.Params(month = 1, year = state.year))
            _mainState.update { it.copy(isCreatingBudget = false) }
            when (result) {
                is Result.Success -> _effect.tryEmit(BudgetYearContract.Effect.GoToBudget(result.data))
                is Result.Error -> _effect.tryEmit(BudgetYearContract.Effect.ShowGenericError())
            }
        }
    }

    private fun changeYear(year: Int) {
        _mainState.update {
            it.copy(
                year = year,
                summary = null,
                plan = null,
                routes = emptyList(),
                activity = ActivityState(isOpen = it.activity.isOpen),
                hasLoadFailed = false,
            )
        }
        load()
    }

    private fun updateActivity(change: (ActivityState) -> ActivityState) =
        _mainState.update { it.copy(activity = change(it.activity)) }

    private fun loadFavorites() = viewModelScope.launch {
        val favorites = getFavoriteCategoriesUseCase()
        _mainState.update { it.copy(favoriteIds = favorites) }
    }

    private fun load(isRefresh: Boolean = false) {
        val year = mainState.value.year
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _mainState.update {
                it.copy(isLoading = !isRefresh, isRefreshing = isRefresh, hasLoadFailed = false)
            }
            val summary = async { getBudgetYearSummaryUseCase(year) }
            val overview = async { getAnnualPlanOverviewUseCase(year) }
            val summaryResult = summary.await()
            // Older servers have no yearly plan: the screen then works as a plain year summary.
            val plan = (overview.await() as? Result.Success)?.data?.takeIf { it.isEnabled }?.plan
            // The rules only add notes to the rows and percentages to the activity log.
            val routes = if (plan != null) (getAnnualPlanConfigUseCase(year) as? Result.Success)?.data?.routes else null
            _mainState.update {
                when (summaryResult) {
                    is Result.Success -> it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        summary = summaryResult.data,
                        plan = plan,
                        routes = routes ?: it.routes.takeIf { plan != null }.orEmpty(),
                    )

                    is Result.Error -> it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        hasLoadFailed = it.summary == null,
                        plan = plan ?: it.plan,
                    )
                }
            }
            if (summaryResult is Result.Error && mainState.value.summary != null) {
                _effect.tryEmit(BudgetYearContract.Effect.ShowGenericError())
            }
        }
    }
}
