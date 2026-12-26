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
import com.afaneca.myfin.ui.budgets.year.abovePlanTone
import com.afaneca.myfin.ui.budgets.year.LARGE_FONT_SCALE
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.heightIn
import com.afaneca.myfin.domain.model.CategoryFigures
import com.afaneca.myfin.domain.model.CategoryMonth
import com.afaneca.myfin.domain.model.MonthStage
import com.afaneca.myfin.domain.model.RemainingBreakdown
import com.afaneca.myfin.domain.model.YearPhase
import com.afaneca.myfin.domain.model.hasEstimatedMonths
import com.afaneca.myfin.ui.budgets.year.AnnualColors
import com.afaneca.myfin.ui.budgets.year.FigureGoalPill
import com.afaneca.myfin.ui.budgets.year.YearCategoryItem
import com.afaneca.myfin.ui.budgets.year.categoryHeadline
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.Event
import com.afaneca.myfin.ui.budgets.year.figurePill
import com.afaneca.myfin.ui.budgets.year.monthFullName
import com.afaneca.myfin.ui.budgets.year.monthInText
import com.afaneca.myfin.ui.budgets.year.perMonthLine
import com.afaneca.myfin.ui.budgets.year.yearPill
import com.afaneca.myfin.ui.budgets.year.wholeMoney
import com.afaneca.myfin.ui.goals.GOAL_SECONDARY_ALPHA
import com.afaneca.myfin.ui.goals.GoalColors
import com.afaneca.myfin.ui.goals.contrastRatio
import androidx.compose.ui.graphics.lerp
import com.afaneca.myfin.ui.goals.GoalIconCircle
import com.afaneca.myfin.ui.goals.goalColors
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import java.math.BigDecimal
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.afaneca.myfin.domain.model.CategoryProgress
import com.afaneca.myfin.domain.model.SpendingBar
import com.afaneca.myfin.domain.model.yearRemaining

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
                uiState.progress?.let {
                    ProgressSection(progress = it, year = uiState.year, colors = colors, currency = currency)
                }
                SectionLabel(stringResource(R.string.budget_year_detail_months), Modifier.padding(top = spacing.small))
                MonthList(
                    months = uiState.months,
                    busyMonth = uiState.busyMonth,
                    currency = currency,
                    onMonthClicked = { onEvent(Event.MonthClicked(it)) },
                )
                uiState.breakdown?.let {
                    SectionLabel(
                        stringResource(
                            if (it.total.signum() < 0) R.string.budget_year_plan_breakdown_title_over else R.string.budget_year_plan_breakdown_title,
                            it.total.abs().wholeMoney(currency),
                        ),
                        Modifier.padding(top = spacing.small),
                    )
                    BreakdownCard(
                        breakdown = it,
                        isYearEnded = figures.time.phase == YearPhase.ENDED,
                        hasEstimatedMonths = item.plan?.hasEstimatedMonths == true,
                        currency = currency,
                    )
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
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.padding(start = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
    // Under the month's figures, the year once, as on the favourite cards; when the year already leads, nothing.
    val yearLine = if (figures.month == null) null else yearPill(figures, year, currency)?.text
    val paceLine = if (figures.time.phase == YearPhase.RUNNING) perMonthLine(figures, currency) else null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(colors.container),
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
                        tint = if (item.isFavorite) AnnualColors.warning else colors.content,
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
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Normal,
                    color = colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(text = headline.caption, style = MaterialTheme.typography.bodyMedium, color = secondary)
                Text(
                    text = headline.amount,
                    fontSize = 44.sp,
                    lineHeight = 52.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                )
                headline.detail?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, color = secondary)
                }
                if (yearLine != null || paceLine != null) Spacer(modifier = Modifier.height(14.dp))
                yearLine?.let { line ->
                    val bold = figures.yearRemaining?.abs()?.wholeMoney(currency)
                    Text(
                        text = buildAnnotatedString {
                            val at = bold?.let { line.indexOf(it) } ?: -1
                            if (at < 0) {
                                append(line)
                            } else {
                                append(line.substring(0, at))
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
                                append(line.substring(at + bold!!.length))
                            }
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.content,
                    )
                }
                paceLine?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = secondary)
                }
                // The year line already says how the year stands while the month leads.
                if (figures.month == null) figurePill(figures, currency, isLong = true)?.let {
                    Spacer(modifier = Modifier.height(14.dp))
                    FigureGoalPill(it, colors)
                }
            }
        }
    }
}

