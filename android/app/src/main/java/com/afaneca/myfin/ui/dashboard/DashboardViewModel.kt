package com.afaneca.myfin.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetTransactionListByPageUseCase
import com.afaneca.myfin.domain.usecase.ObserveBalanceDigestUseCase
import com.afaneca.myfin.ui.common.EffectMutableSharedFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getAccountsUseCase: GetAccountsUseCase,
    private val getTransactionListByPageUseCase: GetTransactionListByPageUseCase,
    observeBalanceDigestUseCase: ObserveBalanceDigestUseCase,
) : ViewModel(), DashboardContract.ViewModel {
    private val _mainState = MutableStateFlow(DashboardContract.MainState())
    override val mainState = _mainState.asStateFlow()

    private val _effect = EffectMutableSharedFlow<DashboardContract.Effect>()
    override val effect = _effect.asSharedFlow()

    init {
        observeBalanceDigestUseCase()
            .onEach { balanceDigest ->
                _mainState.update { it.copy(balanceDigest = balanceDigest) }
            }
            .launchIn(viewModelScope)
    }

    override fun triggerEvent(event: DashboardContract.Event) {
        when (event) {
            DashboardContract.Event.Init -> init()
            DashboardContract.Event.Refresh -> {
                loadDashboard(showLoading = false, showRefreshIndicator = true)
            }
            DashboardContract.Event.NavigationIconClicked -> {
                _effect.tryEmit(DashboardContract.Effect.OpenNavigationDrawer)
            }
            DashboardContract.Event.ToolbarSettingsClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToSettings)
            }
            DashboardContract.Event.AddTransactionShortcutClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToAddTransaction)
            }
            DashboardContract.Event.TransactionsShortcutClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToTransactions)
            }
            DashboardContract.Event.AccountsShortcutClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToAccounts)
            }
            DashboardContract.Event.BudgetsShortcutClicked -> {
                _effect.tryEmit(DashboardContract.Effect.GoToBudgets)
            }
        }
    }

    private fun init() {
        if (mainState.value.isInitialized) return
        _mainState.update { it.copy(isInitialized = true) }
        loadDashboard(showLoading = true)
    }

    private fun loadDashboard(
        showLoading: Boolean,
        showRefreshIndicator: Boolean = false,
    ) = viewModelScope.launch {
        _mainState.update {
            it.copy(
                isLoading = showLoading,
                isRefreshing = showRefreshIndicator,
            )
        }

        val accountsResult = async { getAccountsUseCase(Unit) }
        val transactionsResult = async {
            getTransactionListByPageUseCase(
                GetTransactionListByPageUseCase.Params(
                    page = 0,
                    pageSize = RECENT_TRANSACTION_LIMIT,
                ),
            )
        }

        val accounts = accountsResult.await()
        val transactions = transactionsResult.await()
        val hasError = accounts is Result.Error || transactions is Result.Error

        _mainState.update { state ->
            state.copy(
                isLoading = false,
                isRefreshing = false,
                accountCount = when (accounts) {
                    is Result.Success -> accounts.data.size
                    is Result.Error -> state.accountCount
                },
                recentTransactions = when (transactions) {
                    is Result.Success -> transactions.data.results
                    is Result.Error -> state.recentTransactions
                },
            )
        }

        if (hasError) {
            _effect.tryEmit(DashboardContract.Effect.ShowGenericError())
        }
    }

    private companion object {
        const val RECENT_TRANSACTION_LIMIT = 5
    }
}
