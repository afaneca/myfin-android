package com.afaneca.myfin.ui.budgets.categorytransactions

import androidx.annotation.StringRes
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.domain.model.TransactionType
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object BudgetCategoryTransactionsContract {
    interface ViewModel {
        val mainState: StateFlow<MainState>
        val effect: SharedFlow<Effect>

        fun triggerEvent(event: Event)
    }

    data class MainState(
        val isLoading: Boolean = false,
        val requestedMonth: Int? = null,
        val requestedYear: Int? = null,
        val requestedCategoryId: Int? = null,
        val requestedType: TransactionType? = null,
        val query: String = "",
        val transactions: List<Transaction>? = null,
        val selectedTransaction: Transaction? = null,
        val isDeleting: Boolean = false,
        val transactionPendingDeletion: Transaction? = null,
    ) {
        val filteredTransactions: List<Transaction>
            get() {
                val normalizedQuery = query.trim()
                if (normalizedQuery.isBlank()) return transactions.orEmpty()

                return transactions.orEmpty().filter { transaction ->
                    transaction.description.contains(normalizedQuery, ignoreCase = true) ||
                        transaction.entityName.orEmpty().contains(normalizedQuery, ignoreCase = true) ||
                        transaction.categoryName.orEmpty().contains(normalizedQuery, ignoreCase = true) ||
                        transaction.amount.toPlainString().contains(normalizedQuery, ignoreCase = true) ||
                        transaction.accountFromName.orEmpty().contains(normalizedQuery, ignoreCase = true) ||
                        transaction.accountToName.orEmpty().contains(normalizedQuery, ignoreCase = true)
                }
            }
    }

    sealed interface Event {
        data class Init(
            val month: Int,
            val year: Int,
            val categoryId: Int,
            val type: TransactionType,
        ) : Event

        data class QueryInputUpdated(val query: String) : Event
        data object ClearQueryClicked : Event
        data object Refresh : Event
        data class TransactionClicked(val transaction: Transaction) : Event
        data object DismissTransactionDetails : Event
        data class EditTransactionClicked(val transaction: Transaction) : Event
        data class RemoveTransactionClicked(val transaction: Transaction) : Event
        data object DismissRemoveConfirmation : Event
        data object ConfirmRemoveClicked : Event
    }

    sealed interface Effect {
        data class GoToEditTransaction(val transaction: Transaction) : Effect
        data object ShowTransactionDeleted : Effect
        data class ShowGenericError(@StringRes val errorMessage: Int? = null) : Effect
    }
}
