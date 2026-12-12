package com.afaneca.myfin.ui.budgets.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.usecase.GetBudgetAnnualRowsUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetDetailsUseCase
import com.afaneca.myfin.domain.usecase.UpdateBudgetCategoryAmountUseCase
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
    private val updateBudgetCategoryAmountUseCase: UpdateBudgetCategoryAmountUseCase,
    private val getBudgetAnnualRowsUseCase: GetBudgetAnnualRowsUseCase,
) : ViewModel(), BudgetCategoriesContract.ViewModel {
    private val _mainState = MutableStateFlow(BudgetCategoriesContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<BudgetCategoriesContract.Effect>()
    override val effect = _effect.asSharedFlow()

    override fun triggerEvent(event: BudgetCategoriesContract.Event) {
        when (event) {
            is BudgetCategoriesContract.Event.Init -> loadBudget(event.budgetId, event.showExpenses, event.filter)
            is BudgetCategoriesContract.Event.QueryInputUpdated -> {
                _mainState.update { it.copy(query = event.query) }
            }
            BudgetCategoriesContract.Event.ClearQueryClicked -> {
                _mainState.update { it.copy(query = "") }
            }
            is BudgetCategoriesContract.Event.CategoryTypeSelected -> {
                _mainState.update { it.copy(showExpenses = event.showExpenses) }
            }
            is BudgetCategoriesContract.Event.CategoryClicked -> {
                val state = mainState.value
                val plannedAmount = if (state.showExpenses) {
                    event.category.plannedExpenses
                } else {
                    event.category.plannedIncome
                }
                _mainState.update {
                    it.copy(
                        categoryDetails = BudgetCategoriesContract.CategoryDetailsState(
                            category = event.category,
                            showExpenses = state.showExpenses,
                            plannedAmountInput = plannedAmount.toPlainString(),
                        ),
                    )
                }
            }
            BudgetCategoriesContract.Event.CategoryDetailsDismissed -> {
                _mainState.update { it.copy(categoryDetails = null) }
            }
            is BudgetCategoriesContract.Event.PlannedAmountUpdated -> {
                _mainState.update { state ->
                    state.copy(
                        categoryDetails = state.categoryDetails?.copy(
                            plannedAmountInput = event.amount,
                        ),
                    )
                }
            }
            BudgetCategoriesContract.Event.PlannedAmountSaveClicked -> {
                savePlannedAmount()
            }
            BudgetCategoriesContract.Event.BreakdownSaved -> {
                val state = mainState.value
                state.requestedBudgetId?.let { loadBudget(it, state.showExpenses, state.filter, force = true) }
            }
        }
    }

    private fun savePlannedAmount() {
        val state = mainState.value
        val budgetId = state.requestedBudgetId ?: return
        val budget = state.budget ?: return
        val categoryDetails = state.categoryDetails ?: return
        val plannedAmount = categoryDetails.parsedPlannedAmount ?: return
        if (!categoryDetails.isPlannedAmountValid || categoryDetails.isSaving) return
        // Items add up to their own total, so that amount only changes in the breakdown editor.
        if (!budget.isOpen || categoryDetails.items.isNotEmpty()) return

        viewModelScope.launch {
            _mainState.update { currentState ->
                    currentState.copy(
                        categoryDetails = currentState.categoryDetails?.copy(
                            isSaving = true,
                        ),
                )
            }

            when (
                val result = updateBudgetCategoryAmountUseCase(
                    UpdateBudgetCategoryAmountUseCase.Params(
                        budgetId = budgetId,
                        budget = budget,
                        categoryId = categoryDetails.category.id,
                        showExpenses = categoryDetails.showExpenses,
                        plannedAmount = plannedAmount,
                    ),
                )
            ) {
                is Result.Success -> {
                    _mainState.update {
                        it.copy(
                            categoryDetails = null,
                        )
                    }
                    loadBudget(budgetId, state.showExpenses, state.filter, force = true)
                    _effect.tryEmit(BudgetCategoriesContract.Effect.ShowCategoryUpdated)
                }
                is Result.Error -> if (result.error == DomainError.Conflict) {
                    // The items changed elsewhere: this sheet is out of date.
                    _mainState.update { it.copy(categoryDetails = null) }
                    loadBudget(budgetId, state.showExpenses, state.filter, force = true)
                    _effect.tryEmit(
                        BudgetCategoriesContract.Effect.ShowGenericError(R.string.budget_breakdown_conflict),
                    )
                } else {
                    _mainState.update { currentState ->
                        currentState.copy(
                            categoryDetails = currentState.categoryDetails?.copy(
                                isSaving = false,
                            ),
                        )
                    }
                    _effect.tryEmit(BudgetCategoriesContract.Effect.ShowGenericError())
                }
            }
        }
    }

    private fun loadBudget(
        budgetId: Int,
        showExpenses: Boolean,
        filter: BudgetCategoryFilter,
        force: Boolean = false,
    ) {
        val state = mainState.value
        if (!force && state.requestedBudgetId == budgetId && (state.isLoading || state.budget != null)) {
            _mainState.update { it.copy(showExpenses = showExpenses, filter = filter) }
            return
        }

        viewModelScope.launch {
            _mainState.update {
                it.copy(
                    isLoading = true,
                    requestedBudgetId = budgetId,
                    showExpenses = showExpenses,
                    filter = filter,
                    budget = if (it.requestedBudgetId == budgetId) it.budget else null,
                )
            }

            when (val result = getBudgetDetailsUseCase(budgetId)) {
                is Result.Success -> {
                    _mainState.update { it.copy(isLoading = false, budget = result.data) }
                    // Extra information only: without it the categories simply show no year section.
                    val annualRows = getBudgetAnnualRowsUseCase(result.data.year, result.data.month)
                    _mainState.update { it.copy(annualRows = (annualRows as? Result.Success)?.data) }
                }
                is Result.Error -> {
                    _mainState.update { it.copy(isLoading = false) }
                    _effect.tryEmit(BudgetCategoriesContract.Effect.ShowGenericError())
                }
            }
        }
    }
}
