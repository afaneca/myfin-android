package com.afaneca.myfin.ui.budgets.categories

import androidx.annotation.StringRes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetCategoriesScreen(
    budgetId: Int,
    currency: String,
    initialShowExpenses: Boolean,
    goBack: () -> Unit,
    viewModel: BudgetCategoriesViewModel = hiltViewModel(),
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

    LaunchedEffect(budgetId, initialShowExpenses) {
        viewModel.triggerEvent(
            BudgetCategoriesContract.Event.Init(
                budgetId = budgetId,
                showExpenses = initialShowExpenses,
            ),
        )
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    is BudgetCategoriesContract.Effect.ShowGenericError -> {
                        showSnackbar(effect.errorMessage ?: R.string.error_generic)
                    }
                }
            }
    }

    MFScaffoldWithBackNav(
        title = stringResource(
            if (uiState.showExpenses) {
                R.string.budget_categories_expenses_title
            } else {
                R.string.budget_categories_income_title
            },
        ),
        onNavigationIconClicked = goBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        BudgetCategoriesContent(
            uiState = uiState,
            currency = currency,
            onQueryUpdated = {
                viewModel.triggerEvent(BudgetCategoriesContract.Event.QueryInputUpdated(it))
            },
            onClearQueryClicked = {
                viewModel.triggerEvent(BudgetCategoriesContract.Event.ClearQueryClicked)
            },
            onCategoryTypeSelected = {
                viewModel.triggerEvent(BudgetCategoriesContract.Event.CategoryTypeSelected(it))
            },
            modifier = Modifier
                .padding(padding),
        )
    }
}
