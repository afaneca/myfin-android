package com.afaneca.myfin.ui.budgets.year.category

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.CategoryFigures
import com.afaneca.myfin.domain.model.CategoryMonth
import com.afaneca.myfin.domain.model.MonthStage
import com.afaneca.myfin.domain.model.RemainingBreakdown
import com.afaneca.myfin.domain.model.YearPhase
import com.afaneca.myfin.ui.budgets.year.AnnualColors
import com.afaneca.myfin.ui.budgets.year.FigureGoalPill
import com.afaneca.myfin.ui.budgets.year.YearCategoryItem
import com.afaneca.myfin.ui.budgets.year.categoryHeadline
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.Event
import com.afaneca.myfin.ui.budgets.year.figurePill
import com.afaneca.myfin.ui.budgets.year.monthFullName
import com.afaneca.myfin.ui.budgets.year.monthInText
import com.afaneca.myfin.ui.budgets.year.perMonthLine
import com.afaneca.myfin.ui.budgets.year.untilDecemberText
import com.afaneca.myfin.ui.budgets.year.wholeMoney
import com.afaneca.myfin.ui.goals.GOAL_SECONDARY_ALPHA
import com.afaneca.myfin.ui.goals.GoalColors
import com.afaneca.myfin.ui.goals.GoalIconCircle
import com.afaneca.myfin.ui.goals.goalColors
import com.afaneca.myfin.ui.goals.goalFill
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import java.math.BigDecimal

private val CardShape = RoundedCornerShape(28.dp)

/** The tinted header runs edge to edge; its content stays clear of the status bar, the cutout and side navigation bars. */
private val headerInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

@Composable
fun YearCategoryContent(
    uiState: YearCategoryContract.MainState,
    currency: String,
    onEvent: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadingState = LocalLoadingState.current
    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }
    val spacing = LocalSpacing.current
    val item = uiState.item
    val figures = uiState.figures

    val scrollState = rememberScrollState()
    var headerHeight by remember { mutableIntStateOf(0) }
    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { onEvent(Event.Refresh) },
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(scrollState),
        ) {
            if (item == null || figures == null) {
                Row(modifier = Modifier.windowInsetsPadding(headerInsets).padding(spacing.extraSmall)) {
                    BackButton(tint = MaterialTheme.colorScheme.onSurface) { onEvent(Event.BackClicked) }
                }
                val message = when {
                    uiState.hasLoadFailed -> R.string.budget_year_load_failed
                    uiState.isNotFound -> R.string.budget_year_detail_not_found
                    else -> null
                }
                message?.let {
                    Column(modifier = Modifier.padding(horizontal = spacing.large)) {
                        Text(
                            text = stringResource(it, uiState.year),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (uiState.hasLoadFailed) {
                            TextButton(onClick = { onEvent(Event.Retry) }) { Text(stringResource(R.string.annual_retry)) }
                        }
                    }
                }
                return@Column
            }
            val colors = goalColors(item.category.colorGradient)
            CategoryHeader(
                modifier = Modifier.onSizeChanged { headerHeight = it.height },
                item = item,
                figures = figures,
                year = uiState.year,
                colors = colors,
                isPlanEnabled = uiState.isPlanEnabled,
                currency = currency,
                onEvent = onEvent,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.medium)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.budget_year_detail_months),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp, top = spacing.small),
                )
                MonthList(
                    months = uiState.months,
                    colors = colors,
                    busyMonth = uiState.busyMonth,
                    currency = currency,
                    onMonthClicked = { onEvent(Event.MonthClicked(it)) },
                )
                uiState.breakdown?.let {
                    BreakdownCard(breakdown = it, isYearEnded = figures.time.phase == YearPhase.ENDED, currency = currency)
                }
            }
        }
        // Once the tinted header has scrolled away, keep the list from running under the status bar.
        if (headerHeight > 0 && scrollState.value >= headerHeight) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.background),
            )
        }
    }
}

@Composable
private fun BackButton(tint: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.arrow_back_24),
            contentDescription = stringResource(R.string.go_back),
            tint = tint,
        )
    }
}

@Composable
private fun CategoryHeader(
    modifier: Modifier = Modifier,
    item: YearCategoryItem,
    figures: CategoryFigures,
    year: Int,
    colors: GoalColors,
    isPlanEnabled: Boolean,
    currency: String,
    onEvent: (Event) -> Unit,
) {
    val headline = categoryHeadline(figures, year, currency, isHeader = true)
    val secondary = colors.content.copy(alpha = GOAL_SECONDARY_ALPHA)
    val untilDecember = figures.untilDecember
    // The lines under the big figure, without repeating what the headline already says.
    val lines = buildList {
        if (figures.month != null) {
            if (untilDecember != null) add(untilDecemberText(untilDecember, currency))
            else add(
                stringResource(
                    R.string.budget_year_spent_of_this_year,
                    figures.spentYear.wholeMoney(currency),
                    figures.plannedYear.wholeMoney(currency),
                ),
            )
        }
        if (figures.time.phase == YearPhase.RUNNING) perMonthLine(figures, currency)?.let(::add)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(colors.container)
            .goalFill(headline.fill, colors.fill),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(headerInsets)
                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(tint = colors.content) { onEvent(Event.BackClicked) }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { onEvent(Event.FavoriteToggled) }) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = stringResource(
                            if (item.isFavorite) R.string.budget_year_remove_favorite else R.string.budget_year_add_favorite,
                        ),
                        tint = colors.content,
                    )
                }
                if (isPlanEnabled) {
                    IconButton(onClick = { onEvent(Event.PlanClicked) }) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = stringResource(R.string.budget_year_planner_open),
                            tint = colors.content,
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                GoalIconCircle(iconKey = item.category.iconKey, colors = colors, size = 56.dp, iconSize = 30.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = item.category.name,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(text = headline.caption, style = MaterialTheme.typography.titleSmall, color = secondary)
                Text(
                    text = headline.amount,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                )
                headline.detail?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = secondary)
                }
                if (lines.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    lines.forEach {
                        Text(text = it, style = MaterialTheme.typography.bodyMedium, color = colors.content)
                    }
                }
                figurePill(figures, currency, isLong = true)?.let {
                    Spacer(modifier = Modifier.height(14.dp))
                    FigureGoalPill(it, colors)
                }
            }
        }
    }
}

