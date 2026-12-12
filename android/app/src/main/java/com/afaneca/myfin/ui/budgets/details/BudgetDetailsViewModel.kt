package com.afaneca.myfin.ui.budgets.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.usecase.GetBudgetAnnualRowsUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetDetailsUseCase
import com.afaneca.myfin.domain.usecase.UpdateBudgetDescriptionUseCase
import com.afaneca.myfin.domain.usecase.UpdateBudgetStatusUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import com.afaneca.myfin.ui.budgets.details.BudgetDetailsContract.Effect
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BudgetDetailsViewModel @Inject constructor(
    private val getBudgetDetailsUseCase: GetBudgetDetailsUseCase,
    private val updateBudgetDescriptionUseCase: UpdateBudgetDescriptionUseCase,
    private val updateBudgetStatusUseCase: UpdateBudgetStatusUseCase,
    private val getBudgetAnnualRowsUseCase: GetBudgetAnnualRowsUseCase,
) : ViewModel(), BudgetDetailsContract.ViewModel {
    private val _mainState = MutableStateFlow(BudgetDetailsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<Effect>()
    override val effect = _effect.asSharedFlow()

    override fun triggerEvent(event: BudgetDetailsContract.Event) {
        when (event) {
            is BudgetDetailsContract.Event.Init -> loadBudget(event.budgetId)
            BudgetDetailsContract.Event.BudgetStatusClicked -> saveBudgetStatus()
            BudgetDetailsContract.Event.TransactionsClicked -> _effect.tryEmit(Effect.GoToTransactions)
            BudgetDetailsContract.Event.DescriptionEditClicked -> openDescriptionEditor()
            is BudgetDetailsContract.Event.DescriptionUpdated -> {
                _mainState.update { it.copy(descriptionEditor = event.description) }
            }
            BudgetDetailsContract.Event.DescriptionDismissed -> {
                _mainState.update { it.copy(descriptionEditor = null) }
            }
            BudgetDetailsContract.Event.DescriptionSaveClicked -> saveDescription()
        }
    }

    private fun openDescriptionEditor() {
        mainState.value.budget?.let { budget ->
            _mainState.update { it.copy(descriptionEditor = budget.observations.orEmpty()) }
        }
    }

    private fun saveDescription() {
        val state = mainState.value
        if (state.isSavingDescription) return
        val description = state.descriptionEditor ?: return
        val budgetId = state.requestedBudgetId ?: return
        val budget = state.budget ?: return

        _mainState.update { it.copy(isSavingDescription = true) }
        viewModelScope.launch {
            when (
                val result = updateBudgetDescriptionUseCase(
                    UpdateBudgetDescriptionUseCase.Params(
                        budgetId = budgetId,
                        budget = budget,
                        observations = description,
                    ),
                )
            ) {
                is Result.Success -> {
                    _mainState.update {
                        it.copy(
                            isSavingDescription = false,
                            descriptionEditor = null,
                        )
                    }
                    loadBudget(budgetId)
                }

                is Result.Error -> {
                    _mainState.update { it.copy(isSavingDescription = false) }
                    if (result.error == DomainError.Conflict) {
                        loadBudget(budgetId)
                        _effect.tryEmit(Effect.ShowGenericError(R.string.budget_breakdown_conflict))
                    } else {
                        _effect.tryEmit(Effect.ShowGenericError())
                    }
                }
            }
        }
    }

    private fun loadBudget(budgetId: Int) {
        val state = mainState.value
        if (state.requestedBudgetId == budgetId && state.isLoading) return

        _mainState.update {
            it.copy(
                isLoading = true,
                requestedBudgetId = budgetId,
                budget = if (it.requestedBudgetId == budgetId) it.budget else null,
            )
        }
        viewModelScope.launch {
            when (val result = getBudgetDetailsUseCase(budgetId)) {
                is Result.Success -> {
                    _mainState.update {
                        it.copy(isLoading = false, budget = result.data)
                    }
                    loadAnnualRows(result.data.year, result.data.month)
                }

                is Result.Error -> {
                    _mainState.update { it.copy(isLoading = false) }
                    _effect.tryEmit(Effect.ShowGenericError())
                }
            }
        }
    }

    /** The yearly plan is extra information: when it can't be loaded the budget simply shows without it. */
    private suspend fun loadAnnualRows(year: Int, month: Int) {
        val rows = (getBudgetAnnualRowsUseCase(year, month) as? Result.Success)?.data
        _mainState.update { it.copy(annualRows = rows) }
    }

    private fun saveBudgetStatus() {
        val state = mainState.value
        val budgetId = state.requestedBudgetId ?: return
        val budget = state.budget ?: return
        val isOpen = !budget.isOpen

        viewModelScope.launch {
            _mainState.update { it.copy(isSavingStatus = true) }

            when (
                val result = updateBudgetStatusUseCase(
                    UpdateBudgetStatusUseCase.Params(
                        budgetId = budgetId,
                        isOpen = isOpen,
                    ),
                )
            ) {
                is Result.Success -> {
                    _mainState.update { it.copy(isSavingStatus = false) }
                    loadBudget(budgetId)
                }

                is Result.Error -> {
                    _mainState.update { it.copy(isSavingStatus = false) }
                    _effect.tryEmit(Effect.ShowGenericError())
                }
            }
        }
    }
}
