package com.afaneca.myfin.ui.transactions.add

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Category
import com.afaneca.myfin.domain.model.Entity
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.ui.common.nav.LocalBottomSheetDismissInterceptor
import java.math.BigDecimal

@Composable
fun AddTransactionScreen(
    viewModel: AddTransactionViewModel = hiltViewModel(),
    onTransactionSaved: (Boolean) -> Unit,
    goBackToList: () -> Unit,
    initialTransaction: Transaction? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val registerDismissInterceptor = LocalBottomSheetDismissInterceptor.current
    var showDiscardConfirmation by remember { mutableStateOf(false) }

    fun requestDismiss() {
        if (uiState.hasChanges) {
            showDiscardConfirmation = true
        } else {
            goBackToList()
        }
    }

    DisposableEffect(registerDismissInterceptor, uiState.hasChanges) {
        registerDismissInterceptor(if (uiState.hasChanges) ({ showDiscardConfirmation = true }) else null)
        onDispose { registerDismissInterceptor(null) }
    }

    BackHandler(enabled = uiState.hasChanges && !showDiscardConfirmation) {
        showDiscardConfirmation = true
    }

    suspend fun showGenericError(@StringRes errorMessage: Int? = null) {
        snackbarHostState.showSnackbar(
            message = context.getString(errorMessage ?: R.string.error_generic),
            withDismissAction = true,
        )
    }

    LaunchedEffect(Unit) {
        viewModel.triggerEvent(AddTransactionContract.Event.Init(initialTransaction))
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    is AddTransactionContract.Effect.ShowGenericError -> showGenericError(effect.errorMessage)
                    is AddTransactionContract.Effect.GoBackToList -> {
                        goBackToList()
                        onTransactionSaved(effect.isEditing)
                    }
                }
            }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        AddTransactionContent(
            uiState = uiState,
            onTypeUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.TypeUpdated(it)) },
            isEditing = initialTransaction != null,
            onDismissClicked = ::requestDismiss,
            onDateUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.DateUpdated(it)) },
            onAmountUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.AmountUpdated(it)) },
            onAccountFromUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.AccountFromUpdated(it)) },
            onAccountToUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.AccountToUpdated(it)) },
            onCategoryUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.CategoryUpdated(it)) },
            onEntityUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.EntityUpdated(it)) },
            onDescriptionUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.DescriptionUpdated(it)) },
            onIsEssentialUpdated = { viewModel.triggerEvent(AddTransactionContract.Event.IsEssentialUpdated(it)) },
            onAutoCategorizeClicked = { viewModel.triggerEvent(AddTransactionContract.Event.AutoCategorizeClicked) },
            onSaveClicked = { viewModel.triggerEvent(AddTransactionContract.Event.SaveClicked) },
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    if (showDiscardConfirmation) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmation = false },
            title = { Text(text = stringResource(R.string.discard_transaction_title)) },
            text = { Text(text = stringResource(R.string.discard_transaction_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirmation = false
                        goBackToList()
                    },
                ) {
                    Text(text = stringResource(R.string.discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirmation = false }) {
                    Text(text = stringResource(R.string.keep_editing))
                }
            },
        )
    }
}
