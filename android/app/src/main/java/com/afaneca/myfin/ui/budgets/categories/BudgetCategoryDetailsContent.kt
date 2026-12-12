package com.afaneca.myfin.ui.budgets.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.BudgetAnnualRows
import com.afaneca.myfin.domain.model.BudgetItem
import com.afaneca.myfin.ui.budgets.year.AnnualRowDetails
import com.afaneca.myfin.ui.common.MFSecondaryButton
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.colorGradientColors
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun BudgetCategoryDetailsContent(
    state: BudgetCategoriesContract.CategoryDetailsState,
    currency: String,
    onEditPlannedAmountClicked: () -> Unit,
    onViewTransactionsClicked: () -> Unit,
    annualRows: BudgetAnnualRows? = null,
    onOpenYear: (Int) -> Unit = {},
    isBudgetOpen: Boolean = true,
) {
    val spacing = LocalSpacing.current
    val colors = MaterialTheme.colorScheme
    val percentage = categoryPercentage(state.currentAmount, state.originalPlannedAmount)
    val accent = colorGradientColors(state.category.colorGradient).start

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = spacing.medium),
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        state.category.description
            ?.takeIf { it.isNotBlank() }
            ?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = colors.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier.padding(spacing.medium),
                verticalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                PlannedAmountMetric(
                    value = state.originalPlannedAmount.formatLocalizedCurrency(
                        currency,
                        SigningBehaviour.NEGATIVE_ONLY,
                    ),
                    isEnabled = !state.isSaving,
                    onEditClicked = onEditPlannedAmountClicked.takeIf { isBudgetOpen },
                )
                if (state.items.isNotEmpty()) {
                    PlannedItems(items = state.items, currency = currency)
                }
                CategoryMetric(
                    label = stringResource(R.string.budget_category_current_amount),
                    value = state.currentAmount.formatLocalizedCurrency(
                        currency,
                        SigningBehaviour.NEGATIVE_ONLY,
                    ),
                )
                CategoryMetric(
                    label = stringResource(R.string.budget_category_usage),
                    value = stringResource(R.string.budget_details_category_percentage, percentage),
                    valueColor = if (percentage > 100) colors.error else accent,
                )
            }
        }

        val annualRow = if (state.showExpenses) annualRows?.rows?.get(state.category.id) else null
        if (annualRows != null && annualRow != null) {
            AnnualRowDetails(
                row = annualRow,
                categoryNames = annualRows.categoryNames,
                currency = currency,
                onOpenYear = { onOpenYear(annualRow.year) },
            )
        }

        MFSecondaryButton(
            text = stringResource(R.string.budget_category_view_transactions),
            isEnabled = !state.isSaving,
            onClick = onViewTransactionsClicked,
        )
    }
}

@Composable
private fun PlannedAmountMetric(
    value: String,
    isEnabled: Boolean,
    onEditClicked: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.budget_category_planned_amount),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        onEditClicked?.let { onClick ->
            IconButton(
                onClick = onClick,
                enabled = isEnabled,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.edit_24),
                    contentDescription = stringResource(R.string.edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** The items the planned amount is split into, read-only. */
@Composable
private fun PlannedItems(items: List<BudgetItem>, currency: String) {
    val spacing = LocalSpacing.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            items.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                    Text(
                        text = item.label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = item.amount.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryMetric(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
        )
    }
}

private fun categoryPercentage(current: BigDecimal, planned: BigDecimal): Int = if (planned.signum() == 0) {
    if (current.signum() > 0) 100 else 0
} else {
    current.multiply(BigDecimal(100)).divide(planned, 0, RoundingMode.HALF_UP).toInt()
}
