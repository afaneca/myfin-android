package com.afaneca.myfin.ui.budgets.year

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Speed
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.YearSummaryTotals
import com.afaneca.myfin.domain.model.budgetGap
import com.afaneca.myfin.domain.model.PlanGap
import com.afaneca.myfin.domain.model.planGap
import com.afaneca.myfin.domain.model.SpendStatus
import com.afaneca.myfin.domain.model.YearActivityEntry
import com.afaneca.myfin.domain.model.YearActivityType
import com.afaneca.myfin.domain.model.YearOverview
import com.afaneca.myfin.domain.model.YearPhase
import com.afaneca.myfin.domain.model.YearTime
import com.afaneca.myfin.domain.model.marginNote
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import com.afaneca.myfin.ui.common.MFSelectionField
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing

private val CardShape = RoundedCornerShape(28.dp)
private val CardEdge = 20.dp
private val RowEdge = 16.dp

/** From this font scale on, favourite tiles take the full width so their figures fit. */
// From this font scale tiles go one to a row and row chips move under the text.
internal const val LARGE_FONT_SCALE = 1.5f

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
    val time = uiState.time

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
                        year = uiState.year,
                        time = time,
                        overview = entry.overview,
                        hasMargins = entry.hasMargins,
                        hasNoBudgets = entry.hasNoBudgets,
                        isCreatingBudget = uiState.isCreatingBudget,
                        totals = uiState.summary?.totals,
                        currency = currency,
                        onEvent = onEvent,
                    )

                    YearEntry.LoadFailed -> YearBanner(
                        text = stringResource(R.string.budget_year_load_failed),
                        color = AnnualColors.error,
                    ) {
                        TextButton(onClick = { onEvent(Event.Retry) }) { Text(stringResource(R.string.annual_retry)) }
                    }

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
                        figures = entry.item.figures(time),
                        year = uiState.year,
                        currency = currency,
                        onClick = { onEvent(Event.CategoryClicked(entry.item.category.id)) },
                    )

                    YearEntry.FavoritesHint -> MutedText(stringResource(R.string.budget_year_favorites_star_hint))

                    is YearEntry.PlannedGroup -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle(stringResource(R.string.budget_year_plan_other_planned_title))
                        RowGroup(entry.items) { item ->
                            MarginRow(
                                item = item,
                                time = time,
                                routes = uiState.routes,
                                categoryNames = categoryNames,
                                currency = currency,
                                onClick = { onEvent(Event.CategoryClicked(item.category.id)) },
                            )
                        }
                    }

                    is YearEntry.OthersGroup -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionTitle(
                            stringResource(
                                if (uiState.plan?.categories?.isNotEmpty() == true) {
                                    R.string.budget_year_plan_unplanned_title
                                } else {
                                    R.string.budget_year_other_categories
                                },
                            ),
                        )
                        RowGroup(entry.items) { item ->
                            PlainRow(
                                item = item,
                                time = time,
                                currency = currency,
                                onClick = { onEvent(Event.CategoryClicked(item.category.id)) },
                            )
                        }
                    }

                    YearEntry.Activity -> ActivityLog(
                        state = uiState,
                        categoryNames = categoryNames,
                        currency = currency,
                        onEvent = onEvent,
                    )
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
                    // Portuguese counts 0 as "one", so zero gets its own string.
                    text = if (entries.isEmpty()) {
                        stringResource(R.string.budget_year_activity_count_zero)
                    } else {
                        pluralStringResource(R.plurals.budget_year_activity_count, entries.size, entries.size)
                    },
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

/*region Top*/

/**
 * The year at a glance, centred in a card: the year switcher, one big figure with two lines under it (what it is,
 * and over how many categories), and how many categories are below or above plan.
 */