@Composable
private fun MonthList(
    months: List<CategoryMonth>,
    colors: GoalColors,
    busyMonth: Int?,
    currency: String,
    onMonthClicked: (Int) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            months.forEachIndexed { index, month ->
                MonthRow(
                    month = month,
                    colors = colors,
                    isBusy = busyMonth == month.month,
                    currency = currency,
                    onClick = { onMonthClicked(month.month) },
                )
                if (index < months.lastIndex && month.stage != MonthStage.CURRENT && months[index + 1].stage != MonthStage.CURRENT) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthRow(
    month: CategoryMonth,
    colors: GoalColors,
    isBusy: Boolean,
    currency: String,
    onClick: () -> Unit,
) {
    val isCurrent = month.stage == MonthStage.CURRENT
    val scheme = MaterialTheme.colorScheme
    // The month in progress is tinted with the category colour, so its text uses the colour made for that tint.
    val content = if (isCurrent) colors.content else scheme.onSurface
    val muted = if (isCurrent) colors.content.copy(alpha = GOAL_SECONDARY_ALPHA) else scheme.onSurfaceVariant
    val monthName = monthInText(month.month)
    val subtitle = when {
        !month.hasBudget -> stringResource(R.string.budget_year_detail_month_no_budget)
        isCurrent -> stringResource(R.string.budget_year_detail_month_running)
        month.stage == MonthStage.PAST -> stringResource(
            R.string.budget_year_detail_month_spent_of,
            month.spent.wholeMoney(currency),
            month.planned.wholeMoney(currency),
        )
        else -> stringResource(R.string.budget_year_detail_month_budget, month.planned.wholeMoney(currency))
    }
    val actionLabel = stringResource(
        if (month.hasBudget) R.string.budget_year_detail_month_open else R.string.budget_year_detail_create_for,
        monthName,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isCurrent) colors.container else Color.Transparent)
            .clickable(enabled = !isBusy, role = Role.Button, onClickLabel = actionLabel, onClick = onClick)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = monthFullName(month.month),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                color = content,
            )
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = muted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (!month.hasBudget) {
            FilledTonalButton(
                onClick = onClick,
                enabled = !isBusy,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.budget_year_detail_create))
            }
            return@Row
        }
        MonthFigure(month = month, isCurrent = isCurrent, content = content, currency = currency)
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = muted,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/** Right side of a month: what it left or overspent once past, what is left while it runs, nothing ahead of it. */
@Composable
private fun MonthFigure(month: CategoryMonth, isCurrent: Boolean, content: Color, currency: String) {
    val left = month.left
    val isOver = left.signum() < 0
    val text = when (month.stage) {
        MonthStage.FUTURE -> return
        MonthStage.CURRENT -> stringResource(
            if (isOver) R.string.budget_year_detail_month_over else R.string.budget_year_detail_month_left,
            left.abs().wholeMoney(currency),
        )
        MonthStage.PAST -> left.wholeMoney(currency, signed = true)
    }
    val color = when {
        isCurrent -> content
        left.setScale(0, java.math.RoundingMode.HALF_UP).signum() == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        isOver -> AnnualColors.warning
        else -> AnnualColors.success
    }
    Text(text = text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = color)
}

/** How the money left until December adds up, one line per part; parts that are zero are left out. */
@Composable
private fun BreakdownCard(breakdown: RemainingBreakdown, isYearEnded: Boolean, currency: String) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.budget_year_plan_breakdown_title, breakdown.total.wholeMoney(currency)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_budgets), breakdown.budgets.wholeMoney(currency))
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_margin), breakdown.margin, currency)
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_received), breakdown.received, currency)
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_routed_out), breakdown.sent.negate(), currency)
            BreakdownLine(stringResource(R.string.budget_year_breakdown_left_budget), breakdown.leftBudget.negate(), currency)
            BreakdownLine(stringResource(R.string.budget_year_breakdown_moved), breakdown.moved, currency)
            BreakdownLine(stringResource(R.string.budget_year_breakdown_other), breakdown.other, currency)
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_spent), breakdown.spent.negate(), currency)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BreakdownLine(
                label = stringResource(
                    if (isYearEnded) R.string.budget_year_breakdown_total_ended else R.string.budget_year_breakdown_total,
                ),
                value = breakdown.total.wholeMoney(currency),
                isStrong = true,
            )
        }
    }
}

/** A signed line, hidden when it rounds to zero. */
@Composable
private fun BreakdownLine(label: String, amount: BigDecimal, currency: String) {
    if (amount.setScale(0, java.math.RoundingMode.HALF_UP).signum() == 0) return
    BreakdownLine(label, amount.wholeMoney(currency, signed = true))
}

@Composable
private fun BreakdownLine(label: String, value: String, isStrong: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isStrong) FontWeight.Bold else FontWeight.Normal,
            color = if (isStrong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isStrong) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}
