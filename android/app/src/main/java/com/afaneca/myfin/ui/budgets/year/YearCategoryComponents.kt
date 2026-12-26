package com.afaneca.myfin.ui.budgets.year

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.CategoryFigures
import com.afaneca.myfin.domain.model.CategoryMonth
import com.afaneca.myfin.domain.model.MarginNote
import com.afaneca.myfin.domain.model.MonthPace
import com.afaneca.myfin.domain.model.pace
import com.afaneca.myfin.domain.model.PlanGap
import com.afaneca.myfin.domain.model.SpendStatus
import com.afaneca.myfin.domain.model.YearPhase
import com.afaneca.myfin.domain.model.budgetGap
import com.afaneca.myfin.domain.model.yearRemaining
import com.afaneca.myfin.domain.model.overPlanPercent
import com.afaneca.myfin.domain.model.planGap
import com.afaneca.myfin.ui.common.goalIconForKey
import com.afaneca.myfin.ui.goals.GOAL_SECONDARY_ALPHA
import com.afaneca.myfin.ui.goals.GoalColors
import com.afaneca.myfin.ui.goals.GoalIconCircle
import com.afaneca.myfin.ui.goals.goalColors
import com.afaneca.myfin.ui.goals.joinWithAnd
import com.afaneca.myfin.ui.utils.appLocale
import java.math.BigDecimal
import java.text.DateFormatSymbols

/** A month's name as it reads inside a sentence: lower case in Portuguese ("junho"), capitalised in English. */
@Composable
fun monthInText(month: Int): String =
    DateFormatSymbols(appLocale()).months.getOrNull(month - 1) ?: month.toString()

/** A short label next to a figure: its text and the icon that says whether it is good news. */
data class FigurePill(val text: String, val icon: ImageVector?, val isAbove: Boolean)

/**
 * What a category's tile or header shows: the big [amount], its [caption], one [detail] line, a [pill] and how full
 * the tint is ([fill], from 0 to 1). With [isHeader], captions start with a capital letter.
 */
data class CategoryHeadline(
    val amount: String,
    val caption: String,
    val detail: String?,
    val pill: FigurePill?,
    val fill: Float,
    val isOver: Boolean,
    /** The part of [detail] set in bold: the amount left until December. */
    val detailEmphasis: String? = null,
)

/**
 * The figures a favourite tile or a category header leads with. While the year runs and this month has a budget,
 * that is what is left of it (or what it is over), with the year on the line under it, for every category. Without a
 * budget this month, a past year or a year that hasn't started, the year's figure leads.
 */
@Composable
fun categoryHeadline(figures: CategoryFigures, year: Int, currency: String, isHeader: Boolean = false): CategoryHeadline {
    val month = figures.month
    val time = figures.time
    val yearLeft = figures.yearLeft
    fun pick(tile: Int, header: Int) = if (isHeader) header else tile
    if (month != null) {
        val isOver = month.left.signum() < 0
        val yearLine = if (isHeader) null else yearLineText(figures, currency, isShort = true)
        return CategoryHeadline(
            amount = month.left.abs().wholeMoney(currency),
            caption = stringResource(
                if (isOver) {
                    pick(R.string.budget_year_over_in_month, R.string.budget_year_detail_over_in_month)
                } else {
                    pick(R.string.budget_year_left_in_month, R.string.budget_year_detail_left_in_month)
                },
                monthInText(month.month),
            ),
            detail = if (isHeader) {
                stringResource(
                    R.string.budget_year_spent_of,
                    month.spent.wholeMoney(currency),
                    month.planned.wholeMoney(currency),
                )
            } else {
                yearLine?.first
            },
            pill = figurePill(figures, currency),
            fill = month.spentShare,
            isOver = isOver,
            detailEmphasis = if (isHeader) null else yearLine?.second,
        )
    }
    if (yearLeft == null) {
        return CategoryHeadline(
            amount = figures.spentYear.wholeMoney(currency),
            caption = stringResource(pick(R.string.budget_year_spent_in, R.string.budget_year_detail_spent_in), year),
            detail = stringResource(R.string.budget_year_of_budgeted, figures.plannedYear.wholeMoney(currency)),
            pill = figurePill(figures, currency),
            fill = figures.yearSpentShare,
            isOver = false,
        )
    }
    val isOver = yearLeft.signum() < 0
    val caption = when (time.phase) {
        YearPhase.RUNNING -> stringResource(
            if (figures.isSoFar) {
                if (isOver) {
                    pick(R.string.budget_year_over_so_far, R.string.budget_year_detail_over_so_far)
                } else {
                    pick(R.string.budget_year_left_so_far, R.string.budget_year_detail_left_so_far)
                }
            } else if (isOver) {
                pick(R.string.budget_year_over_the_year, R.string.budget_year_detail_over_the_year)
            } else {
                pick(R.string.budget_year_left_until_december, R.string.budget_year_detail_left_until_december)
            },
        )
        YearPhase.ENDED -> stringResource(
            if (isOver) {
                pick(R.string.budget_year_over_at_end, R.string.budget_year_detail_over_at_end)
            } else {
                pick(R.string.budget_year_left_at_end, R.string.budget_year_detail_left_at_end)
            },
            year,
        )
        YearPhase.NOT_STARTED -> stringResource(
            pick(R.string.budget_year_to_spend_in, R.string.budget_year_detail_to_spend_in),
            year,
        )
    }
    val detail = when (time.phase) {
        YearPhase.RUNNING -> stringResource(R.string.budget_year_no_budget_in_month, monthInText(time.currentMonth))
        YearPhase.ENDED -> stringResource(
            R.string.budget_year_spent_of,
            figures.spentYear.wholeMoney(currency),
            figures.yearBudget.wholeMoney(currency),
        )
        YearPhase.NOT_STARTED -> figures.perMonth?.let { stringResource(R.string.budget_year_per_month, it.wholeMoney(currency)) }
    }
    return CategoryHeadline(
        amount = yearLeft.abs().wholeMoney(currency),
        caption = caption,
        detail = detail,
        pill = figurePill(figures, currency),
        fill = if (time.phase == YearPhase.NOT_STARTED) 0f else figures.yearSpentShare,
        isOver = isOver,
    )
}

