package com.afaneca.myfin.ui.budgets.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.ui.budgets.categories.BudgetCategoryFilter
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.model.BudgetAnnualRows
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.BudgetRowAnnual
import com.afaneca.myfin.ui.budgets.year.AnnualRowBadge
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.MFSecondaryButton
import com.afaneca.myfin.ui.common.categoryIconForKey
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.colorGradientColors
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DateFormatSymbols
import com.afaneca.myfin.ui.utils.appLocale
import kotlin.math.roundToInt

@Composable
fun BudgetDetailsContent(
    uiState: BudgetDetailsContract.MainState,
    currency: String,
    modifier: Modifier = Modifier,
    onDescriptionEditClicked: () -> Unit,
    onBudgetStatusClicked: () -> Unit,
    onViewAllCategoriesClicked: (Boolean, Int?, BudgetCategoryFilter) -> Unit,
    onTransactionsClicked: () -> Unit,
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    val budget = uiState.budget
    if (budget == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {}
        return
    }

    var showExpenses by rememberSaveable(budget.month, budget.year) { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            // Inside the scroll, so the last card can move clear of the navigation bar.
            .navigationBarsPadding()
            .padding(horizontal = spacing.large, vertical = spacing.medium),
        verticalArrangement = Arrangement.spacedBy(spacing.medium),
    ) {
        BudgetSummaryCard(budget = budget, currency = currency)
        BudgetDescriptionCard(
            budget = budget,
            onDescriptionEditClicked = onDescriptionEditClicked,
        )
        BudgetStatsGrid(
            budget = budget,
            currency = currency,
            showExpenses = showExpenses,
            onTransactionsClicked = onTransactionsClicked,
            onOverBudgetClicked = {
                onViewAllCategoriesClicked(showExpenses, null, BudgetCategoryFilter.OVER_BUDGET)
            },
            onUnderBudgetClicked = {
                onViewAllCategoriesClicked(showExpenses, null, BudgetCategoryFilter.UNDER_BUDGET)
            },
            onCategoriesClicked = {
                onViewAllCategoriesClicked(showExpenses, null, BudgetCategoryFilter.ALL)
            },
        )
        BudgetCategoriesCard(
            budget = budget,
            annualRows = uiState.annualRows,
            currency = currency,
            showExpenses = showExpenses,
            onShowExpensesChanged = { showExpenses = it },
            onViewAllCategoriesClicked = {
                onViewAllCategoriesClicked(showExpenses, null, BudgetCategoryFilter.ALL)
            },
            onCategoryClicked = { categoryId ->
                onViewAllCategoriesClicked(showExpenses, categoryId, BudgetCategoryFilter.ALL)
            },
        )
        BudgetStatusCard(
            budget = budget,
            isSavingStatus = uiState.isSavingStatus,
            onStatusClicked = onBudgetStatusClicked,
        )
        Spacer(modifier = Modifier.height(spacing.small))
    }
}

