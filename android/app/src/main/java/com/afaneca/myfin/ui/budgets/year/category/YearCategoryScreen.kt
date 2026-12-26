package com.afaneca.myfin.ui.budgets.year.category

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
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
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.Effect
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.Event
import com.afaneca.myfin.ui.budgets.year.monthInText

@Composable
fun YearCategoryScreen(
    year: Int,
    categoryId: Int,
    currency: String,
    goBack: () -> Unit,
    goToBudget: (Int) -> Unit,
    goToYearPlan: (year: Int, categoryId: Int?) -> Unit,
    viewModel: YearCategoryViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var monthToCreate by rememberSaveable { mutableStateOf<Int?>(null) }

    // On every return, so a month's budget that was just edited shows here.
    LifecycleResumeEffect(year, categoryId) {
        viewModel.triggerEvent(Event.Init(year, categoryId))
        onPauseOrDispose { }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    Effect.GoBack -> goBack()
                    is Effect.GoToBudget -> goToBudget(effect.budgetId)
                    is Effect.GoToYearPlan -> goToYearPlan(effect.year, effect.categoryId)
                    is Effect.ConfirmCreateBudget -> monthToCreate = effect.month
                    is Effect.ShowGenericError -> snackbarHostState.showSnackbar(
                        message = context.getString(effect.errorMessage ?: R.string.error_generic),
                        duration = SnackbarDuration.Short,
                    )
                }
            }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        YearCategoryContent(
            uiState = uiState,
            currency = currency,
            onEvent = viewModel::triggerEvent,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        )
    }

    monthToCreate?.let { month ->
        AlertDialog(
            onDismissRequest = { monthToCreate = null },
            title = { Text(stringResource(R.string.budget_year_detail_create_title, monthInText(month), year)) },
            text = { Text(stringResource(R.string.budget_year_detail_create_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        monthToCreate = null
                        viewModel.triggerEvent(Event.CreateBudgetConfirmed(month))
                    },
                ) { Text(stringResource(R.string.budget_year_detail_create)) }
            },
            dismissButton = {
                TextButton(onClick = { monthToCreate = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
