package com.afaneca.myfin.ui.transactions.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetTransactionListByPageUseCase
import com.afaneca.myfin.domain.usecase.DeleteTransactionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import com.afaneca.myfin.ui.transactions.list.TransactionListContract.Effect.*
import com.afaneca.myfin.ui.utils.toDisplayDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TransactionListViewModel @Inject constructor(
    private val getTransactionListByPageUseCase: GetTransactionListByPageUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
) : ViewModel(), TransactionListContract.ViewModel {
    private val _mainState = MutableStateFlow(TransactionListContract.MainState())

    // Derived state with grouped items
    override val mainState = _mainState
        .map { state ->
            state.copy(
                groupedItems = state.items?.groupBy { transaction ->
                    transaction.dateTimestamp.toDisplayDate("dd MMM yyyy")
                },
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TransactionListContract.MainState(),
        )

    private val _effect = EffectMutableSharedFlow<TransactionListContract.Effect>()
    override val effect = _effect.asSharedFlow()

    private val _queryDebouncedFlow = MutableStateFlow("")

    init {
        setupQueryDebouncing()
    }

    override fun triggerEvent(event: TransactionListContract.Event) {
        when (event) {
            TransactionListContract.Event.Init -> init()
            TransactionListContract.Event.Refresh -> refresh()
            TransactionListContract.Event.RefreshSilently -> refresh(showIndicator = false)
            TransactionListContract.Event.ClearQueryClicked -> {
                _mainState.update { it.copy(query = "") }
                _queryDebouncedFlow.value = ""
            }

            TransactionListContract.Event.EndOfListReached -> {
                if (!_mainState.value.canRequestMoreItems || _mainState.value.isLoadingAdditionalPage) return
                val page = _mainState.value.page + 1
                getTransactions(page = page)
            }

            is TransactionListContract.Event.QueryInputUpdated -> {
                _mainState.update { it.copy(query = event.query) }
                _queryDebouncedFlow.value = event.query
            }

            is TransactionListContract.Event.TransactionClicked -> {
                _mainState.update { it.copy(selectedTransaction = event.transaction) }
            }

            TransactionListContract.Event.NavigationIconClicked -> {
                _effect.tryEmit(OpenNavigationDrawer)
            }

            TransactionListContract.Event.ToolbarSettingsClicked -> {
                _effect.tryEmit(GoToSettings)
            }

            TransactionListContract.Event.DismissTransactionDetails -> {
                _mainState.update { it.copy(selectedTransaction = null) }
            }

            TransactionListContract.Event.AddTransactionClicked -> {
                _effect.tryEmit(GoToAddTransaction)
            }

            is TransactionListContract.Event.EditTransactionClicked -> {
                _mainState.update { it.copy(selectedTransaction = null) }
                _effect.tryEmit(GoToEditTransaction(event.transaction))
            }

            is TransactionListContract.Event.RemoveTransactionClicked -> {
                _mainState.update { it.copy(transactionPendingDeletion = event.transaction) }
            }

            TransactionListContract.Event.DismissRemoveConfirmation -> {
                _mainState.update { it.copy(transactionPendingDeletion = null) }
            }

            TransactionListContract.Event.ConfirmRemoveClicked -> deleteTransaction()
        }
    }

    private fun deleteTransaction() {
        if (_mainState.value.isDeleting) return
        val transaction = _mainState.value.transactionPendingDeletion ?: return
        _mainState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            when (deleteTransactionUseCase(DeleteTransactionUseCase.Params(transaction.transactionId))) {
                is Result.Error -> {
                    _mainState.update { it.copy(isDeleting = false) }
                    _effect.tryEmit(ShowGenericError())
                }

                is Result.Success -> {
                    _mainState.update { state ->
                        state.copy(
                            isDeleting = false,
                            selectedTransaction = null,
                            transactionPendingDeletion = null,
                            items = state.items?.filterNot {
                                it.transactionId == transaction.transactionId
                            },
                        )
                    }
                    _effect.tryEmit(ShowTransactionDeleted)
                }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun setupQueryDebouncing() {
        _queryDebouncedFlow
            .drop(1)
            .debounce(500)
            .distinctUntilChanged()
            .onEach { query ->
                getTransactions(page = 0, query = query, isRefresh = true)
            }
            .launchIn(viewModelScope)
    }

    private fun init() {
        if (_mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true) }
        getTransactions()
    }

    private fun refresh(showIndicator: Boolean = true) {
        getTransactions(isRefresh = true, showRefreshIndicator = showIndicator)
    }

    private fun getTransactions(
        page: Int = 0,
        pageSize: Int = TransactionListContract.DEFAULT_PAGE_SIZE,
        query: String? = _mainState.value.query,
        isRefresh: Boolean = false,
        showRefreshIndicator: Boolean = isRefresh,
    ) = viewModelScope.launch {
        _mainState.update {
            it.copy(
                isLoading = page == 0 && !isRefresh,
                isRefreshing = isRefresh && showRefreshIndicator,
                isLoadingAdditionalPage = page != 0,
            )
        }
        val params = GetTransactionListByPageUseCase.Params(
            page = page, pageSize = pageSize, query = query,
        )
        val result = getTransactionListByPageUseCase(params)
        when (result) {
            is Result.Error -> {
                _mainState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingAdditionalPage = false,
                    )
                }
                handleError(error = result.error)
            }
            is Result.Success -> {
                _mainState.update {
                    val updatedItems =
                        if (page == 0 || it.items.isNullOrEmpty())
                            result.data.results
                        else
                            it.items + result.data.results
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isLoadingAdditionalPage = false,
                        page = page,
                        items = updatedItems,
                        canRequestMoreItems = result.data.filteredCount != updatedItems.size,
                    )
                }
            }
        }
    }

    private fun handleError(error: GetTransactionListByPageUseCase.FeatureError) {
        _effect.tryEmit(ShowGenericError())
    }
}