/** What is left until December: "with margin" for a category with a yearly margin, plain without one. */
/**
 * The year under the month's figures, with the part to put in bold: how much the year went over its budget,
 * what is left with a margin, or what was spent of the budgets. [isShort] leaves out what was spent of what.
 */
@Composable
fun yearLineText(figures: CategoryFigures, currency: String, isShort: Boolean): Pair<String, String>? {
    val yearLeft = figures.yearLeft ?: return null
    val spent = figures.spentYear.wholeMoney(currency)
    return when {
        yearLeft.signum() < 0 -> {
            val over = stringResource(R.string.budget_year_over_budget, yearLeft.abs().wholeMoney(currency))
            val text = if (isShort || figures.hasMargin) {
                stringResource(R.string.budget_year_over_budget_this_year_short, over)
            } else {
                stringResource(R.string.budget_year_over_budget_this_year, over, spent, figures.yearBudget.wholeMoney(currency))
            }
            text to over
        }
        figures.hasMargin -> yearLeft.wholeMoney(currency).let {
            stringResource(R.string.budget_year_until_december_with_margin, it) to it
        }
        else -> stringResource(R.string.budget_year_spent_of_this_year, spent, figures.yearBudget.wholeMoney(currency)) to spent
    }
}

/** How the year compares with the plan, as a short pill: the pace with a margin, the budgets so far without one. */
@Composable
fun figurePill(figures: CategoryFigures, currency: String, isLong: Boolean = false): FigurePill? {
    val belowPlan = figures.belowPlan
    if (figures.hasMargin) {
        belowPlan ?: return null
        val amount = belowPlan.abs().wholeMoney(currency)
        return when (planGap(belowPlan)) {
            PlanGap.BELOW -> FigurePill(
                stringResource(if (isLong) R.string.budget_year_detail_below_plan else R.string.budget_year_pill_below, amount),
                Icons.Filled.CheckCircle,
                isAbove = false,
            )
            PlanGap.ABOVE -> FigurePill(
                stringResource(if (isLong) R.string.budget_year_detail_above_plan else R.string.budget_year_pill_above, amount),
                Icons.Filled.Speed,
                isAbove = true,
            )
            PlanGap.ON_PLAN -> FigurePill(stringResource(R.string.budget_year_pill_on_plan), null, isAbove = false)
        }
    }
    val gap = figures.budgetGap ?: return null
    val amount = gap.abs().wholeMoney(currency)
    return when (planGap(gap)) {
        PlanGap.BELOW -> FigurePill(stringResource(R.string.budget_year_pill_below_budget, amount), Icons.Filled.CheckCircle, isAbove = false)
        PlanGap.ABOVE -> FigurePill(stringResource(R.string.budget_year_pill_above_budget, amount), Icons.Filled.Speed, isAbove = true)
        PlanGap.ON_PLAN -> FigurePill(stringResource(R.string.budget_year_pill_on_budget), null, isAbove = false)
    }
}

/** The status of a category without a yearly margin: under plan, on plan, a percentage over, or no budget. */
@Composable
fun statusChipText(status: SpendStatus, planned: BigDecimal, spent: BigDecimal): Pair<String, SpendStatus>? = when (status) {
    SpendStatus.NONE -> null
    SpendStatus.UNDER -> stringResource(R.string.budget_year_status_chip_under) to status
    SpendStatus.ON_PLAN -> stringResource(R.string.budget_year_status_chip_on_plan) to status
    SpendStatus.OVER, SpendStatus.WAY_OVER -> (
        overPlanPercent(planned, spent)?.let { stringResource(R.string.budget_year_status_chip_over, it) }
            ?: stringResource(R.string.budget_year_status_chip_no_plan)
        ) to status
}