/** Spent so far this week, this month and this year, each against its budget, with a mark for today. */
@Composable
private fun ProgressSection(progress: CategoryProgress, year: Int, colors: GoalColors, currency: String) {
    val spacing = LocalSpacing.current
    val bars = listOfNotNull(progress.week, progress.month, progress.year)
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionLabel(stringResource(R.string.budget_year_detail_progress_title), Modifier.weight(1f))
        if (bars.any { it.elapsed != null }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 4.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 2.dp, height = 14.dp)
                        .background(MaterialTheme.colorScheme.onSurface, RoundedCornerShape(1.dp)),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.budget_year_detail_progress_today),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            progress.week?.let {
                ProgressRow(
                    label = stringResource(R.string.budget_year_detail_progress_week),
                    of = stringResource(R.string.budget_year_detail_progress_of, it.spent.wholeMoney(currency), it.budget.wholeMoney(currency)),
                    bar = it,
                    colors = colors,
                )
            }
            progress.month?.let {
                ProgressRow(label = monthFullName(progress.monthNumber), of = null, bar = it, colors = colors)
            }
            progress.year?.let {
                ProgressRow(
                    label = if (progress.isYearSoFar) {
                        stringResource(R.string.budget_year_detail_progress_year_so_far, year)
                    } else {
                        year.toString()
                    },
                    of = null,
                    bar = it,
                    colors = colors,
                )
            }
        }
    }
}

