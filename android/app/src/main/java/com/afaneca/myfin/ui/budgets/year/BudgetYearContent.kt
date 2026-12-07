package com.afaneca.myfin.ui.budgets.year

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.YearSummaryCategory
import com.afaneca.myfin.domain.model.spendStatus
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.categoryIconForKey
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing

@Composable
fun BudgetYearContent(
    uiState: BudgetYearContract.MainState,
    currency: String,
    onEvent: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current
    val sections = uiState.sections
    val categoryNames = uiState.categoryNames
    val summary = uiState.summary
    val plan = uiState.plan

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { onEvent(Event.Refresh) },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = spacing.large, end = spacing.large, bottom = spacing.larger3),
            verticalArrangement = Arrangement.spacedBy(spacing.medium),
        ) {
            item(key = "header") {
                YearHeader(
                    year = uiState.year,
                    isPlanEnabled = plan != null,
                    onEvent = onEvent,
                )
            }
            if (uiState.hasLoadFailed) {
                item(key = "error") {
                    YearBanner(text = stringResource(R.string.budget_year_load_failed), color = AnnualColors.error) {
                        TextButton(onClick = { onEvent(Event.Retry) }) { Text(stringResource(R.string.annual_retry)) }
                    }
                }
            }
            if (summary != null) {
                yearBody(
                    summary = summary,
                    plan = plan,
                    sections = sections,
                    query = uiState.query,
                    hasFavorites = uiState.favoriteIds.isNotEmpty(),
                    categoryNames = categoryNames,
                    currency = currency,
                    onEvent = onEvent,
                )
            }
        }
    }
}

private fun LazyListScope.yearBody(
    summary: BudgetYearSummary,
    plan: AnnualPlanDetails?,
    sections: YearSections,
    query: String,
    hasFavorites: Boolean,
    categoryNames: Map<Int, String>,
    currency: String,
    onEvent: (Event) -> Unit,
) {
    val currentMonth = plan?.currentMonth ?: 0
    if (summary.lastMonthToDate == 0) {
        item(key = "nothing-to-date") {
            YearBanner(text = stringResource(R.string.budget_year_nothing_to_date), color = AnnualColors.info)
        }
    }
    if (plan != null && plan.categories.isEmpty()) {
        item(key = "no-planned") {
            YearBanner(text = stringResource(R.string.budget_year_plan_no_planned_categories), color = AnnualColors.info) {
                TextButton(onClick = { onEvent(Event.MarginsClicked) }) {
                    Text(stringResource(R.string.budget_year_margins_open))
                }
            }
        }
    }
    val toWatch = plan?.categories.orEmpty().filter { it.pace == AnnualPlanPace.AMBER || it.pace == AnnualPlanPace.RED }
    if (toWatch.isNotEmpty()) {
        item(key = "attention") {
            YearBanner(
                text = pluralStringResource(R.plurals.budget_year_plan_attention_title, toWatch.size, toWatch.size) +
                    " " + toWatch.joinToString(", ") { it.name },
                color = AnnualColors.warning,
            )
        }
    }
    if (plan == null) {
        item(key = "stats") { YearStats(summary = summary, currency = currency) }
    }
    if (sections.hasCategories) {
        item(key = "search") {
            Column(verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small)) {
                YearSearchField(
                    query = query,
                    onQueryChanged = { onEvent(Event.QueryUpdated(it)) },
                    onClear = { onEvent(Event.ClearQueryClicked) },
                )
                if (plan == null) SpendLegend()
            }
        }
    } else {
        item(key = "no-data") { MutedText(stringResource(R.string.budget_year_no_data, summary.year)) }
    }
    if (sections.hasCategories && !sections.hasMatches) {
        item(key = "no-matches") { MutedText(stringResource(R.string.budget_year_no_matches)) }
    }
    items(sections.favorites, key = { "favorite-${it.category.id}" }) { item ->
        FavoriteCategoryCard(
            item = item,
            lastMonthToDate = summary.lastMonthToDate,
            currentMonth = currentMonth,
            categoryNames = categoryNames,
            currency = currency,
            onToggleFavorite = { onEvent(Event.FavoriteToggled(item.category.id)) },
        )
    }
    if (sections.hasCategories && !hasFavorites && query.isBlank()) {
        item(key = "favorites-hint") { MutedText(stringResource(R.string.budget_year_favorites_hint)) }
    }
    if (sections.plannedOthers.isNotEmpty()) {
        if (sections.favorites.isNotEmpty()) {
            item(key = "planned-title") { SectionTitle(stringResource(R.string.budget_year_plan_other_planned_title)) }
        }
        items(sections.plannedOthers, key = { "planned-${it.category.id}" }) { item ->
            CategoryRow(
                item = item,
                lastMonthToDate = summary.lastMonthToDate,
                currentMonth = currentMonth,
                categoryNames = categoryNames,
                currency = currency,
                onToggleFavorite = { onEvent(Event.FavoriteToggled(item.category.id)) },
            )
        }
    }
    if (plan != null && plan.leftBudgetMonths.isNotEmpty() && query.isBlank()) {
        item(key = "left-budget") {
            LeftBudgetSection(
                total = plan.leftBudgetTotal,
                months = plan.leftBudgetMonths,
                categoryNames = categoryNames,
                year = summary.year,
                currency = currency,
            )
        }
    }
    if (sections.others.isNotEmpty()) {
        if (plan != null) {
            item(key = "others-title") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionTitle(stringResource(R.string.budget_year_plan_unplanned_title))
                    MutedText(stringResource(R.string.budget_year_plan_unplanned_description))
                    SpendLegend()
                }
            }
        }
        items(sections.others, key = { "other-${it.category.id}" }) { item ->
            CategoryRow(
                item = item,
                lastMonthToDate = summary.lastMonthToDate,
                currentMonth = currentMonth,
                categoryNames = categoryNames,
                currency = currency,
                onToggleFavorite = { onEvent(Event.FavoriteToggled(item.category.id)) },
            )
        }
    }
}