@Composable
fun marginNoteText(note: MarginNote?, categoryNames: Map<Int, String>, currency: String): String? = when (note) {
    null -> null
    is MarginNote.Sends -> {
        val names = note.destinationIds.map { categoryName(categoryNames, it) }
        if (note.percent != null) {
            stringResource(R.string.budget_year_note_sends, note.percent, names.first())
        } else {
            stringResource(R.string.budget_year_note_sends_many, joinWithAnd(names))
        }
    }
    is MarginNote.Receives -> stringResource(
        R.string.budget_year_note_receives,
        joinWithAnd(note.sourceIds.map { categoryName(categoryNames, it) }),
    )
    MarginNote.SurplusLeaves -> stringResource(R.string.budget_year_note_leaves)
    is MarginNote.PerMonth -> stringResource(R.string.budget_year_per_month, note.amount.wholeMoney(currency))
}

/**
 * A favourite category as a full-width card in the look of the goal tiles: this month's figure first, a line with
 * what is left of the year or how far it went over, and this month's pace when there is one. The darker tint fills from the left with the share spent.
 */
@Composable
fun FavoriteCategoryCard(
    item: YearCategoryItem,
    figures: CategoryFigures,
    year: Int,
    currency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = item.category
    val colors = goalColors(category.colorGradient)
    val secondary = colors.content.copy(alpha = GOAL_SECONDARY_ALPHA)
    val headline = categoryHeadline(figures, year, currency)
    val month = figures.month
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.container)
            .goalFillFromStart(headline.fill, colors.fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoalIconCircle(iconKey = category.iconKey, colors = colors, size = 40.dp, iconSize = 22.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = category.name,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = colors.content,
                modifier = Modifier.weight(1f),
            )
        }
        val amount = @Composable { modifier: Modifier ->
            Text(
                text = headline.amount,
                fontSize = 40.sp,
                lineHeight = 46.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                color = colors.content,
                modifier = modifier,
            )
        }
        val caption = @Composable { modifier: Modifier ->
            Text(text = headline.caption, fontSize = 16.sp, lineHeight = 20.sp, color = secondary, modifier = modifier)
        }
        // With large text the caption beside the amount would wrap into a narrow column, so it goes underneath.
        if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
            amount(Modifier.padding(top = 14.dp, end = 8.dp))
            caption(Modifier.padding(end = 8.dp))
        } else {
            Row(modifier = Modifier.padding(top = 14.dp, end = 8.dp)) {
                amount(Modifier.alignByBaseline())
                Spacer(modifier = Modifier.width(8.dp))
                caption(Modifier.alignByBaseline().weight(1f, fill = false))
            }
        }
        // When the year leads, what explains its figure; under this month's figure the pill below says the year.
        if (month == null) {
            headline.detail?.let {
                Text(
                    text = withBold(it, headline.detailEmphasis),
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    color = secondary,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
        // When the year already leads, its line would repeat the big figure.
        if (month != null) yearPill(figures, year, currency)?.let {
            Text(
                text = it.text,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = secondary,
                modifier = Modifier.padding(top = 4.dp, end = 8.dp),
            )
        }
        // Last, and only when there is a pace: without it the card is shorter.
        monthPaceBadge(month)?.let { Box(modifier = Modifier.padding(top = 14.dp)) { it() } }
    }
}

/** What is left of the year of what it has (budgets, plus the margin when there is one), or how far it went over. */
@Composable
fun yearPill(figures: CategoryFigures, year: Int, currency: String): FigurePill? {
    val left = figures.yearRemaining ?: return null
    val total = figures.plannedYear.wholeMoney(currency)
    if (figures.isSoFar) {
        return if (left.signum() < 0) {
            FigurePill(stringResource(R.string.budget_year_pill_so_far_over, left.abs().wholeMoney(currency), total), null, isAbove = true)
        } else {
            FigurePill(stringResource(R.string.budget_year_pill_so_far_left, left.wholeMoney(currency), total), null, isAbove = false)
        }
    }
    return if (left.signum() < 0) {
        FigurePill(stringResource(R.string.budget_year_pill_year_over, left.abs().wholeMoney(currency), total, year), null, isAbove = true)
    } else {
        FigurePill(stringResource(R.string.budget_year_pill_year_left, left.wholeMoney(currency), total, year), null, isAbove = false)
    }
}

/** This month's pace as a short badge on its own tonal background, readable on any tile; null when there is none. */
@Composable
private fun monthPaceBadge(month: CategoryMonth?): (@Composable () -> Unit)? {
    val today = remember { java.util.Calendar.getInstance() }
    // Around the turn of a month the server may still be on the previous one: the phone's day would not fit it.
    if (month == null || today.get(java.util.Calendar.MONTH) + 1 != month.month) return null
    val pace = month.pace(today.get(java.util.Calendar.DAY_OF_MONTH), today.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
        ?: return null
    return {
        when (pace) {
            MonthPace.ON_TRACK -> FigureBadge(stringResource(R.string.budget_year_pace_on_track), Icons.Filled.CheckCircle, belowPlanTone())
            MonthPace.FAST -> FigureBadge(stringResource(R.string.budget_year_pace_fast), Icons.Filled.Speed, abovePlanTone())
        }
    }
}

/** The goal fill turned sideways: the darker tint covers the start of the card, as far as [progress] goes. */
private fun Modifier.goalFillFromStart(progress: Float, color: androidx.compose.ui.graphics.Color): Modifier = drawBehind {
    val width = size.width * progress.coerceIn(0f, 1f)
    if (width > 0f) {
        val left = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - width else 0f
        drawRect(color = color, topLeft = androidx.compose.ui.geometry.Offset(left, 0f), size = androidx.compose.ui.geometry.Size(width, size.height))
    }
}

/** [text] with [bold], where it appears in it, set in bold. */
fun withBold(text: String, bold: String?): AnnotatedString = buildAnnotatedString {
    append(text)
    val start = if (bold.isNullOrEmpty()) -1 else text.indexOf(bold)
    if (start >= 0) addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, start + bold!!.length)
}

/** A [FigurePill] on a category's tint: a neutral, nearly white pill with a dark icon, so it reads on every colour. */
@Composable
fun FigureGoalPill(pill: FigurePill, colors: GoalColors, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            // Rounded rather than a capsule, so a long amount that wraps in a narrow tile still looks right.
            .background(colors.iconBackground, RoundedCornerShape(16.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        pill.icon?.let {
            Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
        }
        Text(
            text = pill.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Light background and text colour of a badge or chip. */
data class StatusTone(val container: Color, val content: Color)

/** Below plan: the theme's light green. */
@Composable
fun belowPlanTone() = StatusTone(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)

/** Above plan: a light amber, with darker amber text in the light theme. */
@Composable
fun abovePlanTone(): StatusTone {
    val amber = AnnualColors.warning
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return StatusTone(
        container = lerp(MaterialTheme.colorScheme.surfaceContainerLow, amber, if (isDark) 0.3f else 0.16f),
        content = if (isDark) amber else lerp(amber, Color.Black, 0.3f),
    )
}

/** On plan: grey-blue. */
@Composable
fun onPlanTone() = StatusTone(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)

/** A count on the screen background: a light green badge with a check, or a light amber one with a gauge. */
@Composable
fun FigureBadge(text: String, icon: ImageVector?, tone: StatusTone, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(tone.container)
            .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = tone.content, modifier = Modifier.size(16.dp)) }
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = tone.content, maxLines = 1)
    }
}

/** A category's icon on a filled circle of its colour, for list rows. */
@Composable
fun CategoryIconCircle(colorGradient: String?, iconKey: String?, modifier: Modifier = Modifier) {
    val accent = goalColors(colorGradient).accent
    // White reads on most category colours; very light ones, such as yellow, get a dark icon.
    val tint = if (accent.luminance() > 0.5f) Color.Black.copy(alpha = 0.8f) else Color.White
    Box(
        modifier = modifier
            .size(40.dp)
            .background(accent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(goalIconForKey(iconKey), contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** A thin bar in the category's colour; amber and full once the year is overspent. */
@Composable
fun CategoryProgressBar(progress: Float, colorGradient: String?, isOver: Boolean, modifier: Modifier = Modifier) {
    val color = if (isOver) AnnualColors.warning else goalColors(colorGradient).accent
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(if (isOver) 1f else progress.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/** Status pill on the list rows of categories without a yearly margin. */
@Composable
fun StatusChip(text: String, status: SpendStatus) {
    val tone = when (status) {
        SpendStatus.UNDER -> belowPlanTone()
        SpendStatus.OVER, SpendStatus.WAY_OVER -> abovePlanTone()
        else -> onPlanTone()
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = tone.content,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(tone.container)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** Per-month pace under the header of a category with a yearly margin. */
@Composable
fun perMonthLine(figures: CategoryFigures, currency: String): String? {
    val perMonth = figures.perMonth ?: return null
    return pluralStringResource(
        R.plurals.budget_year_detail_per_month,
        figures.monthsLeft,
        perMonth.wholeMoney(currency),
        figures.monthsLeft,
    )
}