@Composable
private fun ProgressRow(label: String, of: String?, bar: SpendingBar, colors: GoalColors) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val amber = if (isDark) Color(0xFFFFB74D) else Color(0xFFF2B33D)
    // The category colour, deepened toward its text colour until the bar stands out from the card.
    val barColor = remember(colors, scheme.surfaceContainerLow) {
        var mix = 0f
        var color = colors.accent
        while (contrastRatio(color, scheme.surfaceContainerLow) < 3f && mix < 1f) {
            mix += 0.1f
            color = lerp(colors.accent, colors.content, mix)
        }
        color
    }
    val isOver = bar.isOver
    // The week over its budget says so with its amounts: a percentage of a small or empty week would only alarm.
    val figure = bar.percent?.takeIf { of == null || !isOver }?.let {
        stringResource(R.string.budget_year_detail_progress_percent, it)
    }
    val ofBelow = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    val description = listOfNotNull(label, of, figure).joinToString(", ")
    Column(modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = label,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
            )
            if (of != null && !ofBelow) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = of,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 1.dp),
                )
            }
            Spacer(modifier = Modifier.weight(1f).width(8.dp))
            figure?.let {
                Text(
                    text = it,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isOver) AnnualColors.warning else scheme.onSurface,
                )
            }
        }
        if (of != null && ofBelow) {
            Text(text = of, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(8.dp))
        val tick = scheme.onSurface
        val elapsed = bar.elapsed
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .drawWithContent {
                    drawContent()
                    if (elapsed != null) {
                        val x = (size.width * elapsed).coerceIn(1.dp.toPx(), size.width - 1.dp.toPx())
                        drawLine(tick, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(scheme.surfaceContainerHighest),
            ) {
                if (bar.fill > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (isOver) 1f else bar.fill)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isOver) amber else barColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthList(
    months: List<CategoryMonth>,
    busyMonth: Int?,
    currency: String,
    onMonthClicked: (Int) -> Unit,
) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            months.forEachIndexed { index, month ->
                MonthRow(
                    month = month,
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
    isBusy: Boolean,
    currency: String,
    onClick: () -> Unit,
) {
    val isCurrent = month.stage == MonthStage.CURRENT
    val scheme = MaterialTheme.colorScheme
    val content = if (isCurrent) scheme.onPrimaryContainer else scheme.onSurface
    val muted = if (isCurrent) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant
    val monthName = monthInText(month.month)
    // Between the month and its figure: what was spent of the budget, or what kind of month it is.
    val middle = when {
        !month.hasBudget -> stringResource(R.string.budget_year_detail_month_no_budget)
        month.stage == MonthStage.FUTURE -> stringResource(R.string.budget_year_detail_month_budget)
        else -> stringResource(
            R.string.budget_year_detail_month_spent_of,
            month.spent.wholeMoney(currency),
            month.planned.wholeMoney(currency),
        )
    }
    // With large text the middle goes under the month name, so the figure keeps its room.
    val middleBelow = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    val actionLabel = stringResource(
        if (month.hasBudget) R.string.budget_year_detail_month_open else R.string.budget_year_detail_create_for,
        monthName,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isCurrent) scheme.primaryContainer else Color.Transparent)
            .clickable(enabled = !isBusy, role = Role.Button, onClickLabel = actionLabel, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = monthFullName(month.month),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = content,
            )
            if (middleBelow) Text(text = middle, style = MaterialTheme.typography.bodySmall, color = muted)
        }
        if (!middleBelow) {
            Text(
                text = middle,
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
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
        MonthFigure(month = month, currency = currency)
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = muted,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/** Right side of a month: what it left or overspent once past, what is left while it runs, its budget ahead of it. */
@Composable
private fun MonthFigure(month: CategoryMonth, currency: String) {
    val left = month.left
    val isOver = left.signum() < 0
    val scheme = MaterialTheme.colorScheme
    val text = when (month.stage) {
        MonthStage.FUTURE -> month.planned.wholeMoney(currency)
        MonthStage.CURRENT -> stringResource(
            if (isOver) R.string.budget_year_detail_month_over else R.string.budget_year_detail_month_left,
            left.abs().wholeMoney(currency),
        )
        MonthStage.PAST -> left.wholeMoney(currency, signed = true)
    }
    val color = when {
        month.stage == MonthStage.FUTURE -> scheme.onSurface
        month.stage == MonthStage.CURRENT -> if (isOver) AnnualColors.warning else scheme.primary
        left.setScale(0, java.math.RoundingMode.HALF_UP).signum() == 0 -> scheme.onSurfaceVariant
        isOver -> abovePlanTone().content
        else -> scheme.secondary
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = if (month.stage == MonthStage.FUTURE) FontWeight.Normal else FontWeight.Bold,
        color = color,
        maxLines = 1,
    )
}

/** How the money left until December adds up, one line per part; parts that are zero are left out. */
@Composable
private fun BreakdownCard(breakdown: RemainingBreakdown, isYearEnded: Boolean, hasEstimatedMonths: Boolean, currency: String) {
    val isOver = breakdown.total.setScale(0, java.math.RoundingMode.HALF_UP).signum() < 0
    Surface(modifier = Modifier.fillMaxWidth(), shape = CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_budgets), breakdown.budgets.wholeMoney(currency))
            if (hasEstimatedMonths) {
                Text(
                    text = stringResource(R.string.budget_year_breakdown_estimated),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_margin), breakdown.margin, currency)
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_received), breakdown.received, currency)
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_routed_out), breakdown.sent.negate(), currency)
            BreakdownLine(stringResource(R.string.budget_year_breakdown_left_budget), breakdown.leftBudget.negate(), currency)
            BreakdownLine(stringResource(R.string.budget_year_breakdown_moved), breakdown.moved, currency)
            BreakdownLine(stringResource(R.string.budget_year_breakdown_other), breakdown.other, currency)
            BreakdownLine(stringResource(R.string.budget_year_plan_breakdown_spent), breakdown.spent.negate(), currency)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BreakdownLine(
                // An overspent year reads as an amount over, never as a negative amount left.
                label = stringResource(
                    when {
                        isOver && isYearEnded -> R.string.budget_year_breakdown_total_over_ended
                        isOver -> R.string.budget_year_breakdown_total_over
                        isYearEnded -> R.string.budget_year_breakdown_total_ended
                        else -> R.string.budget_year_breakdown_total
                    },
                ),
                value = breakdown.total.abs().wholeMoney(currency),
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
