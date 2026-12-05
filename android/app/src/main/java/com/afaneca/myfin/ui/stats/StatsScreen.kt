package com.afaneca.myfin.ui.stats

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFScaffoldWithNavDrawer
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    openNavigationDrawer: () -> Unit,
    goToSettings: () -> Unit,
    goToAddTransaction: () -> Unit,
    goToTransactions: () -> Unit,
    goToAccounts: () -> Unit,
    goToBudgets: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    suspend fun showSnackbar(@StringRes errorMessage: Int?) {
        snackbarHostState.showSnackbar(
            message = context.getString(errorMessage ?: R.string.error_generic),
            duration = SnackbarDuration.Short,
        )
    }

    LaunchedEffect(Unit) {
        viewModel.triggerEvent(StatsContract.Event.Init)
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    StatsContract.Effect.OpenNavigationDrawer -> openNavigationDrawer()
                    StatsContract.Effect.GoToSettings -> goToSettings()
                    StatsContract.Effect.GoToAddTransaction -> goToAddTransaction()
                    StatsContract.Effect.GoToTransactions -> goToTransactions()
                    StatsContract.Effect.GoToAccounts -> goToAccounts()
                    StatsContract.Effect.GoToBudgets -> goToBudgets()
                    is StatsContract.Effect.ShowGenericError -> showSnackbar(effect.errorMessage)
                }
            }
    }

    MFScaffoldWithNavDrawer(
        title = stringResource(R.string.stats_toolbar_title),
        onNavigationIconClicked = {
            viewModel.triggerEvent(StatsContract.Event.NavigationIconClicked)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            IconButton(
                onClick = {
                    viewModel.triggerEvent(StatsContract.Event.ToolbarSettingsClicked)
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.settings_24),
                    contentDescription = stringResource(R.string.settings),
                )
            }
        },
    ) { padding ->
        StatsContent(
            uiState = uiState,
            contentPadding = padding,
            modifier = Modifier.consumeWindowInsets(padding),
            onAddTransactionClicked = {
                viewModel.triggerEvent(StatsContract.Event.AddTransactionClicked)
            },
            onTransactionsClicked = {
                viewModel.triggerEvent(StatsContract.Event.TransactionsClicked)
            },
            onAccountsClicked = {
                viewModel.triggerEvent(StatsContract.Event.AccountsClicked)
            },
            onBudgetsClicked = {
                viewModel.triggerEvent(StatsContract.Event.BudgetsClicked)
            },
            onDimensionSelected = {
                viewModel.triggerEvent(StatsContract.Event.DimensionSelected(it))
            },
            onItemSelected = {
                viewModel.triggerEvent(StatsContract.Event.ItemSelected(it))
            },
            onRefresh = {
                viewModel.triggerEvent(StatsContract.Event.Refresh)
            },
        )
    }
}