@Composable
private fun YearHeader(year: Int, isPlanEnabled: Boolean, onEvent: (Event) -> Unit) {
    val spacing = LocalSpacing.current
    var showDescription by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.budget_year_strapline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    IconButton(onClick = { showDescription = !showDescription }) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(
                                if (showDescription) R.string.annual_hide_details else R.string.annual_show_details,
                            ),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            IconButton(onClick = { onEvent(Event.PreviousYearClicked) }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.annual_previous_year))
            }
            Text(
                text = year.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 56.dp),
            )
            IconButton(onClick = { onEvent(Event.NextYearClicked) }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.annual_next_year))
            }
        }
        AnimatedVisibility(visible = showDescription) {
            MutedText(
                stringResource(if (isPlanEnabled) R.string.budget_year_plan_description else R.string.budget_year_description),
            )
        }
        if (isPlanEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                OutlinedButton(onClick = { onEvent(Event.MarginsClicked) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.budget_year_margins_open), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = { onEvent(Event.RoutesClicked) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.budget_year_routes_open), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun YearBanner(text: String, color: Color, action: (@Composable () -> Unit)? = null) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
            action?.let { Box(modifier = Modifier.align(Alignment.End)) { it() } }
        }
    }
}

@Composable
private fun MutedText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
private fun YearStats(summary: BudgetYearSummary, currency: String) {
    val totals = summary.totals
    val difference = totals.plannedYtd - totals.actualYtd
    var detail by remember { mutableStateOf<DetailContent?>(null) }
    val plannedLabel = stringResource(R.string.budget_year_planned_to_date)
    val plannedHint = stringResource(R.string.budget_year_planned_to_date_hint)
    val restLabel = stringResource(R.string.budget_year_planned_rest_of_year)
    val restHint = stringResource(R.string.budget_year_planned_rest_of_year_hint)
    val unbudgetedLabel = stringResource(R.string.budget_year_unbudgeted_spend)
    val unbudgetedHint = stringResource(R.string.budget_year_unbudgeted_spend_hint)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 2,
    ) {
        val plannedText = totals.plannedYtd.money(currency)
        YearStat(plannedLabel, plannedText, Modifier.weight(1f)) {
            detail = DetailContent(plannedLabel, listOf(DetailRow(plannedLabel, plannedText)), plannedHint)
        }
        YearStat(stringResource(R.string.budget_year_spent_to_date), totals.actualYtd.money(currency), Modifier.weight(1f))
        YearStat(
            label = stringResource(
                if (difference.signum() < 0) R.string.budget_year_over_plan_total else R.string.budget_year_under_plan_total,
            ),
            value = difference.abs().money(currency),
            modifier = Modifier.weight(1f),
            valueColor = statusColor(spendStatus(totals.plannedYtd, totals.actualYtd)),
        )
        if (summary.lastMonthToDate < 12) {
            val restText = (totals.plannedYear - totals.plannedYtd).money(currency)
            YearStat(restLabel, restText, Modifier.weight(1f)) {
                detail = DetailContent(restLabel, listOf(DetailRow(restLabel, restText)), restHint)
            }
        }
        if (totals.unbudgetedActualYtd.signum() > 0) {
            val unbudgetedText = totals.unbudgetedActualYtd.money(currency)
            YearStat(unbudgetedLabel, unbudgetedText, Modifier.weight(1f)) {
                detail = DetailContent(unbudgetedLabel, listOf(DetailRow(unbudgetedLabel, unbudgetedText)), unbudgetedHint)
            }
        }
    }
    detail?.let { DetailDialog(it) { detail = null } }
}

