package com.afaneca.myfin.ui.goals.editor

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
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
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav

/** [goalId] is null for a new goal. [onSaved] gets whether the goal is new. */
@Composable
fun GoalEditorScreen(
    goalId: Int?,
    currency: String,
    goBack: () -> Unit,
    onSaved: (Boolean) -> Unit,
    viewModel: GoalEditorViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(goalId) {
        viewModel.triggerEvent(GoalEditorContract.Event.Init(goalId))
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    GoalEditorContract.Effect.GoBack -> goBack()
                    is GoalEditorContract.Effect.GoalSaved -> {
                        onSaved(effect.isNew)
                        goBack()
                    }
                    is GoalEditorContract.Effect.ShowGenericError -> snackbarHostState.showSnackbar(
                        message = context.getString(effect.errorMessage ?: R.string.error_generic),
                        duration = SnackbarDuration.Short,
                    )
                    is GoalEditorContract.Effect.ShowValidationError -> snackbarHostState.showSnackbar(
                        message = context.getString(effect.errorMessage),
                        duration = SnackbarDuration.Short,
                    )
                }
            }
    }

    MFScaffoldWithBackNav(
        title = stringResource(if (goalId == null) R.string.goals_new else R.string.goals_edit_title),
        onNavigationIconClicked = { viewModel.triggerEvent(GoalEditorContract.Event.BackClicked) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        GoalEditorContent(
            uiState = uiState,
            currency = currency,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            onEvent = viewModel::triggerEvent,
        )
    }
}