@Composable
private fun YearHero(
    year: Int,
    time: YearTime,
    overview: YearOverview?,
    hasMargins: Boolean,
    hasNoBudgets: Boolean,
    isCreatingBudget: Boolean,
    totals: YearSummaryTotals?,
    currency: String,
    onEvent: (Event) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onEvent(Event.PreviousYearClicked) }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.annual_previous_year))
                }
                Text(text = year.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onEvent(Event.NextYearClicked) }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.annual_next_year))
                }
            }
            if (hasNoBudgets) {
                // The server estimates every month from the last budget: no totals, never "spent", an offer to start.
                Text(
                    text = stringResource(R.string.budget_year_no_budgets_title, year),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (hasMargins && overview != null) {
                    HeroFigure(
                        amount = overview.total.abs().wholeMoney(currency),
                        line = stringResource(R.string.budget_year_to_spend_in, year),
                        detail = pluralStringResource(
                            R.plurals.budget_year_hero_in_categories_estimated,
                            overview.categories,
                            overview.categories,
                        ),
                    )
                }
                FilledTonalButton(
                    onClick = { onEvent(Event.CreateBudgetClicked) },
                    enabled = !isCreatingBudget,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.budget_year_no_budgets_create))
                }
                return@Column
            }
            if (overview == null) return@Column
            if (!hasMargins) {
                NoMarginHero(totals = totals, year = year, time = time, currency = currency)
                return@Column
            }
            val isOver = overview.total.signum() < 0
            HeroFigure(
                amount = overview.total.abs().wholeMoney(currency),
                line = when {
                    isOver -> stringResource(R.string.budget_year_hero_above_budget)
                    time.phase == YearPhase.ENDED -> stringResource(R.string.budget_year_left_at_end, year)
                    time.phase == YearPhase.NOT_STARTED -> stringResource(R.string.budget_year_to_spend_in, year)
                    else -> stringResource(R.string.budget_year_left_until_december)
                },
                detail = pluralStringResource(R.plurals.budget_year_hero_in_categories, overview.categories, overview.categories),
            )
            if (overview.below > 0 || overview.above > 0) {
                FlowRow(
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (overview.below > 0) {
                        FigureBadge(
                            text = pluralStringResource(R.plurals.budget_year_badge_below, overview.below, overview.below),
                            icon = Icons.Filled.CheckCircle,
                            tone = belowPlanTone(),
                        )
                    }
                    if (overview.above > 0) {
                        FigureBadge(
                            text = pluralStringResource(R.plurals.budget_year_badge_above, overview.above, overview.above),
                            icon = Icons.Filled.Speed,
                            tone = abovePlanTone(),
                        )
                    }
                }
            }
        }
    }
}

