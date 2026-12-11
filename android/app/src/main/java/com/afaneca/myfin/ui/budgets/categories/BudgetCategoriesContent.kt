package com.afaneca.myfin.ui.budgets.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.model.BudgetRowAnnual
import com.afaneca.myfin.ui.budgets.year.AnnualRowBadge
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.categoryIconForKey
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.colorGradientColors
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetCategoriesContent(
    uiState: BudgetCategoriesContract.MainState,
    currency: String,
    initialCategoryId: Int? = null,
    modifier: Modifier = Modifier,
    onQueryUpdated: (String) -> Unit,
    onClearQueryClicked: () -> Unit,
    onCategoryTypeSelected: (Boolean) -> Unit,
    onCategoryClicked: (BudgetCategory) -> Unit,
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current
    val listState = rememberLazyListState()
    var initialCategoryScrolled by rememberSaveable(initialCategoryId) {
        mutableStateOf(initialCategoryId == null)
    }

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    LaunchedEffect(uiState.showExpenses) {
        if (uiState.visibleCategories.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(initialCategoryId, uiState.visibleCategories) {
        if (!initialCategoryScrolled && initialCategoryId != null) {
            val categoryIndex = uiState.visibleCategories.indexOfFirst { it.id == initialCategoryId }
            if (categoryIndex >= 0) {
                listState.animateScrollToItem(categoryIndex)
                initialCategoryScrolled = true
            }
        }
    }

    val budget = uiState.budget
    if (budget == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {}
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spacing.medium),
    ) {
        CategorySearchBar(
            query = uiState.query,
            onQueryUpdated = onQueryUpdated,
            onClearQueryClicked = onClearQueryClicked,
        )
        Spacer(modifier = Modifier.height(spacing.medium))
        CategoryTypeTabs(
            showExpenses = uiState.showExpenses,
            onCategoryTypeSelected = onCategoryTypeSelected,
        )
        Spacer(modifier = Modifier.height(spacing.medium))
        Text(
            text = stringResource(
                if (budget.isOpen) {
                    R.string.budget_categories_open_sorting
                } else {
                    R.string.budget_categories_closed_sorting
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(spacing.medium))

        if (uiState.visibleCategories.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (uiState.query.isBlank()) {
                            R.string.budget_details_no_categories
                        } else {
                            R.string.budget_categories_no_search_results
                        },
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = listState,
                contentPadding = PaddingValues(
                    bottom = spacing.small + WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                items(
                    items = uiState.visibleCategories,
                    key = { it.id },
                ) { category ->
                    BudgetCategoryCard(
                        category = category,
                        showExpenses = uiState.showExpenses,
                        annualRow = if (uiState.showExpenses) uiState.annualRows?.rows?.get(category.id) else null,
                        currency = currency,
                        onClick = { onCategoryClicked(category) },
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CategorySearchBar(
    query: String,
    onQueryUpdated: (String) -> Unit,
    onClearQueryClicked: () -> Unit,
) {
    SearchBar(
        modifier = Modifier.fillMaxWidth(),
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = onQueryUpdated,
                expanded = false,
                onExpandedChange = {},
                placeholder = {
                    Text(stringResource(R.string.budget_categories_search_placeholder))
                },
                onSearch = {},
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.search_24),
                        contentDescription = null,
                    )
                },
                trailingIcon = if (query.isNotBlank()) {
                    {
                        IconButton(onClick = onClearQueryClicked) {
                            Icon(
                                painter = painterResource(R.drawable.close_24),
                                contentDescription = stringResource(R.string.clear),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else {
                    null
                },
            )
        },
        expanded = false,
        onExpandedChange = {},
    ) {}
}

@Composable
private fun CategoryTypeTabs(
    showExpenses: Boolean,
    onCategoryTypeSelected: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tabShape = RoundedCornerShape(50)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = tabShape,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(2.dp),
        ) {
            CategoryTypeTab(
                label = stringResource(R.string.budget_expenses),
                selected = showExpenses,
                selectedColor = colors.error,
                selectedContentColor = colors.error,
                onClick = { onCategoryTypeSelected(true) },
                modifier = Modifier.weight(1f),
            )
            CategoryTypeTab(
                label = stringResource(R.string.budget_income),
                selected = !showExpenses,
                selectedColor = colors.tertiary,
                selectedContentColor = colors.tertiary,
                onClick = { onCategoryTypeSelected(false) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CategoryTypeTab(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    selectedContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) selectedColor.copy(alpha = 0.10f) else Color.Transparent,
            )
            .border(
                BorderStroke(
                    width = 1.dp,
                    color = if (selected) selectedContentColor else Color.Transparent,
                ),
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BudgetCategoryCard(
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
    val percentage = categoryPercentage(current, planned)
    val accent = colorGradientColors(category.colorGradient).start

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = spacing.medium,
                vertical = spacing.small + spacing.extraSmall,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorGradientIcon(
                    colorGradient = category.colorGradient,
                    icon = categoryIconForKey(category.iconKey),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.width(spacing.small))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    category.description?.takeIf { it.isNotBlank() }?.let { description ->
                        Spacer(modifier = Modifier.height(spacing.extraSmall))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (annualRow?.alert != null) {
                        Spacer(modifier = Modifier.height(spacing.extraSmall))
                        AnnualRowBadge(row = annualRow, currency = currency)
                    }
                }
                Spacer(modifier = Modifier.width(spacing.small))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = current.formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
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
            Spacer(modifier = Modifier.height(spacing.small))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.outlineVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((percentage / 100f).coerceIn(0f, 1f))
                            .fillMaxSize()
                            .clip(RoundedCornerShape(50))
                            .background(accent),
                    )
                }
                Spacer(modifier = Modifier.width(spacing.small))
                Text(
                    text = stringResource(R.string.budget_details_category_percentage, percentage),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (percentage > 100) colors.error else accent,
                )
            }
        }
    }
}

private fun categoryPercentage(current: BigDecimal, planned: BigDecimal): Int = if (planned.signum() == 0) {
    if (current.signum() > 0) 100 else 0
} else {
    current.multiply(BigDecimal(100)).divide(planned, 0, RoundingMode.HALF_UP).toInt()
}