@Composable
private fun YearStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onInfoClick: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .then(if (onInfoClick != null) Modifier.clickable(role = Role.Button, onClick = onInfoClick) else Modifier),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (onInfoClick != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = valueColor)
        }
    }
}

@Composable
internal fun YearSearchField(query: String, onQueryChanged: (String) -> Unit, onClear: () -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChanged,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(stringResource(R.string.budget_year_search_categories)) },
        leadingIcon = { Icon(painterResource(R.drawable.search_24), contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = onClear) {
                    Icon(painterResource(R.drawable.close_24), contentDescription = stringResource(R.string.clear))
                }
            }
        } else {
            null
        },
        shape = MaterialTheme.shapes.large,
        colors = mfOutlinedTextFieldColors(),
    )
}

@Composable
private fun FavoriteButton(isFavorite: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
            contentDescription = stringResource(
                if (isFavorite) R.string.budget_year_remove_favorite else R.string.budget_year_add_favorite,
            ),
            tint = if (isFavorite) AnnualColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryIcon(category: YearSummaryCategory, size: Int) {
    ColorGradientIcon(
        colorGradient = category.colorGradient,
        icon = categoryIconForKey(category.iconKey),
        contentDescription = null,
        modifier = Modifier.size(size.dp),
    )
}

/** Large card for a favorite category: the yearly plan when it has a margin, the spending against plan otherwise. */
@Composable
private fun FavoriteCategoryCard(
    item: YearCategoryItem,
    lastMonthToDate: Int,
    currentMonth: Int,
    categoryNames: Map<Int, String>,
    currency: String,
    onToggleFavorite: () -> Unit,
) {
    val category = item.category
    val accent = item.plan?.let { paceColor(it.pace) } ?: statusColor(spendStatus(category.plannedYtd, category.actualYtd))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        // The accent stripe is drawn rather than laid out: the details hold BoxWithConstraints, which
        // cannot answer the intrinsic measurements a stretched sibling would need.
        val spacing = LocalSpacing.current.medium
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { drawRect(color = accent, size = Size(4.dp.toPx(), size.height)) }
                .padding(start = spacing + 4.dp, top = spacing, end = spacing, bottom = spacing),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryIcon(category, 36)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                item.plan?.let { PaceChip(it.pace) }
                FavoriteButton(isFavorite = item.isFavorite, onToggle = onToggleFavorite)
            }
            Spacer(modifier = Modifier.height(8.dp))
            CategoryDetails(item, lastMonthToDate, currentMonth, categoryNames, currency)
        }
    }
}