/** The big figure of the top and the lines under it, centred. */
@Composable
private fun HeroFigure(amount: String, line: String, detail: String? = null) {
    Text(
        text = amount,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 4.dp),
    )
    listOfNotNull(line, detail).forEach {
        Text(
            text = it,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
}
/*endregion*/

/** Without yearly margins: how far the year's spending is below or above its budgets so far. */
@Composable
private fun NoMarginHero(totals: YearSummaryTotals?, year: Int, time: YearTime, currency: String) {
    totals ?: return
    val isNotStarted = time.phase == YearPhase.NOT_STARTED
    val gap = totals.budgetGap
    HeroFigure(
        amount = (if (isNotStarted) totals.plannedYear else gap.abs()).wholeMoney(currency),
        line = when {
            isNotStarted -> stringResource(R.string.budget_year_to_spend_in, year)
            else -> when (planGap(gap)) {
                PlanGap.BELOW -> stringResource(R.string.budget_year_hero_below_budget)
                PlanGap.ABOVE -> stringResource(R.string.budget_year_hero_above_budget)
                PlanGap.ON_PLAN -> stringResource(R.string.budget_year_hero_on_budget)
            }
        },
    )
}

/*region Favorites and rows*/

/** Rows grouped in one card. */
@Composable
private fun RowGroup(items: List<YearCategoryItem>, row: @Composable (YearCategoryItem) -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            items.forEachIndexed { index, item ->
                row(item)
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

/**
 * A category with a yearly margin: its note and the year with margin, what is left of this month's budget
 * and a bar of this month's share spent. Without a budget this month, the year leads instead.
 */
@Composable
private fun MarginRow(
    item: YearCategoryItem,
    time: YearTime,
    routes: List<AnnualPlanRoute>,
    categoryNames: Map<Int, String>,
    currency: String,
    onClick: () -> Unit,
) {
    val plan = item.plan ?: return
    val figures = item.figures(time)
    val month = figures.month
    val remaining = month?.left ?: figures.untilDecember ?: java.math.BigDecimal.ZERO
    val isOver = remaining.signum() < 0
    val note = marginNoteText(plan.marginNote(routes, figures), categoryNames, currency)
    val yearLine = if (month != null) yearLineText(figures, currency, isShort = true)?.first else null
    CategoryRowLayout(
        item = item,
        subtitle = listOfNotNull(note, yearLine).joinToString("\n").ifEmpty { null },
        onClick = onClick,
        trailing = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = remaining.abs().wholeMoney(currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isOver) AnnualColors.warning else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = when {
                        isOver -> stringResource(R.string.budget_year_row_over)
                        month != null -> stringResource(R.string.budget_year_left_in_month, monthInText(month.month))
                        else -> stringResource(R.string.budget_year_row_left)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        below = {
            CategoryProgressBar(
                progress = month?.spentShare ?: figures.yearSpentShare,
                colorGradient = item.category.colorGradient,
                isOver = isOver,
                modifier = Modifier.padding(start = 52.dp, top = 10.dp),
            )
        },
    )
}

/**
 * A category without a yearly margin: this month's spending of its budget and a pill with what is left or over.
 * Without a budget this month, the year's spending and status instead.
 */
@Composable
private fun PlainRow(item: YearCategoryItem, time: YearTime, currency: String, onClick: () -> Unit) {
    val category = item.category
    val figures = item.figures(time)
    val month = figures.month
    val chipBelow = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    val chip: @Composable () -> Unit = {
        if (month != null) {
            val left = month.left
            when (planGap(left)) {
                PlanGap.BELOW -> StatusChip(
                    stringResource(R.string.budget_year_row_left_amount, left.wholeMoney(currency)),
                    SpendStatus.UNDER,
                )
                PlanGap.ABOVE -> StatusChip(
                    stringResource(R.string.budget_year_row_over_amount, left.abs().wholeMoney(currency)),
                    SpendStatus.OVER,
                )
                PlanGap.ON_PLAN -> StatusChip(stringResource(R.string.budget_year_row_on_budget), SpendStatus.ON_PLAN)
            }
        } else {
            statusChipText(figures.status, figures.plannedYear, figures.spentYear)?.let { (text, status) ->
                StatusChip(text = text, status = status)
            }
        }
    }
    CategoryRowLayout(
        item = item,
        subtitle = when {
            category.isExcludedFromBudgets -> stringResource(R.string.budget_year_excluded_from_totals)
            month != null -> stringResource(
                R.string.budget_year_detail_month_spent_of,
                month.spent.wholeMoney(currency),
                month.planned.wholeMoney(currency),
            )
            else -> stringResource(
                R.string.budget_year_spent_of,
                figures.spentYear.wholeMoney(currency),
                figures.plannedYear.wholeMoney(currency),
            )
        },
        onClick = onClick,
        trailing = { if (!chipBelow) chip() },
        below = if (chipBelow) {
            { Box(modifier = Modifier.padding(start = 52.dp, top = 8.dp)) { chip() } }
        } else {
            null
        },
    )
}

@Composable
private fun CategoryRowLayout(
    item: YearCategoryItem,
    subtitle: String?,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
    below: (@Composable () -> Unit)? = null,
) {
    val category = item.category
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = RowEdge, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryIconCircle(colorGradient = category.colorGradient, iconKey = category.iconKey)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (category.isExcludedFromBudgets) colors.onSurfaceVariant else colors.onSurface,
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
        below?.invoke()
    }
}
/*endregion*/

/*region Small blocks*/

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
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
        // A filled, tonal field: the outline shows only while it has focus.
        colors = mfOutlinedTextFieldColors().copy(
            unfocusedIndicatorColor = Color.Transparent,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}
/*endregion*/
