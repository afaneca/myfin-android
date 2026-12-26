package com.afaneca.myfin.ui.goals.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

@Composable
fun GoalsScreen(
    currency: String,
    openNavigationDrawer: () -> Unit,
    goToGoal: (Int) -> Unit,
    goToNewGoal: () -> Unit,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var isMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.triggerEvent(GoalsContract.Event.Init)
    }

    // Saving, archiving or deleting happens on other screens, so reload on return.
    LifecycleResumeEffect(Unit) {
        viewModel.triggerEvent(GoalsContract.Event.Resumed)
        onPauseOrDispose { }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    GoalsContract.Effect.OpenNavigationDrawer -> openNavigationDrawer()
                    is GoalsContract.Effect.GoToGoal -> goToGoal(effect.goalId)
                    GoalsContract.Effect.GoToNewGoal -> goToNewGoal()
                    is GoalsContract.Effect.ShowGenericError -> snackbarHostState.showSnackbar(
                        message = context.getString(effect.errorMessage ?: R.string.error_generic),
                        duration = SnackbarDuration.Short,
                    )
                }
            }
    }

    MFScaffoldWithNavDrawer(
        title = stringResource(R.string.goals),
        onNavigationIconClicked = { viewModel.triggerEvent(GoalsContract.Event.NavigationIconClicked) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            IconButton(onClick = { viewModel.triggerEvent(GoalsContract.Event.SearchClicked) }) {
                Icon(
                    painter = painterResource(R.drawable.search_24),
                    contentDescription = stringResource(R.string.goals_search),
                )
            }
            Box {
                IconButton(onClick = { isMenuOpen = true }) {
                    Icon(
                        painter = painterResource(R.drawable.more_vert_24),
                        contentDescription = stringResource(R.string.goals_more_options),
                    )
                }
                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (uiState.showArchived) R.string.goals_show_active
                                    else R.string.goals_show_archived,
                                ),
                            )
                        },
                        onClick = {
                            isMenuOpen = false
                            viewModel.triggerEvent(GoalsContract.Event.ShowArchivedToggled)
                        },
                    )
                }
            }
        },
    ) { padding ->
        GoalsContent(
            uiState = uiState,
            currency = currency,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            onRefresh = { viewModel.triggerEvent(GoalsContract.Event.Refresh) },
            onQueryUpdated = { viewModel.triggerEvent(GoalsContract.Event.QueryUpdated(it)) },
            onClearQueryClicked = { viewModel.triggerEvent(GoalsContract.Event.ClearQueryClicked) },
            onGoalClicked = { viewModel.triggerEvent(GoalsContract.Event.GoalClicked(it)) },
            onAddGoalClicked = { viewModel.triggerEvent(GoalsContract.Event.AddGoalClicked) },
        )
    }
}
