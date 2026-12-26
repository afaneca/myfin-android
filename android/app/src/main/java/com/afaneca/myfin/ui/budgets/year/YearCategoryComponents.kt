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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.CategoryFigures
import com.afaneca.myfin.domain.model.MarginNote
import com.afaneca.myfin.domain.model.PlanGap
import com.afaneca.myfin.domain.model.SpendStatus
import com.afaneca.myfin.domain.model.YearPhase
import com.afaneca.myfin.domain.model.overPlanPercent
import com.afaneca.myfin.domain.model.planGap
import com.afaneca.myfin.ui.common.goalIconForKey
import com.afaneca.myfin.ui.goals.GOAL_SECONDARY_ALPHA
import com.afaneca.myfin.ui.goals.GoalColors
import com.afaneca.myfin.ui.goals.GoalIconCircle
import com.afaneca.myfin.ui.goals.GoalPill
import com.afaneca.myfin.ui.goals.goalColors
import com.afaneca.myfin.ui.goals.goalFill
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
)

@Composable
fun categoryHeadline(figures: CategoryFigures, year: Int, currency: String, isHeader: Boolean = false): CategoryHeadline {
    val month = figures.month
    val time = figures.time
    fun pick(tile: Int, header: Int) = if (isHeader) header else tile
    if (month != null) {
        val isOver = month.left.signum() < 0
        val untilDecember = figures.untilDecember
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
            detail = when {
                isHeader -> stringResource(
                    R.string.budget_year_spent_of,
                    month.spent.wholeMoney(currency),
                    month.planned.wholeMoney(currency),
                )
                untilDecember == null -> stringResource(
                    R.string.budget_year_spent_of_this_year,
                    figures.spentYear.wholeMoney(currency),
                    figures.plannedYear.wholeMoney(currency),
                )
                else -> untilDecemberText(untilDecember, currency)
            },
            pill = figurePill(figures, currency),
            fill = month.spentShare,
            isOver = isOver,
        )
    }
    val untilDecember = figures.untilDecember
    if (untilDecember == null) {
        return CategoryHeadline(
            amount = figures.spentYear.wholeMoney(currency),
            caption = stringResource(pick(R.string.budget_year_spent_in, R.string.budget_year_detail_spent_in), year),
            detail = stringResource(R.string.budget_year_of_budgeted, figures.plannedYear.wholeMoney(currency)),
            pill = figurePill(figures, currency),
            fill = figures.yearSpentShare,
            isOver = false,
        )
    }
    val isOver = untilDecember.signum() < 0
    val caption = when (time.phase) {
        YearPhase.RUNNING -> stringResource(
            if (isOver) {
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
            figures.plannedYear.wholeMoney(currency),
        )
        YearPhase.NOT_STARTED -> figures.perMonth?.let { stringResource(R.string.budget_year_per_month, it.wholeMoney(currency)) }
    }
    return CategoryHeadline(
        amount = untilDecember.abs().wholeMoney(currency),
        caption = caption,
        detail = detail,
        pill = figurePill(figures, currency),
        fill = if (time.phase == YearPhase.NOT_STARTED) 0f else figures.yearSpentShare,
        isOver = isOver,
    )
}

@Composable
fun untilDecemberText(untilDecember: BigDecimal, currency: String): String = if (untilDecember.signum() < 0) {
    stringResource(R.string.budget_year_over_for_year, untilDecember.abs().wholeMoney(currency))
} else {
    stringResource(R.string.budget_year_until_december_with_margin, untilDecember.wholeMoney(currency))
}

/** How spending compares with the plan, as a short pill: in money with a margin, as a status without one. */
@Composable
fun figurePill(figures: CategoryFigures, currency: String, isLong: Boolean = false): FigurePill? {
    val belowPlan = figures.belowPlan
    if (figures.hasMargin) {
        belowPlan ?: return null
        val amount = belowPlan.abs().wholeMoney(currency)
        return when (planGap(belowPlan)) {
            PlanGap.BELOW -> FigurePill(
                stringResource(if (isLong) R.string.budget_year_detail_below_plan else R.string.budget_year_pill_below, amount),
                Icons.Filled.Check,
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
    return statusChipText(figures.status, figures.plannedYear, figures.spentYear)?.let { (text, status) ->
        val isAbove = status == SpendStatus.OVER || status == SpendStatus.WAY_OVER
        FigurePill(
            text = text,
            icon = when (status) {
                SpendStatus.UNDER -> Icons.Filled.Check
                SpendStatus.OVER, SpendStatus.WAY_OVER -> Icons.Filled.Speed
                else -> null
            },
            isAbove = isAbove,
        )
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

/** The tinted tile of a favourite category, in the look of the goal tiles. */
@Composable
fun CategoryTile(
    name: String,
    colorGradient: String?,
    iconKey: String?,
    headline: CategoryHeadline,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = goalColors(colorGradient)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(colors.container)
            .goalFill(headline.fill, colors.fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .heightIn(min = 168.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            GoalIconCircle(iconKey = iconKey, colors = colors, size = 40.dp, iconSize = 22.dp)
            Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = name,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.content,
                )
                Text(
                    text = headline.amount,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    text = headline.caption,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = colors.content.copy(alpha = GOAL_SECONDARY_ALPHA),
                )
                headline.detail?.let {
                    Text(
                        text = it,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = colors.content.copy(alpha = GOAL_SECONDARY_ALPHA),
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                // Below the text, where a two-column tile has room for it.
                headline.pill?.let { FigureGoalPill(it, colors, modifier = Modifier.padding(top = 10.dp)) }
            }
        }
    }
}

/** A [FigurePill] on a category's tint, on the same neutral surface as the goal pills. */
@Composable
fun FigureGoalPill(pill: FigurePill, colors: GoalColors, modifier: Modifier = Modifier) {
    GoalPill(text = pill.text, colors = colors, icon = pill.icon, modifier = modifier)
}

/** A [FigurePill] on the screen background: a white badge with a green check or an amber gauge. */
@Composable
fun FigureBadge(text: String, icon: ImageVector?, iconTint: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        icon?.let { Icon(it, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp)) }
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun FigureBadge(pill: FigurePill, modifier: Modifier = Modifier) {
    FigureBadge(
        text = pill.text,
        icon = pill.icon,
        iconTint = if (pill.isAbove) AnnualColors.warning else AnnualColors.success,
        modifier = modifier,
    )
}

/** A category's icon on a soft circle of its colour, for list rows. */
@Composable
fun CategoryIconCircle(colorGradient: String?, iconKey: String?, modifier: Modifier = Modifier) {
    val colors = goalColors(colorGradient)
    Box(
        modifier = modifier
            .size(40.dp)
            .background(colors.container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(goalIconForKey(iconKey), contentDescription = null, tint = colors.content, modifier = Modifier.size(22.dp))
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
    val color = when (status) {
        SpendStatus.UNDER -> AnnualColors.success
        SpendStatus.OVER, SpendStatus.WAY_OVER -> AnnualColors.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    AnnualChip(label = text, color = color)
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

/** Space between the two favourite tiles of a row. */
val TileGap = 12.dp

@Composable
fun TileSpacer() = Spacer(modifier = Modifier.width(TileGap))
