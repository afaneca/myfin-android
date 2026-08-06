package com.afaneca.myfin.ui.budgets.details

import androidx.annotation.StringRes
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
        val requestedBudgetId: Int? = null,
        val budget: BudgetDetails? = null,
    )

    sealed interface Event {
        data class Init(val budgetId: Int) : Event
    }

    sealed interface Effect {
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