@Composable
private fun CategoryDetails(
    item: YearCategoryItem,
    lastMonthToDate: Int,
    currentMonth: Int,
    categoryNames: Map<Int, String>,
    currency: String,
) {
    val plan = item.plan
    if (plan != null) {
        PlanDetails(plan = plan, currentMonth = currentMonth, categoryNames = categoryNames, currency = currency)
    } else {
        SpendDetails(category = item.category, lastMonthToDate = lastMonthToDate, currency = currency)
    }
}

@Composable
private fun SpendDetails(category: YearSummaryCategory, lastMonthToDate: Int, currency: String) {
    val status = spendStatus(category.plannedYtd, category.actualYtd)
    val month = category.months.firstOrNull { it.month == lastMonthToDate }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = spendStatusText(category.plannedYtd, category.actualYtd, currency),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = statusColor(status),
        )
        MutedText(
            stringResource(
                R.string.budget_year_spent_of_planned,
                category.actualYtd.money(currency),
                category.plannedYtd.money(currency),
            ),
        )
        SpendProgressBar(planned = category.plannedYtd, actual = category.actualYtd, height = 14)
        if (month?.hasBudget == true) {
            Text(
                text = stringResource(
                    R.string.budget_year_this_month,
                    monthFullName(month.month),
                    month.actual.money(currency),
                    month.planned.money(currency),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (category.unbudgetedActualYtd.signum() > 0) {
            Text(
                text = stringResource(R.string.budget_year_unbudgeted_short, category.unbudgetedActualYtd.money(currency)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        MonthBars(months = category.months, lastMonthToDate = lastMonthToDate, currency = currency)
    }
}

/** Compact row; expanding it shows the same details as a favorite card. */
@Composable
private fun CategoryRow(
    item: YearCategoryItem,
    lastMonthToDate: Int,
    currentMonth: Int,
    categoryNames: Map<Int, String>,
    currency: String,
    onToggleFavorite: () -> Unit,
) {
    var isExpanded by rememberSaveable(item.category.id) { mutableStateOf(false) }
    val category = item.category
    val plan = item.plan
    val isExcluded = category.isExcludedFromBudgets
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { isExpanded = !isExpanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FavoriteButton(isFavorite = item.isFavorite, onToggle = onToggleFavorite)
            CategoryIcon(category, 28)
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isExcluded) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                if (plan != null) {
                    PlanSummary(plan = plan, currentMonth = currentMonth, currency = currency)
                } else {
                    UnplannedRowSummary(category = category, lastMonthToDate = lastMonthToDate, currency = currency)
                }
            }
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = stringResource(
                    if (isExpanded) R.string.annual_hide_details else R.string.annual_show_details,
                ),
                modifier = Modifier
                    .padding(start = 4.dp)
                    .rotate(if (isExpanded) 180f else 0f),
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Box(modifier = Modifier.padding(bottom = 12.dp)) {
                CategoryDetails(item, lastMonthToDate, currentMonth, categoryNames, currency)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun UnplannedRowSummary(category: YearSummaryCategory, lastMonthToDate: Int, currency: String) {
    val status = spendStatus(category.plannedYtd, category.actualYtd)
    val alpha = if (category.isExcludedFromBudgets) 0.55f else 1f
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (category.isExcludedFromBudgets) {
            Text(
                text = stringResource(R.string.budget_year_excluded_from_totals),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SpendProgressBar(planned = category.plannedYtd, actual = category.actualYtd, height = 8)
        MonthStrip(months = category.months, lastMonthToDate = lastMonthToDate)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${category.actualYtd.money(currency)} / ${category.plannedYtd.money(currency)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = spendStatusText(category.plannedYtd, category.actualYtd, currency),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = statusColor(status).copy(alpha = alpha),
                textAlign = TextAlign.End,
            )
        }
        if (category.unbudgetedActualYtd.signum() > 0) {
            Text(
                text = stringResource(R.string.budget_year_unbudgeted_short, category.unbudgetedActualYtd.money(currency)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
