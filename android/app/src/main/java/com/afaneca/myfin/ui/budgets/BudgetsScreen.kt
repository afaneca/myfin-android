package com.afaneca.myfin.ui.budgets

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFScaffoldWithNavDrawer
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    currency: String,
    openNavigationDrawer: () -> Unit,
    goToSettings: () -> Unit,
    goToBudgetDetails: (Int) -> Unit,
    goToBudgetYear: (Int) -> Unit,
    viewModel: BudgetsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(
            message = context.getString(message),
            duration = SnackbarDuration.Short,
        )
    }

    LifecycleResumeEffect(Unit) {
        viewModel.triggerEvent(BudgetsContract.Event.Init)
        onPauseOrDispose { }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    BudgetsContract.Effect.OpenNavigationDrawer -> openNavigationDrawer()
                    BudgetsContract.Effect.GoToSettings -> goToSettings()
                    is BudgetsContract.Effect.GoToBudgetYear -> goToBudgetYear(effect.year)
                    is BudgetsContract.Effect.ShowGenericError -> {
                        showSnackbar(effect.errorMessage ?: R.string.error_generic)
                    }
                }
            }
    }

    MFScaffoldWithNavDrawer(
        title = stringResource(R.string.budgets_toolbar_title),
        onNavigationIconClicked = {
            viewModel.triggerEvent(BudgetsContract.Event.NavigationIconClicked)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            if (uiState.isYearToDateAvailable) {
                IconButton(
                    onClick = {
                        viewModel.triggerEvent(BudgetsContract.Event.YearToDateClicked)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = stringResource(R.string.budgets_year_to_date),
                    )
                }
            }
            IconButton(
                onClick = {
                    viewModel.triggerEvent(BudgetsContract.Event.ToolbarSettingsClicked)
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.settings_24),
                    contentDescription = stringResource(R.string.settings),
                )
            }
        },
    ) { padding ->
        BudgetsContent(
            uiState = uiState,
            currency = currency,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            onQueryUpdated = {
                viewModel.triggerEvent(BudgetsContract.Event.QueryInputUpdated(it))
            },
            onEndOfListReached = {
                viewModel.triggerEvent(BudgetsContract.Event.EndOfListReached)
            },
            onClearQueryClicked = {
                viewModel.triggerEvent(BudgetsContract.Event.ClearQueryClicked)
            },
            onRefresh = {
                viewModel.triggerEvent(BudgetsContract.Event.Refresh)
            },
            onBudgetClicked = {
                goToBudgetDetails(it.id)
            },
            onAnnualEvent = viewModel::triggerEvent,
        )
    }
}
