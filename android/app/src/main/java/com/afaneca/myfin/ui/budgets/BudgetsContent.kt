package com.afaneca.myfin.ui.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.ui.budgets.year.BudgetAnnualCard
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import java.math.BigDecimal
import java.text.DateFormatSymbols
import java.util.Calendar
import com.afaneca.myfin.ui.utils.appLocale
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsContent(
    uiState: BudgetsContract.MainState,
    currency: String,
    modifier: Modifier = Modifier,
    onQueryUpdated: (String) -> Unit,
    onEndOfListReached: () -> Unit,
    onClearQueryClicked: () -> Unit,
    onRefresh: () -> Unit,
    onBudgetClicked: (Budget) -> Unit,
    onAnnualEvent: (BudgetsContract.Event) -> Unit = {},
) {
    val loadAheadItemCount = 3
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current
    val listState = rememberLazyListState()
    val budgets = uiState.items.orEmpty()
    val currentMonth = remember {
        Calendar.getInstance().let { calendar ->
            calendar.get(Calendar.MONTH) + 1 to calendar.get(Calendar.YEAR)
        }
    }
    var hasScrolledToCurrentMonth by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    LaunchedEffect(budgets) {
        if (!hasScrolledToCurrentMonth) {
            val currentIndex = budgets.indexOfFirst { it.isCurrent(currentMonth) }
            if (currentIndex >= 0) {
                val offset = if (uiState.annualPlan != null && uiState.query.isBlank()) 1 else 0
                if (currentIndex > 0) listState.animateScrollToItem(currentIndex + offset)
                hasScrolledToCurrentMonth = true
            }
        }
    }

    LaunchedEffect(listState, uiState.canRequestMoreItems, uiState.isLoadingAdditionalPage) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisibleItemIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisibleItemIndex to layoutInfo.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVisibleItemIndex, totalItemsCount) ->
                val isNearEnd = totalItemsCount > 0 &&
                    lastVisibleItemIndex >= totalItemsCount - 1 - loadAheadItemCount
                if (isNearEnd && uiState.canRequestMoreItems && !uiState.isLoadingAdditionalPage) {
                    onEndOfListReached()
                }
            }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = spacing.large),
        ) {
            SearchBar(
                modifier = Modifier.fillMaxWidth(),
                inputField = {
                    SearchBarDefaults.InputField(
                        query = uiState.query,
                        onQueryChange = onQueryUpdated,
                        expanded = false,
                        onExpandedChange = {},
                        placeholder = { Text(stringResource(R.string.budgets_search_placeholder)) },
                        onSearch = {},
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.search_24),
                                contentDescription = null,
                            )
                        },
                        trailingIcon = if (uiState.query.isNotEmpty()) {
                            {
                                Icon(
                                    painter = painterResource(R.drawable.close_24),
                                    contentDescription = stringResource(R.string.clear),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable(onClick = onClearQueryClicked),
                                )
                            }
                        } else {
                            null
                        },
                    )
                },
                expanded = false,
                onExpandedChange = {},
            ) {}

            Spacer(modifier = Modifier.height(spacing.medium))

            if (uiState.shouldShowEmptyState) {
                EmptyBudgetsView(
                    query = uiState.query,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = spacing.larger3),
                    verticalArrangement = Arrangement.spacedBy(spacing.small),
                ) {
                    val annualPlan = uiState.annualPlan
                    if (annualPlan != null && uiState.query.isBlank()) {
                        item(key = "annual-card") {
                            BudgetAnnualCard(
                                year = uiState.annualYear,
                                plan = annualPlan,
                                categoryNames = uiState.annualCategoryNames,
                                currency = currency,
                                onPreviousYear = { onAnnualEvent(BudgetsContract.Event.AnnualPreviousYearClicked) },
                                onNextYear = { onAnnualEvent(BudgetsContract.Event.AnnualNextYearClicked) },
                                onOpenYear = { onAnnualEvent(BudgetsContract.Event.AnnualOpenYearClicked) },
                            )
                        }
                    }
                    items(
                        items = budgets,
                        key = { it.id },
                    ) { budget ->
                        BudgetCard(
                            budget = budget,
                            currency = currency,
                            isCurrentMonth = budget.isCurrent(currentMonth),
                            onClick = { onBudgetClicked(budget) },
                        )
                    }
                    if (uiState.isLoadingAdditionalPage) {
                        item {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetCard(
    budget: Budget,
    currency: String,
    isCurrentMonth: Boolean,
    onClick: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val colors = MaterialTheme.colorScheme
    val progress = budget.expenseProgress()
    val progressPercent = (progress * 100).roundToInt()
    val accent = if (budget.balance < BigDecimal.ZERO) colors.error else colors.tertiary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (isCurrentMonth) colors.surfaceContainerHigh else colors.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(
            width = if (isCurrentMonth) 1.5.dp else 1.dp,
            color = if (isCurrentMonth) colors.primary else colors.outlineVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isCurrentMonth) colors.primaryContainer else colors.surfaceContainerHighest,
                    contentColor = if (isCurrentMonth) colors.onPrimaryContainer else colors.onSurfaceVariant,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.account_balance_wallet_24),
                        contentDescription = null,
                        modifier = Modifier.padding(spacing.small),
                    )
                }
                Spacer(modifier = Modifier.width(spacing.medium))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                    }
                    Spacer(modifier = Modifier.height(spacing.extraSmall))
                    BudgetStatusPill(
                        label = stringResource(
                            if (budget.isOpen) R.string.budget_open else R.string.budget_closed,
                        ),
                        isHighlighted = isCurrentMonth,
                    )
                }
                Text(
                    text = budget.balance.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }

            if (!budget.observations.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    text = budget.observations,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(spacing.medium))
            androidx.compose.material3.HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(spacing.small))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                BudgetAmount(
                    label = stringResource(R.string.budget_expenses),
                    amount = budget.expenses,
                    currency = currency,
                    modifier = Modifier.weight(1f),
                )
                Column(
                    modifier = Modifier
                        .weight(1.25f)
                        .padding(horizontal = spacing.small),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.outlineVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(accent),
                        )
                    }
                    Spacer(modifier = Modifier.height(spacing.extraSmall))
                    Text(
                        text = stringResource(
                            R.string.budget_progress,
                            progressPercent,
                            budget.income.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                BudgetAmount(
                    label = stringResource(R.string.budget_income),
                    amount = budget.income,
                    currency = currency,
                    modifier = Modifier.weight(1f),
                    alignment = Alignment.End,
                )
            }
        }
    }
}

@Composable
private fun BudgetStatusPill(label: String, isHighlighted: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isHighlighted) colors.primaryContainer else colors.surfaceContainerHighest,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (isHighlighted) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun BudgetAmount(
    label: String,
    amount: BigDecimal,
    currency: String,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = amount.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyBudgetsView(query: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(
                if (query.isBlank()) R.string.budgets_empty else R.string.budgets_no_search_results,
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Budget.isCurrent(currentMonth: Pair<Int, Int>): Boolean =
    month == currentMonth.first && year == currentMonth.second

@Composable
private fun Budget.monthLabel(): String =
    DateFormatSymbols(appLocale()).shortMonths
        .getOrNull(month - 1)
        ?.uppercase()
        ?: month.toString()

private fun Budget.expenseProgress(): Float {
    val derivedFromSavingsRate = savingsRatePercentage?.let {
        BigDecimal(100).subtract(it).divide(BigDecimal(100)).toFloat()
    }
    return (derivedFromSavingsRate ?: run {
        val total = expenses + income
        if (total.signum() == 0) 0f else expenses.divide(total, 4, java.math.RoundingMode.HALF_UP).toFloat()
    }).coerceIn(0f, 1f)
}
