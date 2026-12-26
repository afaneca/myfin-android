package com.afaneca.myfin.ui.dashboard

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFScaffoldWithNavDrawer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect

@Composable
@androidx.compose.material3.ExperimentalMaterial3Api
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    openNavigationDrawer: () -> Unit,
    goToSettings: () -> Unit,
    goToAddTransaction: () -> Unit,
    goToTransactions: () -> Unit,
    goToAccounts: () -> Unit,
    goToBudgets: () -> Unit,
    goToBudgetDetails: (Int) -> Unit,
    goToBudgetYear: (Int) -> Unit,
    goToYearCategory: (year: Int, categoryId: Int) -> Unit,
    transactionAddedEvents: Flow<Boolean>,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    fun onNavigationIconClicked() {
        viewModel.triggerEvent(DashboardContract.Event.NavigationIconClicked)
    }

    fun onToolbarSettingsClicked() {
        viewModel.triggerEvent(DashboardContract.Event.ToolbarSettingsClicked)
    }

    fun onAddTransactionClicked() {
        viewModel.triggerEvent(DashboardContract.Event.AddTransactionClicked)
    }

    fun onAccountsClicked() {
        viewModel.triggerEvent(DashboardContract.Event.AccountsClicked)
    }

    fun onBudgetsClicked() {
        viewModel.triggerEvent(DashboardContract.Event.BudgetsClicked)
    }

    fun onMonthBudgetClicked() {
        viewModel.triggerEvent(DashboardContract.Event.MonthBudgetClicked)
    }

    fun onTransactionsClicked() {
        viewModel.triggerEvent(DashboardContract.Event.TransactionsClicked)
    }

    suspend fun showGenericError(@StringRes errorMessage: Int? = null) {
        snackbarHostState.showSnackbar(
            message = context.getString(errorMessage ?: R.string.error_generic),
            withDismissAction = true,
        )
    }

    LifecycleResumeEffect(Unit) {
        viewModel.triggerEvent(DashboardContract.Event.Init)
        onPauseOrDispose { }
    }

    LaunchedEffect(transactionAddedEvents) {
        transactionAddedEvents.collect { isEditing ->
            viewModel.triggerEvent(DashboardContract.Event.RefreshSilently)
            snackbarHostState.showSnackbar(
                message = context.getString(if (isEditing) R.string.transaction_updated else R.string.transaction_added),
                duration = SnackbarDuration.Short,
            )
        }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    is DashboardContract.Effect.ShowGenericError -> showGenericError(effect.errorMessage)
                    DashboardContract.Effect.OpenNavigationDrawer -> openNavigationDrawer()
                    DashboardContract.Effect.GoToSettings -> goToSettings()
                    DashboardContract.Effect.GoToAddTransaction -> goToAddTransaction()
                    DashboardContract.Effect.GoToAccounts -> goToAccounts()
                    DashboardContract.Effect.GoToTransactions -> goToTransactions()
                    DashboardContract.Effect.GoToBudgets -> goToBudgets()
                    is DashboardContract.Effect.GoToBudgetDetails -> goToBudgetDetails(effect.budgetId)
                    is DashboardContract.Effect.GoToBudgetYear -> goToBudgetYear(effect.year)
                    is DashboardContract.Effect.GoToYearCategory -> goToYearCategory(effect.year, effect.categoryId)
                }
            }
    }

    MFScaffoldWithNavDrawer(
        title = stringResource(R.string.app_name),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        onNavigationIconClicked = { onNavigationIconClicked() },
        actions = {
            IconButton(onClick = { onToolbarSettingsClicked() }) {
                Icon(
                    painter = painterResource(id = R.drawable.settings_24),
                    contentDescription = stringResource(R.string.settings),
                )
            }
        },
    ) { padding ->
        DashboardContent(
            uiState = uiState,
            contentPadding = padding,
            modifier = Modifier
                .consumeWindowInsets(padding),
            onAddTransactionClicked = ::onAddTransactionClicked,
            onAccountsClicked = ::onAccountsClicked,
            onBudgetsClicked = ::onBudgetsClicked,
            onMonthBudgetClicked = ::onMonthBudgetClicked,
            onTransactionsClicked = ::onTransactionsClicked,
            onYearPlanClicked = { viewModel.triggerEvent(DashboardContract.Event.YearPlanClicked) },
            onFavoriteClicked = { viewModel.triggerEvent(DashboardContract.Event.FavoriteClicked(it)) },
            onRefresh = { viewModel.triggerEvent(DashboardContract.Event.Refresh) },
        )
    }
}
