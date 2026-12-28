package com.afaneca.myfin.ui.accounts

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.ui.common.MFScaffoldWithNavDrawer
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    currency: String,
    openNavigationDrawer: () -> Unit,
    goToSettings: () -> Unit,
    initialTypeFilter: AccountType? = null,
    viewModel: AccountsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val editorSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(
            message = context.getString(message),
            duration = SnackbarDuration.Short,
        )
    }

    LaunchedEffect(initialTypeFilter) {
        if (!viewModel.mainState.value.isInitialized) {
            viewModel.triggerEvent(AccountsContract.Event.TypeFilterUpdated(initialTypeFilter))
            viewModel.triggerEvent(AccountsContract.Event.Init)
        }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    AccountsContract.Effect.OpenNavigationDrawer -> openNavigationDrawer()
                    AccountsContract.Effect.GoToSettings -> goToSettings()
                    is AccountsContract.Effect.ShowGenericError -> {
                        showSnackbar(effect.errorMessage ?: R.string.error_generic)
                    }
                    is AccountsContract.Effect.ShowValidationError -> showSnackbar(effect.errorMessage)
                    is AccountsContract.Effect.ShowAccountSaved -> {
                        showSnackbar(
                            if (effect.isEditing) R.string.account_updated else R.string.account_added,
                        )
                    }
                    AccountsContract.Effect.ShowAccountDeleted -> showSnackbar(R.string.account_deleted)
                }
            }
    }

    MFScaffoldWithNavDrawer(
        title = stringResource(R.string.accounts_toolbar_title),
        onNavigationIconClicked = {
            viewModel.triggerEvent(AccountsContract.Event.NavigationIconClicked)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            IconButton(
                onClick = {
                    viewModel.triggerEvent(AccountsContract.Event.ToolbarSettingsClicked)
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.settings_24),
                    contentDescription = stringResource(R.string.settings),
                )
            }
        },
    ) { padding ->
        AccountsContent(
            uiState = uiState,
            currency = currency,

            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            onLoadMore = { viewModel.triggerEvent(AccountsContract.Event.LoadMore) },
            onRetry = { viewModel.triggerEvent(AccountsContract.Event.Retry) },
            onQueryUpdated = {
                viewModel.triggerEvent(AccountsContract.Event.QueryUpdated(it))
            },
            onClearQueryClicked = {
                viewModel.triggerEvent(AccountsContract.Event.ClearQueryClicked)
            },
            onTypeFilterUpdated = {
                viewModel.triggerEvent(AccountsContract.Event.TypeFilterUpdated(it))
            },
            onAddAccountClicked = {
                viewModel.triggerEvent(AccountsContract.Event.AddAccountClicked)
            },
            onEditAccountClicked = {
                viewModel.triggerEvent(AccountsContract.Event.EditAccountClicked(it))
            },
        )

        uiState.editor?.let { editor ->
            ModalBottomSheet(
                onDismissRequest = {
                    viewModel.triggerEvent(AccountsContract.Event.DismissEditor)
                },
                sheetState = editorSheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = {
                    WindowInsets.safeDrawing.union(WindowInsets.ime)
                },
            ) {
                AccountEditorContent(
                    editor = editor,
                    isSaving = uiState.isSaving,
                    isDeleting = uiState.isDeleting,
                    onDismissClicked = {
                        viewModel.triggerEvent(AccountsContract.Event.DismissEditor)
                    },
                    onNameUpdated = {
                        viewModel.triggerEvent(AccountsContract.Event.EditorNameUpdated(it))
                    },
                    onTypeUpdated = {
                        viewModel.triggerEvent(AccountsContract.Event.EditorTypeUpdated(it))
                    },
                    onColorGradientUpdated = {
                        viewModel.triggerEvent(AccountsContract.Event.EditorColorGradientUpdated(it))
                    },
                    onDescriptionUpdated = {
                        viewModel.triggerEvent(AccountsContract.Event.EditorDescriptionUpdated(it))
                    },
                    onStatusUpdated = {
                        viewModel.triggerEvent(AccountsContract.Event.EditorStatusUpdated(it))
                    },
                    onExcludeFromBudgetsUpdated = {
                        viewModel.triggerEvent(
                            AccountsContract.Event.EditorExcludeFromBudgetsUpdated(it),
                        )
                    },
                    onRemoveClicked = {
                        editor.account?.let { account ->
                            viewModel.triggerEvent(
                                AccountsContract.Event.RemoveAccountClicked(account),
                            )
                        }
                    },
                    onSaveClicked = {
                        viewModel.triggerEvent(AccountsContract.Event.SaveClicked)
                    },
                )
            }
        }

        uiState.accountPendingDeletion?.let { account ->
            AccountDeleteDialog(
                account = account,
                isDeleting = uiState.isDeleting,
                onDismiss = {
                    viewModel.triggerEvent(AccountsContract.Event.DismissRemoveConfirmation)
                },
                onConfirm = {
                    viewModel.triggerEvent(AccountsContract.Event.ConfirmRemoveClicked)
                },
            )
        }
    }
}

@Composable
private fun AccountDeleteDialog(
    account: UserAccount,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.account_delete_title)) },
        text = {
            Text(stringResource(R.string.account_delete_message, account.name))
        },
        confirmButton = {
            TextButton(enabled = !isDeleting, onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.account_remove_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !isDeleting, onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
