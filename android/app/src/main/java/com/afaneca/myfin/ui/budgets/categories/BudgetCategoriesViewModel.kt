package com.afaneca.myfin.ui.budgets.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetBudgetDetailsUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BudgetCategoriesViewModel @Inject constructor(
    private val getBudgetDetailsUseCase: GetBudgetDetailsUseCase,
) : ViewModel(), BudgetCategoriesContract.ViewModel {
    private val _mainState = MutableStateFlow(BudgetCategoriesContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<BudgetCategoriesContract.Effect>()
    override val effect = _effect.asSharedFlow()

    override fun triggerEvent(event: BudgetCategoriesContract.Event) {
        when (event) {
            is BudgetCategoriesContract.Event.Init -> loadBudget(event.budgetId, event.showExpenses)
            is BudgetCategoriesContract.Event.QueryInputUpdated -> {
                _mainState.update { it.copy(query = event.query) }
            }
            BudgetCategoriesContract.Event.ClearQueryClicked -> {
                _mainState.update { it.copy(query = "") }
            }
            is BudgetCategoriesContract.Event.CategoryTypeSelected -> {
                _mainState.update { it.copy(showExpenses = event.showExpenses) }
            }
        }
    }

    private fun loadBudget(budgetId: Int, showExpenses: Boolean, force: Boolean = false) {
        val state = mainState.value
        if (!force && state.requestedBudgetId == budgetId && (state.isLoading || state.budget != null)) {
            _mainState.update { it.copy(showExpenses = showExpenses) }
            return
        }

        viewModelScope.launch {
            _mainState.update {
                it.copy(
                    isLoading = true,
                    requestedBudgetId = budgetId,
                    showExpenses = showExpenses,
                    budget = if (it.requestedBudgetId == budgetId) it.budget else null,
                )
            }

            when (val result = getBudgetDetailsUseCase(budgetId)) {
                is Result.Success -> {
                    _mainState.update { it.copy(isLoading = false, budget = result.data) }
                }
                is Result.Error -> {
                    _mainState.update { it.copy(isLoading = false) }
                    _effect.tryEmit(BudgetCategoriesContract.Effect.ShowGenericError())
                }
            }
        }
    }
}
