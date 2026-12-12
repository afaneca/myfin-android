package com.afaneca.myfin.ui.budgets.categories

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.BudgetAnnualRows
import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.BudgetItem
import java.math.BigDecimal
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object BudgetCategoriesContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isLoading: Boolean = false,
        val requestedBudgetId: Int? = null,
        val budget: BudgetDetails? = null,
        val query: String = "",
        val showExpenses: Boolean = true,
        val filter: BudgetCategoryFilter = BudgetCategoryFilter.ALL,
        val categoryDetails: CategoryDetailsState? = null,
        /** Yearly plan per category of this month; null when annual planning is off. */
        val annualRows: BudgetAnnualRows? = null,
    ) {
        val visibleCategories: List<BudgetCategory>
            get() {
                val currentBudget = budget ?: return emptyList()
                val normalizedQuery = query.trim()
                val amountSelector: (BudgetCategory) -> java.math.BigDecimal = if (showExpenses) {
                    if (currentBudget.isOpen) {
                        { category -> category.plannedExpenses }
                    } else {
                        { category -> category.currentExpenses }
                    }
                } else {
                    if (currentBudget.isOpen) {
                        { category -> category.plannedIncome }
                    } else {
                        { category -> category.currentIncome }
                    }
                }

                return currentBudget.categories
                    .asSequence()
                    .filterNot { it.isExcludedFromBudgets }
                    .filter { category ->
                        val currentAmount = if (showExpenses) category.currentExpenses else category.currentIncome
                        val plannedAmount = if (showExpenses) category.plannedExpenses else category.plannedIncome
                        when (filter) {
                            BudgetCategoryFilter.ALL -> true
                            BudgetCategoryFilter.OVER_BUDGET -> currentAmount > plannedAmount
                            BudgetCategoryFilter.UNDER_BUDGET -> currentAmount < plannedAmount
                        }
                    }
                    .filter { category ->
                        normalizedQuery.isBlank() ||
                            category.name.contains(normalizedQuery, ignoreCase = true) ||
                            category.description.orEmpty().contains(normalizedQuery, ignoreCase = true)
                    }
                    .sortedWith(
                        compareByDescending(amountSelector)
                            .thenBy { it.name.lowercase() },
                    )
                    .toList()
            }
    }

    data class CategoryDetailsState(
        val category: BudgetCategory,
        val showExpenses: Boolean,
        val plannedAmountInput: String,
        val isSaving: Boolean = false,
    ) {
        val currentAmount: BigDecimal
            get() = if (showExpenses) category.currentExpenses else category.currentIncome

        val originalPlannedAmount: BigDecimal
            get() = category.plannedAmount(showExpenses)

        val items: List<BudgetItem>
            get() = category.items(showExpenses)

        val parsedPlannedAmount: BigDecimal?
            get() = plannedAmountInput.replace(',', '.').toBigDecimalOrNull()

        val isPlannedAmountValid: Boolean
            get() = parsedPlannedAmount?.signum()?.let { it >= 0 } == true

        val hasPlannedAmountChanged: Boolean
            get() = parsedPlannedAmount?.compareTo(originalPlannedAmount) != 0

        val canSave: Boolean
            get() = isPlannedAmountValid && hasPlannedAmountChanged && !isSaving
    }

    sealed interface Event {
        data class Init(
            val budgetId: Int,
            val showExpenses: Boolean,
            val filter: BudgetCategoryFilter = BudgetCategoryFilter.ALL,
        ) : Event

        data class QueryInputUpdated(val query: String) : Event
        data object ClearQueryClicked : Event
        data class CategoryTypeSelected(val showExpenses: Boolean) : Event
        data class CategoryClicked(val category: BudgetCategory) : Event
        data object CategoryDetailsDismissed : Event
        data class PlannedAmountUpdated(val amount: String) : Event
        data object PlannedAmountSaveClicked : Event
        data object BreakdownSaved : Event
    }

    sealed interface Effect {
        data object ShowCategoryUpdated : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
