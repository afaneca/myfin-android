package com.afaneca.myfin.ui.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetBudgetListByPageUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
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
) : ViewModel(), BudgetsContract.ViewModel {
    private val _mainState = MutableStateFlow(BudgetsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<BudgetsContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private val _queryDebouncedFlow = MutableStateFlow("")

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
        if (mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true) }
        getBudgets()
    }

    private fun refresh() {
        getBudgets(page = 0, isRefresh = true, showRefreshIndicator = true)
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
