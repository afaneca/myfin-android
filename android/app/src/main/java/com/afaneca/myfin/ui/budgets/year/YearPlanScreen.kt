package com.afaneca.myfin.ui.budgets.year

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.Effect
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.Event
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState

@Composable
fun YearPlanScreen(
    year: Int,
    currency: String,
    goBack: () -> Unit,
    categoryId: Int? = null,
    viewModel: YearPlanViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showHelp by rememberSaveable { mutableStateOf(false) }

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(message = context.getString(message), duration = SnackbarDuration.Short)
    }

    LaunchedEffect(year) {
        viewModel.triggerEvent(Event.Init(year, categoryId))
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    Effect.Close -> goBack()
                    is Effect.ShowGenericError -> showSnackbar(effect.errorMessage ?: R.string.error_generic)
                }
            }
    }

    val loadingState = LocalLoadingState.current
    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    MFScaffoldWithBackNav(
        title = stringResource(R.string.budget_year_planner_title, year),
        onNavigationIconClicked = { viewModel.triggerEvent(Event.BackClicked) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            IconButton(onClick = { showHelp = !showHelp }) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.budget_year_planner_help),
                    tint = if (showHelp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) { padding ->
        YearPlanContent(
            uiState = uiState,
            currency = currency,
            showHelp = showHelp,
            onEvent = viewModel::triggerEvent,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        )
    }
}
