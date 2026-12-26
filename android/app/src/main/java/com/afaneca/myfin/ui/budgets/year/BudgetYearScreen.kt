package com.afaneca.myfin.ui.budgets.year

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav

@Composable
fun BudgetYearScreen(
    year: Int,
    currency: String,
    goBack: () -> Unit,
    goToYearPlan: (Int) -> Unit,
    goToCategory: (year: Int, categoryId: Int) -> Unit,
    goToBudget: (Int) -> Unit,
    viewModel: BudgetYearViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var showCreateBudget by rememberSaveable { mutableStateOf(false) }

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(message = context.getString(message), duration = SnackbarDuration.Short)
    }

    // On every return, so the year reflects what was just planned.
    LifecycleResumeEffect(year) {
        viewModel.triggerEvent(Event.Init(year))
        onPauseOrDispose { }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    is BudgetYearContract.Effect.GoToYearPlan -> goToYearPlan(effect.year)
                    is BudgetYearContract.Effect.GoToCategory -> goToCategory(effect.year, effect.categoryId)
                    is BudgetYearContract.Effect.GoToBudget -> goToBudget(effect.budgetId)
                    is BudgetYearContract.Effect.ConfirmCreateBudget -> showCreateBudget = true
                    is BudgetYearContract.Effect.ShowGenericError -> {
                        showSnackbar(effect.errorMessage ?: R.string.error_generic)
                    }
                }
            }
    }

    MFScaffoldWithBackNav(
        title = stringResource(R.string.budget_year_title),
        onNavigationIconClicked = goBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            IconButton(onClick = { showAbout = true }) {
                Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.budget_year_about))
            }
            if (uiState.plan != null) {
                IconButton(onClick = { viewModel.triggerEvent(Event.PlanClicked) }) {
                    Icon(Icons.Filled.Tune, contentDescription = stringResource(R.string.budget_year_planner_open))
                }
            }
        },
    ) { padding ->
        BudgetYearContent(
            uiState = uiState,
            currency = currency,
            onEvent = viewModel::triggerEvent,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        )
        if (showCreateBudget) {
            AlertDialog(
                onDismissRequest = { showCreateBudget = false },
                title = { Text(stringResource(R.string.budget_year_detail_create_title, monthInText(1), uiState.year)) },
                text = { Text(stringResource(R.string.budget_year_detail_create_text)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showCreateBudget = false
                            viewModel.triggerEvent(Event.CreateBudgetConfirmed)
                        },
                    ) { Text(stringResource(R.string.budget_year_detail_create)) }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateBudget = false }) { Text(stringResource(R.string.cancel)) }
                },
            )
        }
        if (showAbout) {
            AlertDialog(
                onDismissRequest = { showAbout = false },
                title = { Text(stringResource(R.string.budget_year_title)) },
                text = {
                    Text(
                        stringResource(
                            if (uiState.plan != null) R.string.budget_year_plan_description else R.string.budget_year_description,
                        ),
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showAbout = false }) { Text(stringResource(R.string.annual_close)) }
                },
            )
        }
    }
}
