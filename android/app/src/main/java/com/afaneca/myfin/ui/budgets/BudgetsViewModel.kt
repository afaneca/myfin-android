package com.afaneca.myfin.ui.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetAnnualPlanOverviewUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetListByPageUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetYearSummaryUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val getBudgetListByPageUseCase: GetBudgetListByPageUseCase,
    private val getAnnualPlanningEnabledUseCase: GetAnnualPlanningEnabledUseCase,
    private val getAnnualPlanOverviewUseCase: GetAnnualPlanOverviewUseCase,
    private val getBudgetYearSummaryUseCase: GetBudgetYearSummaryUseCase,
) : ViewModel(), BudgetsContract.ViewModel {
    private val _mainState = MutableStateFlow(BudgetsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<BudgetsContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private val _queryDebouncedFlow = MutableStateFlow("")
    private var annualJob: Job? = null

    init {
        setupQueryDebouncing()
    }

    override fun triggerEvent(event: BudgetsContract.Event) {
        when (event) {
            BudgetsContract.Event.Init -> init()
            BudgetsContract.Event.Refresh -> refresh()
            BudgetsContract.Event.NavigationIconClicked -> {
                _effect.tryEmit(BudgetsContract.Effect.OpenNavigationDrawer)
            }
            BudgetsContract.Event.ToolbarSettingsClicked -> {
                _effect.tryEmit(BudgetsContract.Effect.GoToSettings)
            }
            is BudgetsContract.Event.QueryInputUpdated -> {
                _mainState.update { it.copy(query = event.query) }
                _queryDebouncedFlow.value = event.query
            }
            BudgetsContract.Event.ClearQueryClicked -> {
                _mainState.update { it.copy(query = "") }
                _queryDebouncedFlow.value = ""
            }
            BudgetsContract.Event.YearToDateClicked -> {
                val year = mainState.value.annualYear.takeIf { it > 0 } ?: currentYear()
                _effect.tryEmit(BudgetsContract.Effect.GoToBudgetYear(year))
            }
            BudgetsContract.Event.AnnualOpenYearClicked -> {
                _effect.tryEmit(BudgetsContract.Effect.GoToBudgetYear(mainState.value.annualYear))
            }
            BudgetsContract.Event.AnnualPreviousYearClicked -> loadAnnualPlan(mainState.value.annualYear - 1)
            BudgetsContract.Event.AnnualNextYearClicked -> loadAnnualPlan(mainState.value.annualYear + 1)
            BudgetsContract.Event.EndOfListReached -> {
                val state = mainState.value
                if (state.canRequestMoreItems && !state.isLoadingAdditionalPage) {
                    getBudgets(page = state.page + 1)
                }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun setupQueryDebouncing() {
        _queryDebouncedFlow
            .drop(1)
            .debounce(350)
            .distinctUntilChanged()
            .onEach { query ->
                getBudgets(page = 0, query = query, isRefresh = true)
            }
            .launchIn(viewModelScope)
    }

    private fun init() {
        if (mainState.value.isInitialized) {
            // Coming back, e.g. from settings: follow the annual planning switch if it changed
            if (mainState.value.isYearToDateAvailable != (getAnnualPlanningEnabledUseCase() == true)) {
                loadAnnualPlan(mainState.value.annualYear)
            }
            return
        }
        _mainState.update {
            it.copy(
                isInitialized = true,
                annualYear = currentYear(),
            )
        }
        getBudgets()
        loadAnnualPlan(mainState.value.annualYear)
    }

    private fun refresh() {
        getBudgets(page = 0, isRefresh = true, showRefreshIndicator = true)
        loadAnnualPlan(mainState.value.annualYear)
    }

    private fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    /** Loads the yearly card; it stays hidden when annual planning is off or the server doesn't have it. */
    private fun loadAnnualPlan(year: Int) {
        // Year to date and the yearly card only show while annual planning is switched on
        val isEnabled = getAnnualPlanningEnabledUseCase() == true
        _mainState.update {
            it.copy(
                annualYear = year,
                isYearToDateAvailable = isEnabled,
                annualPlan = if (isEnabled) it.annualPlan else null,
            )
        }
        if (!isEnabled) return
        annualJob?.cancel()
        annualJob = viewModelScope.launch {
            val summary = async { getBudgetYearSummaryUseCase(year) }
            val overview = getAnnualPlanOverviewUseCase(year)
            val plan = (overview as? Result.Success)?.data?.takeIf { it.isEnabled }?.plan
            val names = if (plan == null) {
                summary.cancel()
                emptyMap()
            } else {
                (summary.await() as? Result.Success)?.data?.categories.orEmpty().associate { it.id to it.name } +
                    plan.categories.associate { it.id to it.name }
            }
            _mainState.update {
                it.copy(
                    annualPlan = plan,
                    annualCategoryNames = names,
                )
            }
        }
    }

    private fun getBudgets(
        page: Int = 0,
        pageSize: Int = BudgetsContract.DEFAULT_PAGE_SIZE,
        query: String? = mainState.value.query,
        isRefresh: Boolean = false,
        showRefreshIndicator: Boolean = isRefresh,
    ) = viewModelScope.launch {
        _mainState.update {
            it.copy(
                isLoading = page == 0 && !isRefresh,
                isRefreshing = isRefresh && showRefreshIndicator,
                isLoadingAdditionalPage = page != 0,
            )
        }

        when (val result = getBudgetListByPageUseCase(
            GetBudgetListByPageUseCase.Params(
                page = page,
                pageSize = pageSize,
                query = query,
            ),
        )) {
            is Result.Error -> {
                _mainState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingAdditionalPage = false,
                    )
                }
                _effect.tryEmit(BudgetsContract.Effect.ShowGenericError())
            }
            is Result.Success -> {
                _mainState.update {
                    val updatedItems = if (page == 0 || it.items.isNullOrEmpty()) {
                        result.data.results
                    } else {
                        it.items + result.data.results
                    }
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingAdditionalPage = false,
                        page = page,
                        items = updatedItems,
                        canRequestMoreItems = result.data.filteredCount > updatedItems.size,
                    )
                }
            }
        }
    }
}
