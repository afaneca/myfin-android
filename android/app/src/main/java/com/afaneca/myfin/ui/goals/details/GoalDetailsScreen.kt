package com.afaneca.myfin.ui.goals.details

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

@Composable
fun GoalDetailsScreen(
    goalId: Int,
    currency: String,
    goBack: () -> Unit,
    goToEdit: (Int) -> Unit,
    onGoalDeleted: () -> Unit,
    viewModel: GoalDetailsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(message = context.getString(message), duration = SnackbarDuration.Short)
    }

    LaunchedEffect(goalId) {
        viewModel.triggerEvent(GoalDetailsContract.Event.Init(goalId))
    }

    // The goal may have been edited on the next screen.
    LifecycleResumeEffect(goalId) {
        viewModel.triggerEvent(GoalDetailsContract.Event.Resumed)
        onPauseOrDispose { }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    GoalDetailsContract.Effect.GoBack -> goBack()
                    is GoalDetailsContract.Effect.GoToEdit -> goToEdit(effect.goalId)
                    is GoalDetailsContract.Effect.ShowArchiveChanged -> showSnackbar(
                        if (effect.isArchived) R.string.goals_archived else R.string.goals_unarchived,
                    )
                    GoalDetailsContract.Effect.GoalDeleted -> onGoalDeleted()
                    is GoalDetailsContract.Effect.ShowGenericError -> showSnackbar(
                        effect.errorMessage ?: R.string.error_generic,
                    )
                }
            }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        GoalDetailsContent(
            uiState = uiState,
            currency = currency,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            onBackClicked = { viewModel.triggerEvent(GoalDetailsContract.Event.BackClicked) },
            onEditClicked = { viewModel.triggerEvent(GoalDetailsContract.Event.EditClicked) },
            onArchiveToggled = { viewModel.triggerEvent(GoalDetailsContract.Event.ArchiveToggled) },
            onDeleteClicked = { viewModel.triggerEvent(GoalDetailsContract.Event.DeleteClicked) },
        )
    }

    val goal = uiState.goal
    if (uiState.isDeleteConfirmationOpen && goal != null) {
        AlertDialog(
            onDismissRequest = { viewModel.triggerEvent(GoalDetailsContract.Event.DismissDeleteConfirmation) },
            title = { Text(stringResource(R.string.goals_delete_title)) },
            text = { Text(stringResource(R.string.goals_delete_message, goal.name)) },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isMutating,
                    onClick = { viewModel.triggerEvent(GoalDetailsContract.Event.ConfirmDeleteClicked) },
                ) {
                    Text(text = stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isMutating,
                    onClick = { viewModel.triggerEvent(GoalDetailsContract.Event.DismissDeleteConfirmation) },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
