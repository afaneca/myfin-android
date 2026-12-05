package com.afaneca.myfin.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFNoToolbarScaffold
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState

private const val SETUP_DOCS_URL = "http://myfinbudget.com/goto/wiki-initial-setup"

@Composable
fun OnboardingScreen(
    goToLogin: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.mainState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val snackbar = remember { SnackbarHostState() }
    var showConnectionError by rememberSaveable { mutableStateOf(false) }
    val loading = LocalLoadingState.current
    val openDocs = { uriHandler.openUri(SETUP_DOCS_URL) }

    LaunchedEffect(Unit) { viewModel.triggerEvent(OnboardingContract.Event.Init) }
    LaunchedEffect(state.isLoading) { loading.setLoading(state.isLoading) }
    DisposableEffect(Unit) { onDispose { loading.setLoading(false) } }
    LaunchedEffect(viewModel, lifecycle) {
        viewModel.effect.flowWithLifecycle(lifecycle, Lifecycle.State.STARTED).collect { effect ->
            when (effect) {
                OnboardingContract.Effect.GoToLogin -> goToLogin()
                OnboardingContract.Effect.ShowConnectionError -> showConnectionError = true
                OnboardingContract.Effect.ShowGenericError -> snackbar.showSnackbar(context.getString(R.string.error_generic))
                OnboardingContract.Effect.ShowInvalidUrl -> snackbar.showSnackbar(context.getString(R.string.onboarding_invalid_url))
            }
        }
    }
    BackHandler(enabled = state.isLoading || state.step != OnboardingContract.Step.Welcome) {
        viewModel.triggerEvent(OnboardingContract.Event.Back)
    }
    MFNoToolbarScaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        OnboardingContent(
            state = state,
            onEvent = viewModel::triggerEvent,
            onOpenDocs = openDocs,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        )
    }
    if (showConnectionError) {
        AlertDialog(
            onDismissRequest = { showConnectionError = false },
            title = { Text(stringResource(R.string.onboarding_connection_error_title)) },
            text = { Text(stringResource(R.string.onboarding_connection_error_message)) },
            confirmButton = {
                TextButton(onClick = { showConnectionError = false }) {
                    Text(stringResource(R.string.onboarding_try_again))
                }
            },
            dismissButton = {
                TextButton(onClick = openDocs) { Text(stringResource(R.string.onboarding_setup_guide)) }
            },
        )
    }
}