@Composable
private fun BudgetSummaryCard(
    budget: BudgetDetails,
    currency: String,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = LocalSpacing.current
    val expenses = budget.summaryExpenses()
    val income = budget.summaryIncome()
    val balance = if (budget.isOpen) budget.plannedBalance() else budget.currentBalance()
    val total = expenses + income
    val expensesShare = if (total.signum() == 0) {
        0.5f
    } else {
        expenses.divide(total, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    }
    val incomeShare = (1f - expensesShare).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.calendar_24),
                    contentDescription = null,
                    tint = colors.tertiary,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.width(spacing.medium))
                Text(
                    text = budget.monthLabel(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(spacing.extraSmall))
                Text(
                    text = budget.year.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, if (budget.isOpen) colors.tertiary else colors.error),
                ) {
                    Text(
                        text = stringResource(if (budget.isOpen) R.string.budget_open else R.string.budget_closed),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        color = if (budget.isOpen) colors.tertiary else colors.error,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.large))
            Text(
                text = balance.formatAsBudgetCurrency(currency),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = if (balance < BigDecimal.ZERO) colors.error else colors.tertiary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                text = stringResource(
                    if (budget.isOpen) R.string.budget_details_estimated_balance
                    else R.string.budget_details_actual_balance,
                ),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(spacing.large))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SummaryAmount(
                    label = stringResource(R.string.budget_expenses),
                    amount = expenses,
                    currency = currency,
                    color = colors.error,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .height(52.dp)
                        .width(1.dp)
                        .background(colors.outlineVariant),
                )
                SummaryAmount(
                    label = stringResource(R.string.budget_income),
                    amount = income,
                    currency = currency,
                    color = colors.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
            ) {
                if (expensesShare > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(expensesShare)
                            .fillMaxSize()
                            .background(colors.error),
                    )
                }
                if (incomeShare > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(incomeShare)
                            .fillMaxSize()
                            .background(colors.tertiary),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.medium),
            ) {
                Text(
                    text = "${(expensesShare * 100).roundToInt()}%",
                    modifier = Modifier.weight(1f),
                    color = colors.error,
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = "${(incomeShare * 100).roundToInt()}%",
                    modifier = Modifier.weight(1f),
                    color = colors.tertiary,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun SummaryAmount(
    label: String,
    amount: BigDecimal,
    currency: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = amount.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
private fun BudgetDescriptionCard(
    budget: BudgetDetails,
    onDescriptionEditClicked: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onDescriptionEditClicked),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.description),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.edit_24),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(spacing.small))
            Text(
                text = budget.observations?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.budget_details_no_description),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BudgetStatsGrid(
    budget: BudgetDetails,
    currency: String,
    showExpenses: Boolean,
    onCategoriesClicked: () -> Unit,
    onTransactionsClicked: () -> Unit,
    onOverBudgetClicked: () -> Unit,
    onUnderBudgetClicked: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val categories = budget.categories.filterNot { it.isExcludedFromBudgets }
    val overBudgetCount = categories.count { category ->
        if (showExpenses) {
            category.currentExpenses > category.plannedExpenses
        } else {
            category.currentIncome > category.plannedIncome
        }
    }
    val underBudgetAmount = categories.fold(BigDecimal.ZERO) { total, category ->
        val remaining = if (showExpenses) {
            category.plannedExpenses - category.currentExpenses
        } else {
            category.plannedIncome - category.currentIncome
        }
        total + if (remaining.signum() > 0) remaining else BigDecimal.ZERO
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BudgetStatCard(
                icon = R.drawable.dashboard_24,
                iconTint = colors.primary,
                label = stringResource(R.string.budget_details_categories),
                value = categories.size.toString(),
                action = stringResource(R.string.budget_details_view_all),
                onClick = onCategoriesClicked,
                modifier = Modifier.weight(1f),
            )
            BudgetStatCard(
                icon = R.drawable.list_alt_24,
                iconTint = colors.tertiary,
                label = stringResource(R.string.budget_details_transactions),
                value = (budget.transactionCount ?: 0).toString(),
                action = stringResource(R.string.budget_details_view_all),
                onClick = onTransactionsClicked,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BudgetStatCard(
                icon = R.drawable.sell_24,
                iconTint = colors.error,
                label = stringResource(R.string.budget_details_over_budget),
                value = overBudgetCount.toString(),
                onClick = onOverBudgetClicked,
                action = stringResource(R.string.budget_details_view_details),
                modifier = Modifier.weight(1f),
            )
            BudgetStatCard(
                icon = R.drawable.account_balance_wallet_24,
                iconTint = colors.tertiary,
                label = stringResource(R.string.budget_details_under_budget),
                value = underBudgetAmount.formatAsBudgetCurrency(currency),
                onClick = onUnderBudgetClicked,
                action = stringResource(R.string.budget_details_view_details),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BudgetStatCard(
    icon: Int,
    iconTint: Color,
    label: String,
    value: String,
    action: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.clickable(
            enabled = onClick != null,
            onClick = { onClick?.invoke() },
        ),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                modifier = Modifier.size(28.dp),
                shape = RoundedCornerShape(9.dp),
                color = iconTint.copy(alpha = 0.16f),
                contentColor = iconTint,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.padding(6.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            action?.let { action ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = action,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        painter = painterResource(R.drawable.arrow_back_24),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(180f),
                    )
                }
            }
        }
    }
}


@Composable
private fun BudgetCategoriesCard(
    budget: BudgetDetails,
    annualRows: BudgetAnnualRows?,
    currency: String,
    showExpenses: Boolean,
    onShowExpensesChanged: (Boolean) -> Unit,
    onViewAllCategoriesClicked: () -> Unit,
    onCategoryClicked: (Int) -> Unit,
) {
    val spacing = LocalSpacing.current
    val colors = MaterialTheme.colorScheme
    val categories = budget.categories
        .filterNot { it.isExcludedFromBudgets }
        .sortedByDescending {
            if (budget.isOpen) {
                if (showExpenses) it.plannedExpenses else it.plannedIncome
            } else {
                if (showExpenses) it.currentExpenses else it.currentIncome
            }
        }
        .take(5)

    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
            // The tabs move below the title when both don't fit on one line.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(spacing.small),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.budget_details_top_categories),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                CategoryToggle(
                    showExpenses = showExpenses,
                    onExpensesSelected = { onShowExpensesChanged(true) },
                    onIncomeSelected = { onShowExpensesChanged(false) },
                )
            }
            Spacer(modifier = Modifier.height(spacing.medium))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.budget_details_view_all_categories),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onViewAllCategoriesClicked),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.primary,
                )
                Icon(
                    painter = painterResource(R.drawable.arrow_back_24),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(onClick = onViewAllCategoriesClicked)
                        .rotate(180f),
                )
            }
            Spacer(modifier = Modifier.height(spacing.small))

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(R.string.budget_details_no_categories),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            } else {
                categories.forEachIndexed { index, category ->
                BudgetCategoryRow(
                    category = category,
                    showExpenses = showExpenses,
                    annualRow = if (showExpenses) annualRows?.rows?.get(category.id) else null,
                    currency = currency,
                    onClick = { onCategoryClicked(category.id) },
                )
                    if (index < categories.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 52.dp),
                            color = colors.outlineVariant.copy(alpha = 0.65f),
                        )
                    }
                }
            }
        }
}

