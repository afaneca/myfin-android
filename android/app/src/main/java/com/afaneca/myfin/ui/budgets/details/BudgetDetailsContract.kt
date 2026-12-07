package com.afaneca.myfin.ui.budgets.details

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.BudgetAnnualRows
import com.afaneca.myfin.domain.model.BudgetDetails
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object BudgetDetailsContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isLoading: Boolean = false,
        val isSavingDescription: Boolean = false,
        val isSavingStatus: Boolean = false,
        val requestedBudgetId: Int? = null,
        val budget: BudgetDetails? = null,
        val descriptionEditor: String? = null,
        /** Yearly plan per category of this month; null when annual planning is off. */
        val annualRows: BudgetAnnualRows? = null,
    )

    sealed interface Event {
        data class Init(val budgetId: Int) : Event
        data object TransactionsClicked : Event
        data object BudgetStatusClicked : Event
        data object DescriptionEditClicked : Event
        data class DescriptionUpdated(val description: String) : Event
        data object DescriptionDismissed : Event
        data object DescriptionSaveClicked : Event
    }

    sealed interface Effect {
        data object GoToTransactions : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
