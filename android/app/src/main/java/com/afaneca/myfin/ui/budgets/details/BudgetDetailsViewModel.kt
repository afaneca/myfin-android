package com.afaneca.myfin.ui.budgets.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetBudgetDetailsUseCase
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
) : ViewModel(), BudgetDetailsContract.ViewModel {
    private val _mainState = MutableStateFlow(BudgetDetailsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<Effect>()
    override val effect = _effect.asSharedFlow()

    override fun triggerEvent(event: BudgetDetailsContract.Event) {
        when (event) {
            is BudgetDetailsContract.Event.Init -> loadBudget(event.budgetId)
        }
    }

    private fun loadBudget(budgetId: Int) {
        val state = mainState.value
        if (state.requestedBudgetId == budgetId && (state.isLoading || state.budget != null)) return

        viewModelScope.launch {
            _mainState.update {
                it.copy(
                    isLoading = true,
                    requestedBudgetId = budgetId,
                    budget = null,
                )
            }

            when (val result = getBudgetDetailsUseCase(budgetId)) {
                is Result.Success -> {
                    _mainState.update {
                        it.copy(isLoading = false, budget = result.data)
                    }
                }

                is Result.Error -> {
                    _mainState.update { it.copy(isLoading = false) }
                    _effect.tryEmit(Effect.ShowGenericError())
                }
            }
        }
    }
}
