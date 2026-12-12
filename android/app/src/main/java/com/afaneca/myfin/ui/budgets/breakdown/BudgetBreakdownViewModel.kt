package com.afaneca.myfin.ui.budgets.breakdown

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.usecase.GetBudgetDetailsUseCase
import com.afaneca.myfin.domain.usecase.SaveBudgetBreakdownUseCase
import com.afaneca.myfin.domain.usecase.SaveBudgetBreakdownUseCase.Plan
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.Effect
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.Event
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.ItemDraft
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.MainState
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.toAmountInput
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BudgetBreakdownViewModel @Inject constructor(
    private val getBudgetDetailsUseCase: GetBudgetDetailsUseCase,
    private val saveBudgetBreakdownUseCase: SaveBudgetBreakdownUseCase,
) : ViewModel(), BudgetBreakdownContract.ViewModel {
    private val _mainState = MutableStateFlow(MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<Effect>()
    override val effect = _effect.asSharedFlow()

    private var nextKey = 0

    override fun triggerEvent(event: Event) {
        when (event) {
            is Event.Init -> if (mainState.value.budgetId == null) {
                _mainState.update {
                    it.copy(
                        budgetId = event.budgetId,
                        categoryId = event.categoryId,
                        showExpenses = event.showExpenses,
                    )
                }
                load()
            }
            Event.Retry -> load()
            Event.ItemAdded -> {
                val item = ItemDraft(key = nextKey++)
                updateItems { it + item }
            }
            is Event.LabelUpdated -> updateItem(event.key) { it.copy(label = event.label) }
            is Event.LabelLeft -> updateItem(event.key) { it.copy(isLabelTouched = true) }
            is Event.AmountUpdated -> updateItem(event.key) { it.copy(amount = event.amount) }
            is Event.AmountLeft -> updateItem(event.key) { it.copy(isAmountTouched = true) }
            is Event.ItemMovedUp -> moveItem(event.key, offset = -1)
            is Event.ItemMovedDown -> moveItem(event.key, offset = 1)
            is Event.ItemRemoved -> if (mainState.value.canRemoveItems) {
                updateItems { items -> items.filterNot { it.key == event.key } }
            }
            Event.SaveClicked -> {
                val state = mainState.value
                if (state.canSave) save(Plan.Items(state.items.mapNotNull { it.toItem() }))
            }
            Event.SingleAmountConfirmed -> {
                val state = mainState.value
                if (state.canUseSingleAmount) save(Plan.SingleAmount(state.total))
            }
        }
    }

    private fun updateItems(transform: (List<ItemDraft>) -> List<ItemDraft>) {
        _mainState.update { if (it.isEditable) it.copy(items = transform(it.items)) else it }
    }

    private fun updateItem(key: Int, transform: (ItemDraft) -> ItemDraft) {
        updateItems { items -> items.map { if (it.key == key) transform(it) else it } }
    }

    private fun moveItem(key: Int, offset: Int) {
        updateItems { items ->
            val from = items.indexOfFirst { it.key == key }
            val to = from + offset
            if (from < 0 || to !in items.indices) return@updateItems items
            items.toMutableList().apply { add(to, removeAt(from)) }
        }
    }

    private fun load() {
        val state = mainState.value
        val budgetId = state.budgetId ?: return
        if (state.isLoading) return

        _mainState.update { it.copy(isLoading = true, hasLoadFailed = false) }
        viewModelScope.launch {
            val budget = (getBudgetDetailsUseCase(budgetId) as? Result.Success)?.data
            val drafts = budget?.categories
                ?.firstOrNull { it.id == state.categoryId }
                ?.toDrafts(state.showExpenses)
            _mainState.update {
                if (drafts == null) {
                    it.copy(isLoading = false, hasLoadFailed = true)
                } else {
                    it.copy(isLoading = false, budget = budget, items = drafts)
                }
            }
        }
    }

    /** A single amount starts as one unnamed item, so splitting it doesn't change the planned amount. */
    private fun BudgetCategory.toDrafts(showExpenses: Boolean): List<ItemDraft> = items(showExpenses)
        .map { ItemDraft(key = nextKey++, label = it.label, amount = it.amount.toAmountInput()) }
        .ifEmpty { listOf(ItemDraft(key = nextKey++, amount = plannedAmount(showExpenses).toAmountInput())) }

    private fun save(plan: Plan) {
        val state = mainState.value
        val budgetId = state.budgetId ?: return
        val categoryId = state.categoryId ?: return
        val budget = state.budget ?: return

        _mainState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = saveBudgetBreakdownUseCase(
                SaveBudgetBreakdownUseCase.Params(
                    budgetId = budgetId,
                    budget = budget,
                    categoryId = categoryId,
                    showExpenses = state.showExpenses,
                    plan = plan,
                ),
            )
            when (result) {
                // Stays in the saving state: the screen closes and nothing else may be submitted.
                is Result.Success -> _effect.tryEmit(Effect.Saved)
                is Result.Error -> {
                    val isConflict = result.error == DomainError.Conflict
                    // The edits stay. The other categories' totals are refreshed so that saving again can work.
                    val latest = if (isConflict) {
                        (getBudgetDetailsUseCase(budgetId) as? Result.Success)?.data
                    } else {
                        null
                    }
                    _mainState.update { it.copy(isSaving = false, budget = latest ?: it.budget) }
                    _effect.tryEmit(
                        Effect.ShowGenericError(if (isConflict) R.string.budget_breakdown_conflict else null),
                    )
                }
            }
        }
    }
}
