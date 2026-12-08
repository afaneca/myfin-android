package com.afaneca.myfin.ui.budgets.year

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.SpendStatus
import com.afaneca.myfin.domain.model.YearActivityEntry
import com.afaneca.myfin.domain.model.YearActivityType
import com.afaneca.myfin.domain.model.YearPlanBalance
import com.afaneca.myfin.domain.model.YearPlanPoint
import com.afaneca.myfin.domain.model.YearSummaryCategory
import com.afaneca.myfin.domain.model.monthsLeft
import com.afaneca.myfin.domain.model.perMonth
import com.afaneca.myfin.domain.model.remainingForYear
import com.afaneca.myfin.domain.model.spendStatus
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.MFSelectionField
import com.afaneca.myfin.ui.common.categoryIconForKey
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(28.dp)
private val CardEdge = 20.dp
private val RowEdge = 16.dp

@Composable
fun BudgetYearContent(
    uiState: BudgetYearContract.MainState,
    currency: String,
    onEvent: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current
    val entries = buildYearEntries(uiState)
    val categoryNames = uiState.categoryNames
    val summary = uiState.summary
    val plan = uiState.plan
    val currentMonth = plan?.currentMonth ?: 0
    val lastMonthToDate = summary?.lastMonthToDate ?: 0
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val leftBudgetIndex = entries.indexOfFirst { it is YearEntry.LeftBudget }

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { onEvent(Event.Refresh) },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = spacing.large,
                end = spacing.large,
                top = spacing.small,
                bottom = spacing.larger3,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(entries, key = { it.key }) { entry ->
                when (entry) {
                    is YearEntry.Hero -> YearHero(
                        state = uiState,
                        counts = entry.counts,
                        currency = currency,
                        onEvent = onEvent,
                        onSeeMonths = if (leftBudgetIndex >= 0) {
                            { scope.launch { listState.animateScrollToItem(leftBudgetIndex) } }
                        } else {
                            null
                        },
                    )

                    YearEntry.LoadFailed -> YearBanner(
                        text = stringResource(R.string.budget_year_load_failed),
                        color = AnnualColors.error,
                    ) {
                        TextButton(onClick = { onEvent(Event.Retry) }) { Text(stringResource(R.string.annual_retry)) }
                    }

                    is YearEntry.PlanBalance -> PlanBalanceCard(
                        year = uiState.year,
                        balance = entry.balance,
                        currency = currency,
                    )

                    YearEntry.NothingToDate -> YearBanner(
                        text = stringResource(R.string.budget_year_nothing_to_date),
                        color = AnnualColors.info,
                    )

                    YearEntry.NoPlannedCategories -> YearBanner(
                        text = stringResource(R.string.budget_year_plan_no_planned_categories),
                        color = AnnualColors.info,
                    ) {
                        TextButton(onClick = { onEvent(Event.PlanClicked) }) {
                            Text(stringResource(R.string.budget_year_planner_open))
                        }
                    }

                    YearEntry.Stats -> summary?.let { YearStats(summary = it, currency = currency) }

                    YearEntry.Search -> YearSearchField(
                        query = uiState.query,
                        onQueryChanged = { onEvent(Event.QueryUpdated(it)) },
                        onClear = { onEvent(Event.ClearQueryClicked) },
                    )

                    YearEntry.NoData -> MutedText(stringResource(R.string.budget_year_no_data, uiState.year))

                    YearEntry.NoMatches -> MutedText(stringResource(R.string.budget_year_no_matches))

                    YearEntry.FavoritesTitle -> SectionTitle(stringResource(R.string.budget_year_favorites_title))

                    is YearEntry.Favorite -> FavoriteCategoryCard(
                        item = entry.item,
                        lastMonthToDate = lastMonthToDate,
                        currentMonth = currentMonth,
                        categoryNames = categoryNames,
                        currency = currency,
                        onToggleFavorite = { onEvent(Event.FavoriteToggled(entry.item.category.id)) },
                    )

                    YearEntry.FavoritesHint -> MutedText(stringResource(R.string.budget_year_favorites_hint))

                    is YearEntry.PlannedGroup -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle(stringResource(R.string.budget_year_plan_other_planned_title))
                        CategoryGroup(
                            items = entry.items,
                            lastMonthToDate = lastMonthToDate,
                            currentMonth = currentMonth,
                            categoryNames = categoryNames,
                            currency = currency,
                            onEvent = onEvent,
                        )
                    }

                    YearEntry.LeftBudget -> plan?.let {
                        LeftBudgetSection(
                            total = it.leftBudgetTotal,
                            months = it.leftBudgetMonths,
                            categoryNames = categoryNames,
                            year = uiState.year,
                            currency = currency,
                        )
                    }

                    YearEntry.Activity -> ActivityLog(
                        state = uiState,
                        categoryNames = categoryNames,
                        currency = currency,
                        onEvent = onEvent,
                    )

                    is YearEntry.OthersGroup -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OthersTitle(isPlanEnabled = plan != null)
                        CategoryGroup(
                            items = entry.items,
                            lastMonthToDate = lastMonthToDate,
                            currentMonth = currentMonth,
                            categoryNames = categoryNames,
                            currency = currency,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }
    }
}

