package com.afaneca.myfin.ui.goals.details

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.domain.model.configuredFunding
import java.math.BigDecimal
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object GoalDetailsContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val goalId: Int? = null,
        val isLoading: Boolean = false,
        val isMutating: Boolean = false,
        val goal: Goal? = null,
        val accounts: Map<Int, UserAccount> = emptyMap(),
        val isDeleteConfirmationOpen: Boolean = false,
    ) {
        /** What higher-priority goals take from this one, or null when nothing is held back. */
        val priorityShortfall: PriorityShortfall?
            get() = goal?.priorityShortfall(accounts)
    }

    /** The goal gets [gets] from [accountCount] accounts instead of the [configured] it is set to take. */
    data class PriorityShortfall(
        val gets: BigDecimal,
        val configured: BigDecimal,
        val accountCount: Int,
    )

    sealed interface Event {
        data class Init(val goalId: Int) : Event
        data object Resumed : Event
        data object BackClicked : Event
        data object EditClicked : Event
        data object ArchiveToggled : Event
        data object DeleteClicked : Event
        data object DismissDeleteConfirmation : Event
        data object ConfirmDeleteClicked : Event
    }

    sealed interface Effect {
        data object GoBack : Effect
        data class GoToEdit(val goalId: Int) : Effect
        data class ShowArchiveChanged(val isArchived: Boolean) : Effect
        data object GoalDeleted : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}

/**
 * Compares what each account is set to give (capped at the target) with what it gives.
 * Only meaningful when the server says the goal is underfunded by priority.
 */
internal fun Goal.priorityShortfall(accounts: Map<Int, UserAccount>): GoalDetailsContract.PriorityShortfall? {
    if (!isUnderfundedByPriority) return null
    val limited = fundingAccounts.mapNotNull { funding ->
        val balance = accounts[funding.accountId]?.balance ?: return@mapNotNull null
        val configured = configuredFunding(funding.type, funding.amount, balance).min(amount)
        if (funding.currentFunding < configured) funding.currentFunding to configured else null
    }
    if (limited.isEmpty()) return null
    return GoalDetailsContract.PriorityShortfall(
        gets = limited.fold(BigDecimal.ZERO) { total, item -> total + item.first },
        configured = limited.fold(BigDecimal.ZERO) { total, item -> total + item.second },
        accountCount = limited.size,
    )
}
