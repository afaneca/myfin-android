package com.afaneca.myfin.ui.budgets.categories

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFBottomSheet
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetCategoriesScreen(
    budgetId: Int,
    currency: String,
    initialShowExpenses: Boolean,
    initialCategoryId: Int? = null,
    initialFilter: BudgetCategoryFilter = BudgetCategoryFilter.ALL,
    goBack: () -> Unit,
    goToCategoryTransactions: (
        month: Int,
        year: Int,
        categoryId: Int,
        categoryName: String,
        categoryIconKey: String?,
        showExpenses: Boolean,
    ) -> Unit,
    goToBudgetYear: (Int) -> Unit = {},
    goToBreakdown: (categoryId: Int, categoryName: String, showExpenses: Boolean) -> Unit = { _, _, _ -> },
    breakdownSavedEvents: Flow<Unit> = emptyFlow(),
    viewModel: BudgetCategoriesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val categoryDetailsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var isPlannedAmountDialogVisible by remember(uiState.categoryDetails?.category?.id) {
        mutableStateOf(false)
    }

    suspend fun showSnackbar(@StringRes message: Int) {
        snackbarHostState.showSnackbar(
            message = context.getString(message),
            duration = SnackbarDuration.Short,
        )
    }

    LaunchedEffect(budgetId, initialShowExpenses, initialFilter) {
        // Coming back from another screen keeps the selected tab.
        if (uiState.requestedBudgetId != budgetId || uiState.budget == null) {
            viewModel.triggerEvent(
                BudgetCategoriesContract.Event.Init(
                    budgetId = budgetId,
                    showExpenses = initialShowExpenses,
                    filter = initialFilter,
                ),
            )
        }
    }

    LaunchedEffect(breakdownSavedEvents) {
        breakdownSavedEvents.collect {
            viewModel.triggerEvent(BudgetCategoriesContract.Event.BreakdownSaved)
            showSnackbar(R.string.budget_category_updated)
        }
    }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    BudgetCategoriesContract.Effect.ShowCategoryUpdated -> {
                        showSnackbar(R.string.budget_category_updated)
                    }
                    is BudgetCategoriesContract.Effect.ShowGenericError -> {
                        showSnackbar(effect.errorMessage ?: R.string.error_generic)
                    }
                }
            }
    }

    fun openBreakdown(details: BudgetCategoriesContract.CategoryDetailsState) {
        isPlannedAmountDialogVisible = false
        viewModel.triggerEvent(BudgetCategoriesContract.Event.CategoryDetailsDismissed)
        scope.launch { categoryDetailsSheetState.hide() }
        goToBreakdown(details.category.id, details.category.name, details.showExpenses)
    }

    MFScaffoldWithBackNav(
        title = stringResource(
            when (initialFilter) {
                BudgetCategoryFilter.OVER_BUDGET -> R.string.budget_details_over_budget
                BudgetCategoryFilter.UNDER_BUDGET -> R.string.budget_details_under_budget
                BudgetCategoryFilter.ALL -> if (uiState.showExpenses) {
                    R.string.budget_categories_expenses_title
                } else {
                    R.string.budget_categories_income_title
                }
            },
        ),
        onNavigationIconClicked = goBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        BudgetCategoriesContent(
            uiState = uiState,
            currency = currency,
            initialCategoryId = initialCategoryId,
            onQueryUpdated = {
                viewModel.triggerEvent(BudgetCategoriesContract.Event.QueryInputUpdated(it))
            },
            onClearQueryClicked = {
                viewModel.triggerEvent(BudgetCategoriesContract.Event.ClearQueryClicked)
            },
            onCategoryTypeSelected = {
                viewModel.triggerEvent(BudgetCategoriesContract.Event.CategoryTypeSelected(it))
            },
            onCategoryClicked = { category ->
                viewModel.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(category))
            },
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
        )

        LaunchedEffect(uiState.categoryDetails != null) {
            if (uiState.categoryDetails != null) {
                categoryDetailsSheetState.show()
            } else {
                categoryDetailsSheetState.hide()
            }
        }

        uiState.categoryDetails?.let { categoryDetails ->
            ModalBottomSheet(
                onDismissRequest = {
                    viewModel.triggerEvent(BudgetCategoriesContract.Event.CategoryDetailsDismissed)
                },
                sheetState = categoryDetailsSheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                contentWindowInsets = {
                    WindowInsets.safeDrawing.union(WindowInsets.ime)
                },
            ) {
                MFBottomSheet(
                    title = categoryDetails.category.name,
                    onDismissClicked = {
                        viewModel.triggerEvent(BudgetCategoriesContract.Event.CategoryDetailsDismissed)
                    },
                ) {
                    BudgetCategoryDetailsContent(
                        state = categoryDetails,
                        currency = currency,
                        onEditPlannedAmountClicked = {
                            if (categoryDetails.items.isEmpty()) {
                                isPlannedAmountDialogVisible = true
                            } else {
                                openBreakdown(categoryDetails)
                            }
                        },
                        onViewTransactionsClicked = {
                            uiState.budget?.let { budget ->
                                viewModel.triggerEvent(
                                    BudgetCategoriesContract.Event.CategoryDetailsDismissed,
                                )
                                scope.launch { categoryDetailsSheetState.hide() }
                                goToCategoryTransactions(
                                    budget.month,
                                    budget.year,
                                    categoryDetails.category.id,
                                    categoryDetails.category.name,
                                    categoryDetails.category.iconKey,
                                    categoryDetails.showExpenses,
                                )
                            }
                        },
                        annualRows = uiState.annualRows,
                        isBudgetOpen = uiState.budget?.isOpen == true,
                        onOpenYear = { year ->
                            viewModel.triggerEvent(BudgetCategoriesContract.Event.CategoryDetailsDismissed)
                            scope.launch { categoryDetailsSheetState.hide() }
                            goToBudgetYear(year)
                        },
                    )
                }
            }
        }

        if (isPlannedAmountDialogVisible) {
            uiState.categoryDetails?.let { categoryDetails ->
                BudgetCategoryPlannedAmountDialog(
                    state = categoryDetails,
                    currency = currency,
                    onDismiss = {
                        isPlannedAmountDialogVisible = false
                    },
                    onSave = { amount ->
                        viewModel.triggerEvent(
                            BudgetCategoriesContract.Event.PlannedAmountUpdated(amount),
                        )
                        viewModel.triggerEvent(
                            BudgetCategoriesContract.Event.PlannedAmountSaveClicked,
                        )
                        isPlannedAmountDialogVisible = false
                    },
                    onSplitIntoItems = if (categoryDetails.category.supportsItems) {
                        { openBreakdown(categoryDetails) }
                    } else {
                        null
                    },
                )
            }
        }

    }
}
