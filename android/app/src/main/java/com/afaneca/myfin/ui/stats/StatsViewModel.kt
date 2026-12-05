package com.afaneca.myfin.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.StatsDimension
import com.afaneca.myfin.domain.usecase.GetStatsDashboardUseCase
import com.afaneca.myfin.domain.usecase.GetStatsEvolutionUseCase
import com.afaneca.myfin.domain.usecase.ObserveBalanceDigestUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val getStatsDashboardUseCase: GetStatsDashboardUseCase,
    private val getStatsEvolutionUseCase: GetStatsEvolutionUseCase,
    observeBalanceDigestUseCase: ObserveBalanceDigestUseCase,
) : ViewModel(), StatsContract.ViewModel {
    private val _mainState = MutableStateFlow(StatsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<StatsContract.Effect>()
    override val effect = _effect.asSharedFlow()

    init {
        observeBalanceDigestUseCase()
            .onEach { balanceDigest ->
                _mainState.update { it.copy(balanceDigest = balanceDigest) }
            }
            .launchIn(viewModelScope)
    }

    override fun triggerEvent(event: StatsContract.Event) {
        when (event) {
            StatsContract.Event.Init -> init()
            StatsContract.Event.Refresh -> loadStats(showLoading = false, showRefreshIndicator = true)
            StatsContract.Event.NavigationIconClicked ->
                _effect.tryEmit(StatsContract.Effect.OpenNavigationDrawer)
            StatsContract.Event.ToolbarSettingsClicked ->
                _effect.tryEmit(StatsContract.Effect.GoToSettings)
            StatsContract.Event.AddTransactionClicked ->
                _effect.tryEmit(StatsContract.Effect.GoToAddTransaction)
            StatsContract.Event.TransactionsClicked ->
                _effect.tryEmit(StatsContract.Effect.GoToTransactions)
            StatsContract.Event.AccountsClicked ->
                _effect.tryEmit(StatsContract.Effect.GoToAccounts)
            StatsContract.Event.BudgetsClicked ->
                _effect.tryEmit(StatsContract.Effect.GoToBudgets)
            is StatsContract.Event.DimensionSelected -> selectDimension(event.dimension)
            is StatsContract.Event.ItemSelected -> selectItem(event.id)
        }
    }

    private fun init() {
        if (mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true) }
        loadStats(showLoading = true)
    }

    private fun loadStats(
        showLoading: Boolean,
        showRefreshIndicator: Boolean = false,
    ) = viewModelScope.launch {
        _mainState.update {
            it.copy(isLoading = showLoading, isRefreshing = showRefreshIndicator)
        }
        val now = Calendar.getInstance()
        val result = getStatsDashboardUseCase(
            GetStatsDashboardUseCase.Params(
                month = now.get(Calendar.MONTH) + 1,
                year = now.get(Calendar.YEAR),
                limit = HISTORY_MONTH_LIMIT,
            ),
        )
        when (result) {
            is Result.Success -> {
                val dashboard = result.data
                val dimension = mainState.value.selectedDimension
                val defaultItem = itemsFor(dashboard, dimension).firstOrNull()
                _mainState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        dashboard = dashboard,
                        selectedItemId = defaultItem?.id,
                        selectedEvolution = emptyList(),
                    )
                }
                defaultItem?.let { loadEvolution(dimension, it.id, showLoading = false) }
            }
            is Result.Error -> {
                _mainState.update { it.copy(isLoading = false, isRefreshing = false) }
                _effect.tryEmit(StatsContract.Effect.ShowGenericError())
            }
        }
    }

    private fun selectDimension(dimension: StatsDimension) {
        val item = itemsFor(mainState.value.dashboard, dimension).firstOrNull()
        _mainState.update {
            it.copy(
                selectedDimension = dimension,
                selectedItemId = item?.id,
                selectedEvolution = emptyList(),
            )
        }
        item?.let { loadEvolution(dimension, it.id, showLoading = true) }
    }

    private fun selectItem(id: Int) {
        val dimension = mainState.value.selectedDimension
        if (mainState.value.selectedItemId == id) return
        _mainState.update { it.copy(selectedItemId = id, selectedEvolution = emptyList()) }
        loadEvolution(dimension, id, showLoading = true)
    }

    private fun loadEvolution(
        dimension: StatsDimension,
        id: Int,
        showLoading: Boolean,
    ) = viewModelScope.launch {
        _mainState.update { it.copy(isEvolutionLoading = showLoading) }
        when (val result = getStatsEvolutionUseCase(dimension, id)) {
            is Result.Success -> _mainState.update {
                it.copy(isEvolutionLoading = false, selectedEvolution = result.data)
            }
            is Result.Error -> {
                _mainState.update { it.copy(isEvolutionLoading = false) }
                _effect.tryEmit(StatsContract.Effect.ShowGenericError())
            }
        }
    }

    private fun itemsFor(
        dashboard: com.afaneca.myfin.domain.model.StatsDashboardData?,
        dimension: StatsDimension,
    ) = when (dimension) {
        StatsDimension.CATEGORY -> dashboard?.yearlyDistribution?.categories.orEmpty()
        StatsDimension.ENTITY -> dashboard?.yearlyDistribution?.entities.orEmpty()
        StatsDimension.TAG -> dashboard?.yearlyDistribution?.tags.orEmpty()
    }.sortedByDescending { it.expense }

    private companion object {
        const val HISTORY_MONTH_LIMIT = 12
    }
}
