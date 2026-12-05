package com.afaneca.myfin.ui.budgets.categorytransactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.DeleteTransactionUseCase
import com.afaneca.myfin.domain.usecase.GetCategoryTransactionsUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class BudgetCategoryTransactionsViewModel @Inject constructor(
    private val getCategoryTransactionsUseCase: GetCategoryTransactionsUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
) : ViewModel(), BudgetCategoryTransactionsContract.ViewModel {
    private val _mainState = MutableStateFlow(BudgetCategoryTransactionsContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<BudgetCategoryTransactionsContract.Effect>()
    override val effect = _effect.asSharedFlow()

    override fun triggerEvent(event: BudgetCategoryTransactionsContract.Event) {
        when (event) {
            is BudgetCategoryTransactionsContract.Event.Init -> loadTransactions(event)
            is BudgetCategoryTransactionsContract.Event.QueryInputUpdated -> {
                _mainState.update { it.copy(query = event.query) }
            }
            BudgetCategoryTransactionsContract.Event.ClearQueryClicked -> {
                _mainState.update { it.copy(query = "") }
            }
            BudgetCategoryTransactionsContract.Event.Refresh -> {
                val state = mainState.value
                if (state.requestedMonth != null && state.requestedYear != null &&
                    state.requestedCategoryId != null && state.requestedType != null
                ) {
                    loadTransactions(
                        BudgetCategoryTransactionsContract.Event.Init(
                            month = state.requestedMonth,
                            year = state.requestedYear,
                            categoryId = state.requestedCategoryId,
                            type = state.requestedType,
                        ),
                        force = true,
                    )
                }
            }
            is BudgetCategoryTransactionsContract.Event.TransactionClicked -> {
                _mainState.update { it.copy(selectedTransaction = event.transaction) }
            }
            BudgetCategoryTransactionsContract.Event.DismissTransactionDetails -> {
                _mainState.update { it.copy(selectedTransaction = null) }
            }
            is BudgetCategoryTransactionsContract.Event.EditTransactionClicked -> {
                _mainState.update { it.copy(selectedTransaction = null) }
                _effect.tryEmit(
                    BudgetCategoryTransactionsContract.Effect.GoToEditTransaction(event.transaction),
                )
            }
            is BudgetCategoryTransactionsContract.Event.RemoveTransactionClicked -> {
                _mainState.update { it.copy(transactionPendingDeletion = event.transaction) }
            }
            BudgetCategoryTransactionsContract.Event.DismissRemoveConfirmation -> {
                _mainState.update { it.copy(transactionPendingDeletion = null) }
            }
            BudgetCategoryTransactionsContract.Event.ConfirmRemoveClicked -> deleteTransaction()
        }
    }

    private fun loadTransactions(
        event: BudgetCategoryTransactionsContract.Event.Init,
        force: Boolean = false,
    ) {
        val state = mainState.value
        if (
            !force &&
            state.requestedMonth == event.month &&
            state.requestedYear == event.year &&
            state.requestedCategoryId == event.categoryId &&
            state.requestedType == event.type &&
            (state.isLoading || state.transactions != null)
        ) {
            return
        }

        viewModelScope.launch {
            _mainState.update {
                it.copy(
                    isLoading = true,
                    requestedMonth = event.month,
                    requestedYear = event.year,
                    requestedCategoryId = event.categoryId,
                    requestedType = event.type,
                    transactions = if (force) it.transactions else null,
                    selectedTransaction = null,
                    transactionPendingDeletion = null,
                )
            }

            when (
                val result = getCategoryTransactionsUseCase(
                    GetCategoryTransactionsUseCase.Params(
                        month = event.month,
                        year = event.year,
                        categoryId = event.categoryId,
                        type = event.type,
                    ),
                )
            ) {
                is Result.Success -> {
                    _mainState.update {
                        it.copy(isLoading = false, transactions = result.data)
                    }
                }
                is Result.Error -> {
                    _mainState.update { it.copy(isLoading = false) }
                    _effect.tryEmit(
                        BudgetCategoryTransactionsContract.Effect.ShowGenericError(),
                    )
                }
            }
        }
    }

    private fun deleteTransaction() {
        val state = mainState.value
        if (state.isDeleting) return
        val transaction = state.transactionPendingDeletion ?: return
        _mainState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            when (
                deleteTransactionUseCase(
                    DeleteTransactionUseCase.Params(transaction.transactionId),
                )
            ) {
                is Result.Error -> {
                    _mainState.update { it.copy(isDeleting = false) }
                    _effect.tryEmit(
                        BudgetCategoryTransactionsContract.Effect.ShowGenericError(),
                    )
                }

                is Result.Success -> {
                    _mainState.update { state ->
                        state.copy(
                            isDeleting = false,
                            selectedTransaction = null,
                            transactionPendingDeletion = null,
                            transactions = state.transactions?.filterNot {
                                it.transactionId == transaction.transactionId
                            },
                        )
                    }
                    _effect.tryEmit(
                        BudgetCategoryTransactionsContract.Effect.ShowTransactionDeleted,
                    )
                }
            }
        }
    }
}
