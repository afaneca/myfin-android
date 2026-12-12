package com.afaneca.myfin.ui.budgets.breakdown

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.Effect
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.Event
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing

@Composable
fun BudgetBreakdownScreen(
    budgetId: Int,
    categoryId: Int,
    categoryName: String,
    showExpenses: Boolean,
    currency: String,
    goBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: BudgetBreakdownViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(budgetId, categoryId, showExpenses) {
        viewModel.triggerEvent(Event.Init(budgetId, categoryId, showExpenses))
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    Effect.Saved -> {
                        onSaved()
                        goBack()
                    }
                    is Effect.ShowGenericError -> snackbarHostState.showSnackbar(
                        message = context.getString(effect.errorMessage ?: R.string.error_generic),
                        duration = SnackbarDuration.Short,
                    )
                }
            }
    }

    val loadingState = LocalLoadingState.current
    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    // Leaving now would hide whether the save worked.
    BackHandler(enabled = uiState.isSaving) {}

    MFScaffoldWithBackNav(
        title = stringResource(R.string.budget_breakdown_title),
        subtitle = stringResource(
            if (showExpenses) R.string.budget_breakdown_subtitle_expenses else R.string.budget_breakdown_subtitle_income,
            categoryName,
        ),
        onNavigationIconClicked = { if (!uiState.isSaving) goBack() },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                // Above the keyboard and the pinned actions.
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                    .padding(bottom = LocalSpacing.current.largest + LocalSpacing.current.small),
            )
        },
    ) { padding ->
        BudgetBreakdownContent(
            uiState = uiState,
            currency = currency,
            onEvent = viewModel::triggerEvent,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        )
    }
}
