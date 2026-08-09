package com.afaneca.myfin.ui.budgets.categorytransactions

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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav
import com.afaneca.myfin.ui.transactions.details.TransactionDeleteDialog
import com.afaneca.myfin.ui.transactions.details.TransactionDetailsBottomSheet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetCategoryTransactionsScreen(
    month: Int,
    year: Int,
    categoryId: Int,
    categoryName: String,
    categoryIconKey: String?,
    showExpenses: Boolean,
    goBack: () -> Unit,
    transactionAddedEvents: Flow<Boolean>,
    goToEditTransaction: (Transaction) -> Unit,
    viewModel: BudgetCategoryTransactionsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
    )

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(
            message = context.getString(message),
            duration = SnackbarDuration.Short,
        )
    }

    LaunchedEffect(month, year, categoryId, showExpenses) {
        viewModel.triggerEvent(
            BudgetCategoryTransactionsContract.Event.Init(
                month = month,
                year = year,
                categoryId = categoryId,
                type = if (showExpenses) TransactionType.EXPENSE else TransactionType.INCOME,
            ),
        )
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    is BudgetCategoryTransactionsContract.Effect.GoToEditTransaction -> {
                        goToEditTransaction(effect.transaction)
                    }
                    BudgetCategoryTransactionsContract.Effect.ShowTransactionDeleted -> {
                        showSnackbar(R.string.transaction_deleted)
                    }
                    is BudgetCategoryTransactionsContract.Effect.ShowGenericError -> {
                        showSnackbar(effect.errorMessage ?: R.string.error_generic)
                    }
                }
            }
        }

    LaunchedEffect(transactionAddedEvents) {
        transactionAddedEvents.collect {
            viewModel.triggerEvent(BudgetCategoryTransactionsContract.Event.Refresh)
        }
    }

    LaunchedEffect(uiState.selectedTransaction) {
        if (uiState.selectedTransaction != null) {
            sheetState.show()
        } else {
            sheetState.hide()
        }
    }

    MFScaffoldWithBackNav(
        title = categoryName,
        onNavigationIconClicked = goBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        BudgetCategoryTransactionsContent(
            uiState = uiState,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            onQueryUpdated = {
                viewModel.triggerEvent(
                    BudgetCategoryTransactionsContract.Event.QueryInputUpdated(it),
                )
            },
            onClearQueryClicked = {
                viewModel.triggerEvent(
                    BudgetCategoryTransactionsContract.Event.ClearQueryClicked,
                )
            },
            categoryIconKey = categoryIconKey,
            onTransactionClicked = {
                viewModel.triggerEvent(
                    BudgetCategoryTransactionsContract.Event.TransactionClicked(it),
                )
            },
        )

        uiState.selectedTransaction?.let { transaction ->
            TransactionDetailsBottomSheet(
                transaction = transaction,
                sheetState = sheetState,
                onDismiss = {
                    viewModel.triggerEvent(
                        BudgetCategoryTransactionsContract.Event.DismissTransactionDetails,
                    )
                },
                onEditClicked = {
                    viewModel.triggerEvent(
                        BudgetCategoryTransactionsContract.Event.EditTransactionClicked(it),
                    )
                },
                onRemoveClicked = {
                    viewModel.triggerEvent(
                        BudgetCategoryTransactionsContract.Event.RemoveTransactionClicked(it),
                    )
                },
            )
        }

        uiState.transactionPendingDeletion?.let { transaction ->
            TransactionDeleteDialog(
                transaction = transaction,
                isDeleting = uiState.isDeleting,
                onDismiss = {
                    viewModel.triggerEvent(
                        BudgetCategoryTransactionsContract.Event.DismissRemoveConfirmation,
                    )
                },
                onConfirm = {
                    viewModel.triggerEvent(
                        BudgetCategoryTransactionsContract.Event.ConfirmRemoveClicked,
                    )
                },
            )
        }
    }
}
