package com.afaneca.myfin.ui.budgets.details

import androidx.annotation.StringRes
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoryFilter
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFBottomSheet
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.theme.LocalSpacing
import kotlinx.coroutines.flow.collect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetDetailsScreen(
    budgetId: Int,
    currency: String,
    goBack: () -> Unit,
    goToBudgetCategories: (Boolean, Int?, BudgetCategoryFilter) -> Unit,
    goToTransactions: () -> Unit,
    viewModel: BudgetDetailsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val descriptionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(
            message = context.getString(message),
            duration = SnackbarDuration.Short,
        )
    }

    LifecycleResumeEffect(budgetId) {
        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(budgetId))
        onPauseOrDispose { }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    BudgetDetailsContract.Effect.GoToTransactions -> goToTransactions()
                    is BudgetDetailsContract.Effect.ShowGenericError -> {
                        showSnackbar(effect.errorMessage ?: R.string.error_generic)
                    }
                }
            }
    }

    MFScaffoldWithBackNav(
        title = stringResource(R.string.budget_details_toolbar_title),
        onNavigationIconClicked = goBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        BudgetDetailsContent(
            uiState = uiState,
            currency = currency,
            onDescriptionEditClicked = {
                viewModel.triggerEvent(BudgetDetailsContract.Event.DescriptionEditClicked)
            },
            onBudgetStatusClicked = {
                viewModel.triggerEvent(BudgetDetailsContract.Event.BudgetStatusClicked)
            },
            onViewAllCategoriesClicked = goToBudgetCategories,
            onTransactionsClicked = {
                viewModel.triggerEvent(BudgetDetailsContract.Event.TransactionsClicked)
            },
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        )
        uiState.descriptionEditor?.let { description ->
            ModalBottomSheet(
                onDismissRequest = {
                    viewModel.triggerEvent(BudgetDetailsContract.Event.DescriptionDismissed)
                },
                sheetState = descriptionSheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = {
                    WindowInsets.safeDrawing.union(WindowInsets.ime)
                },
            ) {
                val spacing = LocalSpacing.current
                MFBottomSheet(
                    title = stringResource(R.string.description),
                    onDismissClicked = {
                        viewModel.triggerEvent(BudgetDetailsContract.Event.DescriptionDismissed)
                    },
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = spacing.medium)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(spacing.small),
                    ) {
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = description,
                            onValueChange = {
                                viewModel.triggerEvent(
                                    BudgetDetailsContract.Event.DescriptionUpdated(it),
                                )
                            },
                            label = { Text(stringResource(R.string.description)) },
                            minLines = 4,
                            maxLines = 8,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                            ),
                            shape = MaterialTheme.shapes.large,
                            colors = mfOutlinedTextFieldColors(),
                        )
                        MFPrimaryButton(
                            text = stringResource(R.string.save),
                            isEnabled = !uiState.isSavingDescription,
                            onClick = {
                                viewModel.triggerEvent(
                                    BudgetDetailsContract.Event.DescriptionSaveClicked,
                                )
                            },
                        )
                    }
                }
            }
        }

    }
}