@Composable
private fun CategoryToggle(
    showExpenses: Boolean,
    onExpensesSelected: () -> Unit,
    onIncomeSelected: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tabShape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(tabShape)
            .background(colors.surfaceContainerHighest)
            .padding(2.dp),
    ) {
        Text(
            text = stringResource(R.string.budget_expenses),
            modifier = Modifier
                .clip(tabShape)
                .background(if (showExpenses) colors.primaryContainer else Color.Transparent)
                .clickable(onClick = onExpensesSelected)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            color = if (showExpenses) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.budget_income),
            modifier = Modifier
                .clip(tabShape)
                .background(if (!showExpenses) colors.tertiaryContainer else Color.Transparent)
                .clickable(onClick = onIncomeSelected)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            color = if (!showExpenses) colors.onTertiaryContainer else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun BudgetCategoryRow(
    category: BudgetCategory,
    showExpenses: Boolean,
    annualRow: BudgetRowAnnual?,
    currency: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = LocalSpacing.current
    val current = if (showExpenses) category.currentExpenses else category.currentIncome
    val planned = if (showExpenses) category.plannedExpenses else category.plannedIncome
    val percentage = if (planned.signum() == 0) {
        if (current.signum() > 0) 100 else 0
    } else {
        current.multiply(BigDecimal(100)).divide(planned, 0, RoundingMode.HALF_UP).toInt()
    }
    val accent = colorGradientColors(category.colorGradient).start

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
                ColorGradientIcon(
                    colorGradient = category.colorGradient,
                    icon = categoryIconForKey(category.iconKey),
                    contentDescription = null,
                    modifier = Modifier.size(42.dp),
                )
        Spacer(modifier = Modifier.width(spacing.medium))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = category.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = current.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (annualRow?.alert != null) {
                Spacer(modifier = Modifier.height(4.dp))
                AnnualRowBadge(row = annualRow, currency = currency)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.outlineVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((percentage / 100f).coerceIn(0f, 1f))
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                    )
                }
                Spacer(modifier = Modifier.width(spacing.small))
                Text(
                    text = stringResource(
                        R.string.budget_details_category_limit,
                        planned.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.width(spacing.small))
        Icon(
            painter = painterResource(R.drawable.arrow_back_24),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier
                .size(24.dp)
                .rotate(180f),
        )
    }
}

@Composable
private fun BudgetStatusCard(
    budget: BudgetDetails,
    isSavingStatus: Boolean,
    onStatusClicked: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val colors = MaterialTheme.colorScheme
    val statusColor = if (budget.isOpen) colors.tertiary else colors.error

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(spacing.medium),
            verticalArrangement = Arrangement.spacedBy(spacing.medium),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(54.dp),
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.16f),
                    contentColor = statusColor,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.lock_24),
                        contentDescription = null,
                        modifier = Modifier.padding(14.dp),
                    )
                }
                Spacer(modifier = Modifier.width(spacing.medium))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.budget_details_status),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(
                            if (budget.isOpen) R.string.budget_details_open_message
                            else R.string.budget_details_closed_message,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            MFSecondaryButton(
                text = stringResource(
                    if (budget.isOpen) R.string.budget_details_close_budget
                    else R.string.budget_details_reopen_budget,
                ),
                isEnabled = !isSavingStatus,
                onClick = onStatusClicked,
            )
        }
    }
}

private fun BudgetDetails.summaryExpenses(): BigDecimal = (
    if (isOpen) plannedExpenses() else currentExpenses()
) + essentialExpenses

private fun BudgetDetails.summaryIncome(): BigDecimal =
    if (isOpen) plannedIncome() else currentIncome()

private fun BudgetDetails.currentExpenses(): BigDecimal = categories
    .filterNot { it.isExcludedFromBudgets }
    .fold(BigDecimal.ZERO) { total, category -> total + category.currentExpenses }

private fun BudgetDetails.currentIncome(): BigDecimal = categories
    .filterNot { it.isExcludedFromBudgets }
    .fold(BigDecimal.ZERO) { total, category -> total + category.currentIncome }

private fun BudgetDetails.plannedExpenses(): BigDecimal = categories
    .filterNot { it.isExcludedFromBudgets }
    .fold(BigDecimal.ZERO) { total, category -> total + category.plannedExpenses }

private fun BudgetDetails.plannedIncome(): BigDecimal = categories
    .filterNot { it.isExcludedFromBudgets }
    .fold(BigDecimal.ZERO) { total, category -> total + category.plannedIncome }

private fun BudgetDetails.currentBalance(): BigDecimal = currentIncome() - currentExpenses()

private fun BudgetDetails.plannedBalance(): BigDecimal = plannedIncome() - plannedExpenses()

@Composable
private fun BigDecimal.formatAsBudgetCurrency(currency: String): String =
    formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY).replace("- ", "-")

@Composable
private fun BudgetDetails.monthLabel(): String =
    DateFormatSymbols(appLocale()).shortMonths
        .getOrNull(month - 1)
        ?.uppercase()
        ?: month.toString()