/*region Activity log*/

private data class ActivityOption<T>(val value: T?, val label: String)

/**
 * What the plan did this year, collapsed under its title by default: filters for type, category and month, and the
 * entries a page at a time.
 */
@Composable
private fun ActivityLog(
    state: BudgetYearContract.MainState,
    categoryNames: Map<Int, String>,
    currency: String,
    onEvent: (Event) -> Unit,
) {
    val activity = state.activity
    val entries = state.yearActivity
    val filtered = state.filteredActivity
    val pageSize = ActivityState.PAGE_SIZE
    val lastPage = ((filtered.size - 1) / pageSize).coerceAtLeast(0)
    val page = activity.page.coerceIn(0, lastPage)
    val rows = filtered.drop(page * pageSize).take(pageSize)
    val all = stringResource(R.string.budget_year_activity_filter_all)
    fun name(id: Int?) = id?.let { categoryNames[it] }.orEmpty()

    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onEvent(Event.ActivityToggled) }
                    .padding(horizontal = CardEdge, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.budget_year_activity_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = pluralStringResource(R.plurals.budget_year_activity_count, entries.size, entries.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (activity.isOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = activity.isOpen) {
                Column(
                    modifier = Modifier.padding(start = CardEdge, end = CardEdge, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ActivityFilter(
                        label = stringResource(R.string.budget_year_activity_filter_type),
                        options = listOf(ActivityOption<YearActivityType>(null, all)) + YearActivityType.entries.map {
                            ActivityOption(it, activityTypeLabel(it))
                        },
                        selected = activity.type,
                        onSelected = { onEvent(Event.ActivityTypeSelected(it)) },
                    )
                    ActivityFilter(
                        label = stringResource(R.string.budget_year_activity_filter_category),
                        options = listOf(ActivityOption<Int>(null, all)) + entries
                            .flatMap { it.categoryIds }
                            .distinct()
                            .map { ActivityOption(it, name(it)) }
                            .sortedBy { it.label.lowercase() },
                        selected = activity.categoryId,
                        onSelected = { onEvent(Event.ActivityCategorySelected(it)) },
                    )
                    ActivityFilter(
                        label = stringResource(R.string.budget_year_activity_filter_month),
                        options = listOf(ActivityOption<Int>(null, all)) + entries
                            .map { it.month }
                            .filter { it > 0 }
                            .distinct()
                            .sorted()
                            .map { ActivityOption(it, monthFullName(it)) },
                        selected = activity.month,
                        onSelected = { onEvent(Event.ActivityMonthSelected(it)) },
                    )
                    if (rows.isEmpty()) {
                        MutedText(
                            stringResource(
                                if (entries.isEmpty()) R.string.budget_year_activity_empty else R.string.budget_year_activity_no_matches,
                            ),
                        )
                    } else {
                        Column {
                            rows.forEachIndexed { index, entry ->
                                if (index > 0) HorizontalDivider()
                                ActivityRow(entry = entry, describe = { activityDescription(it, ::name) }, currency = currency)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.budget_year_activity_pages,
                                    page * pageSize + 1,
                                    page * pageSize + rows.size,
                                    filtered.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IconButton(onClick = { onEvent(Event.ActivityPageChanged(page - 1)) }, enabled = page > 0) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.budget_year_activity_previous))
                            }
                            IconButton(onClick = { onEvent(Event.ActivityPageChanged(page + 1)) }, enabled = page < lastPage) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.budget_year_activity_next))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> ActivityFilter(
    label: String,
    options: List<ActivityOption<T>>,
    selected: T?,
    onSelected: (T?) -> Unit,
) {
    MFSelectionField(
        label = label,
        items = options,
        selectedItems = listOfNotNull(options.firstOrNull { it.value == selected }),
        itemLabel = { it.label },
        onSelectionChange = { selection -> selection.firstOrNull()?.let { onSelected(it.value) } },
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
    )
}

@Composable
private fun activityTypeLabel(type: YearActivityType): String = stringResource(
    when (type) {
        YearActivityType.RULE -> R.string.budget_year_activity_type_rule
        YearActivityType.LEFT_BUDGET -> R.string.budget_year_activity_type_left_budget
        YearActivityType.MOVE -> R.string.budget_year_activity_type_move
    },
)

@Composable
private fun activityDescription(entry: YearActivityEntry, name: (Int?) -> String): String = when (entry.type) {
    YearActivityType.RULE -> entry.percent?.let {
        stringResource(R.string.budget_year_activity_rule_percent, it, name(entry.sourceId), name(entry.destinationId))
    } ?: stringResource(R.string.budget_year_activity_rule, name(entry.sourceId), name(entry.destinationId))

    YearActivityType.LEFT_BUDGET -> stringResource(R.string.budget_year_activity_left_budget, name(entry.sourceId))
    YearActivityType.MOVE -> if (entry.destinationId == null) {
        stringResource(R.string.budget_year_activity_move_out, name(entry.sourceId))
    } else {
        stringResource(R.string.budget_year_activity_move, name(entry.sourceId), name(entry.destinationId))
    }
}

@Composable
private fun ActivityRow(entry: YearActivityEntry, describe: @Composable (YearActivityEntry) -> String, currency: String) {
    val color = when (entry.type) {
        YearActivityType.RULE -> MaterialTheme.colorScheme.primary
        YearActivityType.LEFT_BUDGET -> AnnualColors.warning
        YearActivityType.MOVE -> AnnualColors.success
    }
    Column(modifier = Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (entry.month > 0) {
                Text(
                    text = monthFullName(entry.month),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = activityTypeLabel(entry.type),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = describe(entry), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(text = entry.amount.money(currency), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}
/*endregion*/

/*region Top card*/

/**
 * The year at a glance, in the accent color: the year switcher, what left the budget this year (tapping it scrolls
 * to the month strip) or, without annual planning, what was spent, and how many categories are on plan.
 */
@Composable
private fun YearHero(
    state: BudgetYearContract.MainState,
    counts: YearPaceCounts?,
    currency: String,
    onEvent: (Event) -> Unit,
    onSeeMonths: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val plan = state.plan
    val summary = state.summary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = colors.primary,
        contentColor = colors.onPrimary,
    ) {
        Column(
            modifier = Modifier.padding(CardEdge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HeroIconButton(Icons.Filled.ChevronLeft, stringResource(R.string.annual_previous_year)) {
                    onEvent(Event.PreviousYearClicked)
                }
                Text(
                    text = state.year.toString(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )
                HeroIconButton(Icons.Filled.ChevronRight, stringResource(R.string.annual_next_year)) {
                    onEvent(Event.NextYearClicked)
                }
            }
            when {
                plan != null && plan.leftBudgetMonths.isNotEmpty() -> HeroFigure(
                    value = plan.leftBudgetTotal.money(currency),
                    label = stringResource(R.string.budget_year_hero_left),
                    onClick = onSeeMonths,
                )

                plan == null && summary != null -> HeroFigure(
                    value = summary.totals.actualYtd.money(currency),
                    label = stringResource(R.string.budget_year_hero_spent, summary.totals.plannedYtd.money(currency)),
                    onClick = null,
                )
            }
            counts?.let {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroCounter(it.onPace, stringResource(R.string.budget_year_hero_on_pace), Modifier.weight(1f))
                    HeroCounter(it.attention, stringResource(R.string.budget_year_hero_attention), Modifier.weight(1f))
                    HeroCounter(it.withoutMargin, stringResource(R.string.budget_year_hero_no_margin), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HeroIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val content = MaterialTheme.colorScheme.onPrimary
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .clip(CircleShape)
            .background(content.copy(alpha = 0.10f)),
    ) {
        Icon(icon, contentDescription = description, tint = content)
    }
}

@Composable
private fun HeroFigure(value: String, label: String, onClick: (() -> Unit)?) {
    val content = MaterialTheme.colorScheme.onPrimary
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = content.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
        if (onClick != null) {
            Row(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(content.copy(alpha = 0.10f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.budget_year_hero_month_by_month),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.Filled.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun HeroCounter(count: Int, label: String, modifier: Modifier = Modifier) {
    val content = MaterialTheme.colorScheme.onPrimary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(content.copy(alpha = 0.10f))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = count.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = content.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
/*endregion*/

/*region Small blocks*/

/**
 * The plan of a year that has not started: what is left after planned expenses and yearly margins, or what is
 * missing, a chart of planned income and expenses added up month by month, and the three totals, whose colour dots
 * double as the chart's legend.
 */
@Composable
private fun PlanBalanceCard(year: Int, balance: YearPlanBalance, currency: String) {
    val isShort = balance.balance.signum() < 0
    val valueColor = if (isShort) AnnualColors.error else MaterialTheme.colorScheme.onSurface
    val share = balance.shareOfIncome
    val caption = when {
        isShort -> stringResource(R.string.budget_year_plan_balance_short)
        share != null -> stringResource(R.string.budget_year_plan_balance_leaves, share)
        else -> stringResource(R.string.budget_year_plan_balance_even)
    }
    val incomeColor = AnnualColors.success
    val expenseColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(CardEdge), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.budget_year_plan_balance_title, year),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                InfoTooltip(stringResource(R.string.budget_year_nothing_to_date))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isShort) "−" + balance.balance.abs().money(currency) else balance.balance.money(currency),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = valueColor,
                )
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isShort) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isShort) AnnualColors.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            YearPlanChart(
                balance = balance,
                incomeColor = incomeColor,
                expenseColor = expenseColor,
                marginColor = AnnualColors.warning,
                gapColor = if (isShort) AnnualColors.error else incomeColor,
                description = stringResource(
                    R.string.budget_year_plan_balance_chart,
                    balance.income.money(currency),
                    balance.expenses.money(currency),
                    balance.margins.money(currency),
                ),
                modifier = Modifier.padding(vertical = 6.dp),
            )
            HorizontalDivider()
            BalanceRow(
                label = stringResource(R.string.budget_year_plan_balance_income),
                value = balance.income.money(currency),
                legend = { LegendLine(incomeColor) },
            )
            BalanceRow(
                label = stringResource(R.string.budget_year_plan_balance_expenses),
                value = "−" + balance.expenses.money(currency),
                legend = { LegendLine(expenseColor) },
            )
            if (balance.margins.signum() > 0) {
                BalanceRow(
                    label = stringResource(R.string.budget_year_plan_balance_margins),
                    value = "−" + balance.margins.money(currency),
                    legend = { LegendLine(AnnualColors.warning) },
                )
            }
        }
    }
}

/** A small info icon that shows [text] in a tooltip when tapped or long pressed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InfoTooltip(text: String) {
    val state = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(text) } },
        state = state,
    ) {
        IconButton(onClick = { scope.launch { state.show() } }, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = text,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LegendLine(color: Color) {
    Canvas(modifier = Modifier.size(width = 14.dp, height = 3.dp)) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = size.height,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Planned income and expenses added up month by month, January on the left edge and December on the right. The yearly
 * margins are spread evenly over the year as a band on top of the expenses, and the gap left between that band and the
 * income is shaded: it is what the plan really leaves over. A month without a budget breaks the lines.
 */
@Composable
private fun YearPlanChart(
    balance: YearPlanBalance,
    incomeColor: Color,
    expenseColor: Color,
    marginColor: Color,
    gapColor: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val axisColor = MaterialTheme.colorScheme.outlineVariant
    val points = balance.runningTotals
    val hasMargins = balance.margins.signum() > 0
    // Scaled to what is drawn: the months with a budget and their share of the margins.
    val highest = (points.maxOfOrNull { maxOf(it.income.toFloat(), (it.expenses + it.margins).toFloat()) } ?: 0f)
        .coerceAtLeast(0.01f) * 1.12f
    Column(modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        Canvas(modifier = Modifier.fillMaxWidth().height(112.dp)) {
            fun x(month: Int) = (month - 1) / 11f * size.width
            fun y(value: Float) = size.height - value / highest * size.height
            val line = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            // Months in a row that have a budget.
            val runs = mutableListOf<MutableList<YearPlanPoint>>()
            points.forEach { point ->
                val run = runs.lastOrNull()
                if (run != null && run.last().month == point.month - 1) run += point else runs += mutableListOf(point)
            }
            fun YearPlanPoint.committed() = (expenses + margins).toFloat()
            fun linePath(run: List<YearPlanPoint>, value: (YearPlanPoint) -> Float) = Path().apply {
                run.forEachIndexed { index, point ->
                    if (index == 0) moveTo(x(point.month), y(value(point))) else lineTo(x(point.month), y(value(point)))
                }
            }
            fun areaPath(run: List<YearPlanPoint>, top: (YearPlanPoint) -> Float, bottom: (YearPlanPoint) -> Float) =
                linePath(run, top).apply {
                    run.asReversed().forEach { point -> lineTo(x(point.month), y(bottom(point))) }
                    close()
                }
            val income = { point: YearPlanPoint -> point.income.toFloat() }
            val spending = { point: YearPlanPoint -> point.expenses.toFloat() }
            val committed = { point: YearPlanPoint -> point.committed() }
            runs.forEach { run ->
                if (run.size == 1) {
                    val point = run.first()
                    drawCircle(incomeColor, 3.5.dp.toPx(), Offset(x(point.month), y(income(point))))
                    drawCircle(expenseColor, 3.5.dp.toPx(), Offset(x(point.month), y(spending(point))))
                    if (hasMargins) drawCircle(marginColor, 3.5.dp.toPx(), Offset(x(point.month), y(committed(point))))
                    return@forEach
                }
                drawPath(areaPath(run, income, committed), gapColor.copy(alpha = 0.14f))
                if (hasMargins) {
                    drawPath(areaPath(run, committed, spending), marginColor.copy(alpha = 0.35f))
                    drawPath(
                        linePath(run, committed),
                        marginColor,
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
                drawPath(linePath(run, income), incomeColor, style = line)
                drawPath(linePath(run, spending), expenseColor, style = line)
            }
            drawLine(axisColor, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
        }
        Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            for (month in 1..12) {
                Text(
                    text = monthShortName(month).take(1),
                    modifier = Modifier.align(BiasAlignment((month - 1) / 11f * 2f - 1f, 0f)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BalanceRow(label: String, value: String, legend: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        legend()
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun YearBanner(text: String, color: Color, action: (@Composable () -> Unit)? = null) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.12f),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
            action?.let { Box(modifier = Modifier.align(Alignment.End)) { it() } }
        }
    }
}

@Composable
private fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(start = 4.dp, top = 6.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

/** Title of the categories without a yearly margin, with the color legend behind an info button. */
@Composable
private fun OthersTitle(isPlanEnabled: Boolean) {
    var showLegend by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionTitle(
            text = stringResource(if (isPlanEnabled) R.string.budget_year_plan_unplanned_title else R.string.categories),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { showLegend = true }) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = stringResource(R.string.budget_year_colors_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (showLegend) {
        AlertDialog(
            onDismissRequest = { showLegend = false },
            title = { Text(stringResource(R.string.budget_year_colors_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (isPlanEnabled) {
                        Text(
                            text = stringResource(R.string.budget_year_plan_unplanned_description),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    SpendLegend()
                }
            },
            confirmButton = {
                TextButton(onClick = { showLegend = false }) { Text(stringResource(R.string.annual_close)) }
            },
        )
    }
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
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(if (onInfoClick != null) Modifier.clickable(role = Role.Button, onClick = onInfoClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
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
        shape = RoundedCornerShape(50),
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

/** Short status of a category: its pace when it has a yearly margin, otherwise how its spending compares to plan. */
@Composable
private fun CategoryStatusPill(item: YearCategoryItem, currency: String) {
    val plan = item.plan
    if (plan != null) {
        val label = paceLabel(plan.pace) ?: return
        val detail = paceDetail(plan, currency)
        var showDetail by remember { mutableStateOf(false) }
        AnnualChip(
            label = label,
            color = paceColor(plan.pace),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button) { showDetail = true },
        )
        if (showDetail && detail != null) DetailDialog(detail) { showDetail = false }
    } else {
        spendChipLabel(item.category)?.let { (label, color) -> AnnualChip(label = label, color = color) }
    }
}

@Composable
private fun spendChipLabel(category: YearSummaryCategory): Pair<String, Color>? {
    val status = spendStatus(category.plannedYtd, category.actualYtd)
    val label = when (status) {
        SpendStatus.NONE -> return null
        SpendStatus.UNDER -> stringResource(R.string.budget_year_chip_under)
        SpendStatus.ON_PLAN -> stringResource(R.string.budget_year_chip_on_plan)
        SpendStatus.OVER, SpendStatus.WAY_OVER -> if (category.plannedYtd.signum() > 0) {
            val percent = (category.actualYtd - category.plannedYtd).multiply(BigDecimal(100))
                .divide(category.plannedYtd, 0, RoundingMode.HALF_UP).toInt()
            stringResource(R.string.budget_year_chip_over, percent)
        } else {
            stringResource(R.string.budget_year_chip_no_plan)
        }
    }
    return label to statusColor(status)
}
/*endregion*/

/*region Favorites*/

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
    val plan = item.plan
    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.padding(top = CardEdge), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(modifier = Modifier.padding(start = CardEdge, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                CategoryIcon(category, 44)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CategoryStatusPill(item, currency)
                }
                FavoriteButton(isFavorite = item.isFavorite, onToggle = onToggleFavorite)
            }
            if (plan != null) {
                PlanDetails(
                    plan = plan,
                    currentMonth = currentMonth,
                    categoryNames = categoryNames,
                    currency = currency,
                    horizontalPadding = CardEdge,
                )
            } else {
                SpendDetails(
                    category = category,
                    lastMonthToDate = lastMonthToDate,
                    currency = currency,
                    modifier = Modifier.padding(start = CardEdge, end = CardEdge, bottom = CardEdge),
                )
            }
        }
    }
}

@Composable
private fun SpendDetails(
    category: YearSummaryCategory,
    lastMonthToDate: Int,
    currency: String,
    modifier: Modifier = Modifier,
    showHeadline: Boolean = true,
) {
    val month = category.months.firstOrNull { it.month == lastMonthToDate }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showHeadline) {
            Column {
                Text(
                    text = stringResource(R.string.budget_year_spent_to_date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = category.actualYtd.money(currency),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        SpendProgressBar(planned = category.plannedYtd, actual = category.actualYtd, height = 12)
        Text(
            text = stringResource(
                R.string.budget_year_spent_of_planned,
                category.actualYtd.money(currency),
                category.plannedYtd.money(currency),
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
        MonthBars(months = category.months, lastMonthToDate = lastMonthToDate, currency = currency)
    }
}
/*endregion*/

/*region Category lists*/

/** Rows grouped in one card. A tap opens a row's details; a long press shows its favorite button. */
@Composable
private fun CategoryGroup(
    items: List<YearCategoryItem>,
    lastMonthToDate: Int,
    currentMonth: Int,
    categoryNames: Map<Int, String>,
    currency: String,
    onEvent: (Event) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            items.forEachIndexed { index, item ->
                CategoryListRow(
                    item = item,
                    lastMonthToDate = lastMonthToDate,
                    currentMonth = currentMonth,
                    categoryNames = categoryNames,
                    currency = currency,
                    onToggleFavorite = { onEvent(Event.FavoriteToggled(item.category.id)) },
                )
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = RowEdge + 52.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryListRow(
    item: YearCategoryItem,
    lastMonthToDate: Int,
    currentMonth: Int,
    categoryNames: Map<Int, String>,
    currency: String,
    onToggleFavorite: () -> Unit,
) {
    val category = item.category
    val plan = item.plan
    var isExpanded by rememberSaveable(category.id) { mutableStateOf(false) }
    var showFavorite by rememberSaveable(category.id) { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (showFavorite) colors.onSurface.copy(alpha = 0.05f) else Color.Transparent)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = stringResource(
                        if (isExpanded) R.string.annual_hide_details else R.string.annual_show_details,
                    ),
                    onLongClickLabel = stringResource(R.string.budget_year_row_show_favorite),
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showFavorite = !showFavorite
                    },
                    onClick = { isExpanded = !isExpanded },
                )
                .padding(horizontal = RowEdge, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryIcon(category, 40)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (category.isExcludedFromBudgets) colors.onSurfaceVariant else colors.onSurface,
                    )
                    RowSubtitle(item = item, currentMonth = currentMonth, currency = currency)
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (plan != null) {
                    PlannedRowAmount(plan = plan, currentMonth = currentMonth, currency = currency)
                } else {
                    spendChipLabel(category)?.let { (label, color) -> AnnualChip(label = label, color = color) }
                }
                AnimatedVisibility(visible = showFavorite) {
                    FavoriteButton(isFavorite = item.isFavorite) {
                        showFavorite = false
                        onToggleFavorite()
                    }
                }
            }
            if (plan == null) {
                MonthStrip(
                    months = category.months,
                    lastMonthToDate = lastMonthToDate,
                    modifier = Modifier.padding(start = 52.dp),
                )
            }
        }
        AnimatedVisibility(visible = isExpanded) {
            if (plan != null) {
                PlanDetails(
                    plan = plan,
                    currentMonth = currentMonth,
                    categoryNames = categoryNames,
                    currency = currency,
                    horizontalPadding = RowEdge,
                    showHeadline = false,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                SpendDetails(
                    category = category,
                    lastMonthToDate = lastMonthToDate,
                    currency = currency,
                    showHeadline = false,
                    modifier = Modifier.padding(start = RowEdge, end = RowEdge, bottom = RowEdge),
                )
            }
        }
    }
}

@Composable
private fun RowSubtitle(item: YearCategoryItem, currentMonth: Int, currency: String) {
    val plan = item.plan
    val category = item.category
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val (text, color) = when {
        plan != null && (plan.pace == AnnualPlanPace.AMBER || plan.pace == AnnualPlanPace.RED) ->
            paceLabel(plan.pace).orEmpty() to paceColor(plan.pace)

        plan != null && plan.perMonth(currentMonth).signum() > 0 ->
            stringResource(R.string.budget_year_row_per_month, plan.perMonth(currentMonth).money(currency)) to muted

        plan != null -> paceLabel(plan.pace).orEmpty() to muted

        category.isExcludedFromBudgets -> stringResource(R.string.budget_year_excluded_from_totals) to muted

        else -> stringResource(
            R.string.budget_year_row_spent_of,
            category.actualYtd.money(currency),
            category.plannedYtd.money(currency),
        ) to muted
    }
    if (text.isNotEmpty()) {
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlannedRowAmount(plan: AnnualPlanCategory, currentMonth: Int, currency: String) {
    val remaining = plan.remainingForYear(currentMonth)
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = remaining.money(currency),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (remaining.signum() < 0) AnnualColors.error else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = stringResource(
                if (plan.monthsLeft() > 0) R.string.budget_year_row_until_december else R.string.budget_year_row_year_end,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
/*endregion*/
