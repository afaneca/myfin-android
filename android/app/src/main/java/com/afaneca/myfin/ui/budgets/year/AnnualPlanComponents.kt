package com.afaneca.myfin.ui.budgets.year

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AnnualAlert
import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.CategoryAmount
import com.afaneca.myfin.domain.model.LeftBudgetMonth
import com.afaneca.myfin.domain.model.SpendStatus
import com.afaneca.myfin.domain.model.WAY_OVER_PERCENTAGE
import com.afaneca.myfin.domain.model.YearSummaryMonth
import com.afaneca.myfin.domain.model.monthsLeft
import com.afaneca.myfin.domain.model.perMonth
import com.afaneca.myfin.domain.model.plannedYear
import com.afaneca.myfin.domain.model.remainingForYear
import com.afaneca.myfin.domain.model.spendStatus
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.appLocale
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DateFormatSymbols
import java.text.NumberFormat
import java.util.Currency
import kotlin.math.roundToInt

/*region Colors and formatting*/

/** Status palette shared by the yearly views: success, on plan, warning and error. */
object AnnualColors {
    val success: Color
        @Composable get() = MaterialTheme.colorScheme.tertiary

    val info: Color
        @Composable get() = MaterialTheme.colorScheme.primary

    val warning: Color
        @Composable get() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
            Color(0xFFFFB74D)
        } else {
            Color(0xFFC77700)
        }

    val error: Color
        @Composable get() = MaterialTheme.colorScheme.error

    val muted: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
}

@Composable
fun statusColor(status: SpendStatus): Color = when (status) {
    SpendStatus.UNDER -> AnnualColors.success
    SpendStatus.ON_PLAN -> AnnualColors.info
    SpendStatus.OVER -> AnnualColors.warning
    SpendStatus.WAY_OVER -> AnnualColors.error
    SpendStatus.NONE -> AnnualColors.muted
}

@Composable
fun paceColor(pace: AnnualPlanPace): Color = when (pace) {
    AnnualPlanPace.GREEN -> AnnualColors.success
    AnnualPlanPace.AMBER -> AnnualColors.warning
    AnnualPlanPace.RED -> AnnualColors.error
    AnnualPlanPace.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun alertColor(alert: AnnualAlert): Color =
    if (alert == AnnualAlert.FAST) AnnualColors.warning else AnnualColors.error

@Composable
fun BigDecimal.money(currency: String): String =
    formatLocalizedCurrency(currency, SigningBehaviour.NEGATIVE_ONLY)

/** Whole-unit amounts in the user's currency, for the tight month cells. */
@Composable
fun BigDecimal.wholeMoney(currency: String, signed: Boolean = false): String {
    val locale = appLocale()
    val format = remember(currency, locale) {
        NumberFormat.getCurrencyInstance(locale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
            this.currency = runCatching { Currency.getInstance(currency) }
                .getOrDefault(Currency.getInstance("EUR"))
        }
    }
    val rounded = setScale(0, RoundingMode.HALF_UP)
    val text = format.format(rounded.abs())
    return when {
        rounded.signum() < 0 -> "−$text"
        signed && rounded.signum() > 0 -> "+$text"
        else -> text
    }
}

@Composable
fun monthShortName(month: Int): String =
    DateFormatSymbols(appLocale()).shortMonths.getOrNull(month - 1)
        ?.trimEnd('.')
        ?.replaceFirstChar { it.titlecase(appLocale()) }
        ?: month.toString()

@Composable
fun monthFullName(month: Int): String =
    DateFormatSymbols(appLocale()).months.getOrNull(month - 1)
        ?.replaceFirstChar { it.titlecase(appLocale()) }
        ?: month.toString()

@Composable
fun categoryName(names: Map<Int, String>, id: Int): String =
    names[id] ?: stringResource(R.string.annual_unknown_category)

@Composable
fun spendStatusText(planned: BigDecimal, actual: BigDecimal, currency: String): String {
    val difference = actual - planned
    return when (spendStatus(planned, actual)) {
        SpendStatus.NONE -> stringResource(R.string.budget_year_status_none)
        SpendStatus.ON_PLAN -> stringResource(R.string.budget_year_status_on_plan)
        SpendStatus.UNDER -> stringResource(R.string.budget_year_status_under, difference.negate().money(currency))
        else -> if (planned.signum() > 0) {
            stringResource(
                R.string.budget_year_status_over,
                difference.money(currency),
                difference.multiply(BigDecimal(100)).divide(planned, 0, RoundingMode.HALF_UP).toInt(),
            )
        } else {
            stringResource(R.string.budget_year_status_over_without_plan, difference.money(currency))
        }
    }
}
/*endregion*/

/*region Small building blocks*/

/** A detail shown in a dialog: one value per line and an optional note, used instead of hover tooltips. */
data class DetailContent(
    val title: String,
    val rows: List<DetailRow> = emptyList(),
    val note: String? = null,
)

data class DetailRow(val label: String, val value: String, val isStrong: Boolean = false)

@Composable
fun DetailDialog(content: DetailContent, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(content.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                content.rows.forEach { row -> ValueRow(row.label, row.value, isStrong = row.isStrong) }
                content.note?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.annual_close)) }
        },
    )
}

/** One label and value per line, with the value aligned to the end. */
@Composable
fun ValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    isStrong: Boolean = false,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isStrong) FontWeight.Bold else FontWeight.Normal,
        )
        Spacer(modifier = Modifier.width(LocalSpacing.current.medium))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isStrong) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
        )
    }
}

@Composable
fun AnnualChip(label: String, color: Color, modifier: Modifier = Modifier, showIcon: Boolean = false) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        contentColor = color,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showIcon) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun PaceChip(pace: AnnualPlanPace, modifier: Modifier = Modifier) {
    val label = when (pace) {
        AnnualPlanPace.GREEN -> R.string.budget_year_plan_pace_green
        AnnualPlanPace.AMBER -> R.string.budget_year_plan_pace_amber
        AnnualPlanPace.RED -> R.string.budget_year_plan_pace_red
        AnnualPlanPace.NONE -> return
    }
    AnnualChip(label = stringResource(label), color = paceColor(pace), modifier = modifier)
}

@Composable
fun alertLabel(alert: AnnualAlert): String = stringResource(
    when (alert) {
        AnnualAlert.EXCEEDED -> R.string.annual_alert_exceeded
        AnnualAlert.NO_SLACK -> R.string.annual_alert_no_slack
        AnnualAlert.FAST -> R.string.annual_alert_fast
    },
)

@Composable
fun alertHint(alert: AnnualAlert): String = stringResource(
    when (alert) {
        AnnualAlert.EXCEEDED -> R.string.annual_alert_hint_exceeded
        AnnualAlert.NO_SLACK -> R.string.annual_alert_hint_no_slack
        AnnualAlert.FAST -> R.string.annual_alert_hint_fast
    },
)

/** Compact badge on budget rows when a category went over its year, or is about to. */
@Composable
fun AnnualAlertBadge(alert: AnnualAlert, modifier: Modifier = Modifier) {
    AnnualChip(label = alertLabel(alert), color = alertColor(alert), modifier = modifier, showIcon = true)
}

/** Spent against planned; a marker shows where the plan ends when spending passed it. */
@Composable
fun SpendProgressBar(planned: BigDecimal, actual: BigDecimal, height: Int, modifier: Modifier = Modifier) {
    val status = spendStatus(planned, actual)
    val max = planned.max(actual).max(BigDecimal("0.01"))
    val actualShare = actual.divide(max, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    val plannedShare = planned.divide(max, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    val markerColor = MaterialTheme.colorScheme.onSurface
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(actualShare)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(statusColor(status)),
        )
        if (planned.signum() > 0 && actual > planned) {
            Box(
                modifier = Modifier
                    .offset(x = maxWidth * plannedShare - 1.dp)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(markerColor),
            )
        }
    }
}

/** Compact strip: one cell per month, colored by how that month went. */
@Composable
fun MonthStrip(months: List<YearSummaryMonth>, lastMonthToDate: Int, modifier: Modifier = Modifier) {
    val neutral = MaterialTheme.colorScheme.onSurface
    val divider = MaterialTheme.colorScheme.outlineVariant
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        months.forEach { month ->
            val isFuture = month.month > lastMonthToDate
            val status = spendStatus(month.planned, month.actual)
            val background = when {
                !month.hasBudget -> Color.Transparent
                isFuture -> neutral.copy(alpha = 0.06f)
                status == SpendStatus.NONE -> neutral.copy(alpha = 0.12f)
                else -> statusColor(status).copy(alpha = 0.65f)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(background)
                    .then(
                        if (month.hasBudget) Modifier
                        else Modifier.border(1.dp, divider, RoundedCornerShape(3.dp)),
                    ),
            )
        }
    }
}

/** Per month, the plan as an outline and the spending as a filled bar. */
@Composable
fun MonthBars(
    months: List<YearSummaryMonth>,
    lastMonthToDate: Int,
    currency: String,
    modifier: Modifier = Modifier,
) {
    val chartHeight = 88.dp
    val max = months.fold(BigDecimal("0.01")) { acc, month -> acc.max(month.planned).max(month.actual) }
    val outline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val axis = MaterialTheme.colorScheme.outlineVariant
    var detail by remember { mutableStateOf<DetailContent?>(null) }
    val budgetLabel = stringResource(R.string.budget_year_month_budget)
    val spentLabel = stringResource(R.string.budget_year_month_spent)
    val noBudgetNote = stringResource(R.string.budget_year_month_no_budget_note)
    val names = months.map { monthFullName(it.month) }
    val shortNames = months.map { monthShortName(it.month) }
    val plannedTexts = months.map { it.planned.money(currency) }
    val actualTexts = months.map { it.actual.money(currency) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        months.forEachIndexed { index, month ->
            val isFuture = month.month > lastMonthToDate
            val status = spendStatus(month.planned, month.actual)
            val plannedHeight = chartHeight * month.planned.divide(max, 4, RoundingMode.HALF_UP).toFloat()
            val actualHeight = (chartHeight * month.actual.divide(max, 4, RoundingMode.HALF_UP).toFloat())
                .coerceAtLeast(2.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(role = Role.Button) {
                        detail = DetailContent(
                            title = names[index],
                            rows = buildList {
                                if (month.hasBudget) add(DetailRow(budgetLabel, plannedTexts[index]))
                                add(DetailRow(spentLabel, actualTexts[index]))
                            },
                            note = if (month.hasBudget) null else noBudgetNote,
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (month.hasBudget && month.planned.signum() > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(plannedHeight)
                                .border(1.dp, outline, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)),
                        )
                    }
                    if (month.actual.signum() > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(actualHeight)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                .background(
                                    (if (month.hasBudget) statusColor(status) else AnnualColors.muted)
                                        .copy(alpha = if (isFuture) 0.4f else 1f),
                                ),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(axis),
                )
                Text(
                    text = shortNames[index].take(1),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (month.month == lastMonthToDate) FontWeight.Bold else FontWeight.Normal,
                    color = if (month.month == lastMonthToDate) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
    detail?.let { DetailDialog(it) { detail = null } }
}

/** The five status colors and the dashed cell of months without a budget. */
@Composable
fun SpendLegend(modifier: Modifier = Modifier) {
    val items = listOf(
        SpendStatus.UNDER to stringResource(R.string.budget_year_legend_under),
        SpendStatus.ON_PLAN to stringResource(R.string.budget_year_legend_on_plan),
        SpendStatus.OVER to stringResource(R.string.budget_year_legend_over),
        SpendStatus.WAY_OVER to stringResource(R.string.budget_year_legend_way_over, WAY_OVER_PERCENTAGE),
    )
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.medium),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEach { (status, label) ->
            LegendItem(label = label) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(statusColor(status)),
                )
            }
        }
        LegendItem(label = stringResource(R.string.budget_year_legend_no_budget)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun LegendItem(label: String, swatch: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        swatch()
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
/*endregion*/

/*region Yearly plan blocks*/

enum class MonthTone { GOOD, BAD, EVEN, CURRENT, FUTURE, NONE }

/** One month in a month strip: its value, an optional caption, and the details shown when it is tapped. */
data class MonthTileModel(
    val month: Int,
    val label: String,
    val value: String,
    val caption: String?,
    val tone: MonthTone,
    /** Signed amount drawn as a small bar above or below the axis; null draws no bar. */
    val amount: BigDecimal?,
    val detail: DetailContent,
)

private val MonthTileWidth = 68.dp
private val MonthTileGap = 8.dp
private val MonthTileShape = RoundedCornerShape(18.dp)

@Composable
private fun monthTiles(
    plan: AnnualPlanCategory,
    currentMonth: Int,
    categoryNames: Map<Int, String>,
    currency: String,
): List<MonthTileModel> = plan.months.map { month ->
    val label = monthShortName(month.month)
    val fullName = monthFullName(month.month)
    val result = month.planned - month.actual
    when {
        month.month == currentMonth -> MonthTileModel(
            month = month.month,
            label = label,
            value = result.wholeMoney(currency),
            caption = if (result.signum() < 0) null else stringResource(R.string.budget_year_plan_months_to_spend),
            tone = if (result.signum() < 0) MonthTone.BAD else MonthTone.CURRENT,
            amount = result,
            detail = DetailContent(
                title = stringResource(R.string.budget_year_month_current, fullName),
                rows = listOf(
                    DetailRow(stringResource(R.string.budget_year_month_budget), month.planned.money(currency)),
                    DetailRow(stringResource(R.string.budget_year_month_spent_so_far), month.actual.money(currency)),
                    DetailRow(
                        stringResource(
                            if (result.signum() < 0) R.string.budget_year_month_overspent
                            else R.string.budget_year_month_to_spend,
                        ),
                        result.abs().money(currency),
                        isStrong = true,
                    ),
                ),
            ),
        )

        !month.isClosed -> {
            val prefix = if (month.isEstimate) "≈ " else ""
            MonthTileModel(
                month = month.month,
                label = label,
                value = prefix + month.planned.wholeMoney(currency),
                caption = null,
                tone = MonthTone.FUTURE,
                amount = null,
                detail = DetailContent(
                    title = fullName,
                    rows = listOf(
                        DetailRow(
                            stringResource(R.string.budget_year_month_budget),
                            prefix + month.planned.money(currency),
                        ),
                    ),
                    note = if (month.isEstimate) stringResource(R.string.budget_year_month_estimate_note) else null,
                ),
            )
        }

        !month.hasBudget -> MonthTileModel(
            month = month.month,
            label = label,
            value = "—",
            caption = null,
            tone = MonthTone.NONE,
            amount = null,
            detail = DetailContent(
                title = fullName,
                note = stringResource(R.string.budget_year_month_no_budget_note),
            ),
        )

        else -> MonthTileModel(
            month = month.month,
            label = label,
            value = result.wholeMoney(currency, signed = true),
            caption = listOfNotNull(
                month.routedOut.takeIf { it.signum() > 0 }?.let { "↗ ${it.wholeMoney(currency)}" },
                month.received.takeIf { it.signum() > 0 }?.let { "↙ ${it.wholeMoney(currency)}" },
            ).joinToString(" ").ifBlank { null },
            tone = when {
                result.signum() > 0 -> MonthTone.GOOD
                result.signum() < 0 -> MonthTone.BAD
                else -> MonthTone.EVEN
            },
            amount = result,
            detail = DetailContent(
                title = fullName,
                rows = buildList {
                    add(DetailRow(stringResource(R.string.budget_year_month_budget), month.planned.money(currency)))
                    add(DetailRow(stringResource(R.string.budget_year_month_spent), month.actual.money(currency)))
                    add(
                        DetailRow(
                            stringResource(
                                if (result.signum() < 0) R.string.budget_year_month_overspent
                                else R.string.budget_year_month_left_over,
                            ),
                            result.abs().money(currency),
                            isStrong = true,
                        ),
                    )
                    month.routedTo.filter { it.amount.signum() > 0 }.forEach {
                        add(
                            DetailRow(
                                "↗ " + stringResource(R.string.annual_sent_to, categoryName(categoryNames, it.categoryId)),
                                it.amount.money(currency),
                            ),
                        )
                    }
                    month.receivedFrom.filter { it.amount.signum() > 0 }.forEach {
                        add(
                            DetailRow(
                                "↙ " + stringResource(
                                    R.string.annual_received_from,
                                    categoryName(categoryNames, it.categoryId),
                                ),
                                it.amount.money(currency),
                            ),
                        )
                    }
                },
            ),
        )
    }
}

/**
 * Months as tiles in a row that scrolls sideways, opened on [focusIndex] (kept at the end of the visible area so
 * the months before it show). [edgePadding] lets the row run to the edges of its card while lining up with it.
 */
@Composable
fun MonthStripScroller(
    tiles: List<MonthTileModel>,
    focusIndex: Int,
    modifier: Modifier = Modifier,
    edgePadding: Dp = 0.dp,
    onTileClick: (MonthTileModel) -> Unit,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    var viewportWidth by remember { mutableIntStateOf(0) }
    val maxAmount = tiles.mapNotNull { it.amount?.abs() }.fold(BigDecimal("0.01")) { acc, value -> acc.max(value) }
    LaunchedEffect(focusIndex, viewportWidth, tiles.size) {
        if (viewportWidth == 0 || focusIndex !in tiles.indices) return@LaunchedEffect
        val target = with(density) {
            edgePadding.toPx() + (focusIndex + 1) * MonthTileWidth.toPx() + focusIndex * MonthTileGap.toPx() +
                edgePadding.toPx() - viewportWidth
        }
        scrollState.scrollTo(target.roundToInt().coerceIn(0, scrollState.maxValue))
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { viewportWidth = it.width }
            .horizontalScroll(scrollState)
            .padding(horizontal = edgePadding),
        horizontalArrangement = Arrangement.spacedBy(MonthTileGap),
    ) {
        tiles.forEach { tile -> MonthTile(tile = tile, maxAmount = maxAmount, onClick = { onTileClick(tile) }) }
    }
}

@Composable
private fun MonthTile(tile: MonthTileModel, maxAmount: BigDecimal, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val content = when (tile.tone) {
        MonthTone.GOOD -> AnnualColors.success
        MonthTone.BAD -> AnnualColors.error
        MonthTone.EVEN -> AnnualColors.info
        MonthTone.CURRENT -> colors.primary
        MonthTone.FUTURE -> colors.onSurfaceVariant
        MonthTone.NONE -> colors.onSurfaceVariant.copy(alpha = 0.6f)
    }
    val background = when (tile.tone) {
        MonthTone.GOOD, MonthTone.BAD, MonthTone.EVEN -> content.copy(alpha = 0.10f)
        MonthTone.CURRENT -> colors.primary.copy(alpha = 0.12f)
        MonthTone.FUTURE -> colors.onSurface.copy(alpha = 0.05f)
        MonthTone.NONE -> Color.Transparent
    }
    val border = when (tile.tone) {
        MonthTone.CURRENT -> BorderStroke(1.5.dp, colors.primary)
        MonthTone.NONE -> BorderStroke(1.dp, colors.outlineVariant)
        else -> null
    }
    val axis = colors.outlineVariant
    val share = tile.amount?.abs()?.divide(maxAmount, 4, RoundingMode.HALF_UP)?.toFloat()?.coerceIn(0f, 1f)
    val isPositive = (tile.amount?.signum() ?: 0) >= 0
    Column(
        modifier = Modifier
            .width(MonthTileWidth)
            .height(116.dp)
            .clip(MonthTileShape)
            .background(background)
            .then(if (border != null) Modifier.border(border, MonthTileShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = tile.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (tile.tone == MonthTone.CURRENT) FontWeight.Bold else FontWeight.Medium,
            color = if (tile.tone == MonthTone.CURRENT) colors.onSurface else colors.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(36.dp)
                .drawBehind {
                    val middle = size.height / 2
                    drawRect(color = axis, topLeft = Offset(-size.width / 2, middle), size = Size(size.width * 2, 1.dp.toPx()))
                    if (share != null) {
                        val barHeight = (middle * share).coerceAtLeast(2.dp.toPx())
                        drawRoundRect(
                            color = content,
                            topLeft = Offset(0f, if (isPositive) middle - barHeight else middle),
                            size = Size(size.width, barHeight),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                        )
                    }
                },
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = tile.value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (tile.tone == MonthTone.FUTURE) FontWeight.Normal else FontWeight.Bold,
                color = content,
                maxLines = 1,
                softWrap = false,
            )
            tile.caption?.let {
                Text(
                    text = it,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    color = content.copy(alpha = 0.85f),
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** What each closed month left or overspent, what is left this month, and the budgets to come, as a month strip. */
@Composable
fun MonthResults(
    plan: AnnualPlanCategory,
    currentMonth: Int,
    categoryNames: Map<Int, String>,
    currency: String,
    modifier: Modifier = Modifier,
    edgePadding: Dp = 0.dp,
) {
    val tiles = monthTiles(plan, currentMonth, categoryNames, currency)
    var detail by remember { mutableStateOf<DetailContent?>(null) }
    val focusIndex = tiles.indexOfFirst { it.month == currentMonth }.takeIf { it >= 0 }
        ?: tiles.indexOfLast { it.tone != MonthTone.FUTURE }.coerceAtLeast(0)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.budget_year_plan_months_title),
            modifier = Modifier.padding(horizontal = edgePadding),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MonthStripScroller(tiles = tiles, focusIndex = focusIndex, edgePadding = edgePadding) { detail = it.detail }
    }
    detail?.let { DetailDialog(it) { detail = null } }
}

/** Spending so far against the year, with markers for what was expected by today and for the budgets alone. */
@Composable
fun YearProgressBar(plan: AnnualPlanCategory, remaining: BigDecimal, currency: String, modifier: Modifier = Modifier) {
    val total = plan.spentYtd + remaining
    val plannedYear = plan.plannedYear()
    val scale = total.max(plan.spentYtd).max(BigDecimal("0.01"))
    fun position(value: BigDecimal) = value.divide(scale, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    val fill = if (plan.pace == AnnualPlanPace.NONE) AnnualColors.info else paceColor(plan.pace)
    val strong = MaterialTheme.colorScheme.onSurface
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val showExpected = plan.pace != AnnualPlanPace.NONE
    val showBudgets = plannedYear.signum() > 0 && (plannedYear - total).abs() >= BigDecimal("0.01")

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(strong.copy(alpha = 0.08f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(position(plan.spentYtd))
                    .fillMaxHeight()
                    .background(fill),
            )
            if (showExpected) {
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * position(plan.expectedToDate) - 1.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(strong),
                )
            }
            if (showBudgets) {
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * position(plannedYear) - 1.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(soft.copy(alpha = 0.6f)),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LegendItem(stringResource(R.string.budget_year_plan_bar_spent, plan.spentYtd.money(currency))) {
                Box(modifier = Modifier.size(width = 12.dp, height = 10.dp).background(fill, RoundedCornerShape(2.dp)))
            }
            if (showExpected) {
                LegendItem(stringResource(R.string.budget_year_plan_bar_expected, plan.expectedToDate.money(currency))) {
                    Box(modifier = Modifier.size(width = 2.dp, height = 12.dp).background(strong))
                }
            }
            if (showBudgets) {
                LegendItem(stringResource(R.string.budget_year_plan_bar_budgets, plannedYear.money(currency))) {
                    Box(modifier = Modifier.size(width = 2.dp, height = 12.dp).background(soft.copy(alpha = 0.6f)))
                }
            }
            Text(
                text = stringResource(R.string.budget_year_plan_bar_total, total.money(currency)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * A single bar of spending against the year (budgets plus margin), with a tick where the plan expected spending to
 * be by today, and the two amounts under it.
 */
@Composable
fun YearMeter(plan: AnnualPlanCategory, remaining: BigDecimal, currency: String, modifier: Modifier = Modifier) {
    val total = plan.spentYtd + remaining
    val scale = total.max(plan.spentYtd).max(BigDecimal("0.01"))
    val spentShare = plan.spentYtd.divide(scale, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    val expectedShare = plan.expectedToDate.divide(scale, 4, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
    val fill = if (plan.pace == AnnualPlanPace.NONE) AnnualColors.info else paceColor(plan.pace)
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val tick = MaterialTheme.colorScheme.onSurface
    val showExpected = plan.pace != AnnualPlanPace.NONE
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .drawBehind {
                    val radius = CornerRadius(size.height / 2)
                    drawRoundRect(color = track, cornerRadius = radius)
                    if (spentShare > 0f) {
                        drawRoundRect(
                            color = fill,
                            size = Size((size.width * spentShare).coerceAtLeast(size.height), size.height),
                            cornerRadius = radius,
                        )
                    }
                    if (showExpected) {
                        val x = size.width * expectedShare
                        drawRoundRect(
                            color = tick,
                            topLeft = Offset(x - 1.dp.toPx(), -3.dp.toPx()),
                            size = Size(2.dp.toPx(), size.height + 6.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx()),
                        )
                    }
                },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stringResource(R.string.budget_year_meter_spent, plan.spentYtd.money(currency)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.budget_year_meter_cap, total.money(currency)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
            )
        }
    }
}

/** Where this category's leftovers went, and what it received from others. */
@Composable
private fun MoneyFlow(plan: AnnualPlanCategory, categoryNames: Map<Int, String>, currency: String, modifier: Modifier) {
    @Composable
    fun list(items: List<CategoryAmount>) = items.filter { it.amount.signum() > 0 }
        .map { "${categoryName(categoryNames, it.categoryId)} ${it.amount.money(currency)}" }
        .joinToString(" · ")

    val received = list(plan.receivedFrom)
    val sent = list(plan.routedTo)
    if (received.isEmpty() && sent.isEmpty()) return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (received.isNotEmpty()) {
            LabeledLine("↙ " + stringResource(R.string.budget_year_plan_flow_received_from), received)
        }
        if (sent.isNotEmpty()) {
            LabeledLine("↗ " + stringResource(R.string.budget_year_plan_flow_sent_to), sent)
        }
    }
}

@Composable
private fun LabeledLine(label: String, value: String) {
    Text(
        text = androidx.compose.ui.text.buildAnnotatedString {
            pushStyle(androidx.compose.ui.text.SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant))
            append(label)
            pop()
            append(" ")
            append(value)
        },
        style = MaterialTheme.typography.bodySmall,
    )
}

/** How the amount left for the year adds up, and how much of it is above the normal budgets. */
@Composable
private fun RemainingBreakdown(
    plan: AnnualPlanCategory,
    currentMonth: Int,
    remaining: BigDecimal,
    currency: String,
    horizontalPadding: Dp,
) {
    var expanded by rememberSaveable(plan.id) { mutableStateOf(false) }
    val normalAhead = remaining - plan.freeNow

    @Composable
    fun signed(value: BigDecimal) = (if (value.signum() < 0) "− " else "+ ") + value.abs().money(currency)

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .padding(horizontal = horizontalPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.budget_year_plan_breakdown_title, remaining.money(currency)),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = stringResource(
                    if (expanded) R.string.annual_hide_details else R.string.annual_show_details,
                ),
                modifier = Modifier.rotate(if (expanded) 180f else 0f),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier.padding(start = horizontalPadding, end = horizontalPadding, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ValueRow(stringResource(R.string.budget_year_plan_breakdown_budgets), plan.plannedYear().money(currency))
                ValueRow(stringResource(R.string.budget_year_plan_breakdown_margin), signed(plan.margin))
                if (plan.received.signum() > 0) {
                    ValueRow(stringResource(R.string.budget_year_plan_breakdown_received), signed(plan.received))
                }
                if (plan.routedOut.signum() > 0) {
                    ValueRow(stringResource(R.string.budget_year_plan_breakdown_routed_out), signed(plan.routedOut.negate()))
                }
                ValueRow(stringResource(R.string.budget_year_plan_breakdown_spent), signed(plan.spentYtd.negate()))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ValueRow(
                    stringResource(R.string.budget_year_plan_breakdown_remaining),
                    remaining.money(currency),
                    isStrong = true,
                )
                if (normalAhead.signum() > 0) {
                    Text(
                        text = if (plan.freeNow.signum() >= 0) {
                            stringResource(
                                R.string.budget_year_plan_breakdown_split,
                                normalAhead.money(currency),
                                plan.freeNow.money(currency),
                            )
                        } else {
                            stringResource(
                                R.string.budget_year_plan_breakdown_split_short,
                                normalAhead.money(currency),
                                plan.freeNow.negate().money(currency),
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (currentMonth == 0 && plan.months.none { it.isClosed }) {
                    Text(
                        text = stringResource(R.string.budget_year_plan_breakdown_not_started),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun perMonthText(plan: AnnualPlanCategory, currentMonth: Int, currency: String): String? {
    val perMonth = plan.perMonth(currentMonth)
    if (perMonth.signum() <= 0) return null
    val monthsLeft = plan.monthsLeft()
    return if (currentMonth > 0) {
        pluralStringResource(
            R.plurals.budget_year_plan_per_month_with_current,
            monthsLeft,
            perMonth.money(currency),
            monthsLeft,
            monthFullName(currentMonth),
        )
    } else {
        pluralStringResource(R.plurals.budget_year_plan_per_month, monthsLeft, perMonth.money(currency), monthsLeft)
    }
}

/** Available-until-December figure with the amount per month left. */
@Composable
fun RemainingHeadline(plan: AnnualPlanCategory, currentMonth: Int, currency: String, compact: Boolean = false) {
    val remaining = plan.remainingForYear(currentMonth)
    Column {
        Text(
            text = stringResource(
                if (plan.monthsLeft() > 0) R.string.budget_year_plan_remaining_label
                else R.string.budget_year_plan_remaining_label_year_ended,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = remaining.money(currency),
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineLarge,
            fontWeight = if (compact) FontWeight.Bold else FontWeight.ExtraBold,
            color = if (remaining.signum() < 0) AnnualColors.error else MaterialTheme.colorScheme.onSurface,
        )
        perMonthText(plan, currentMonth, currency)?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The pace of a category with a yearly margin, explained: what was spent against what the plan expected by now. */
@Composable
fun paceDetail(plan: AnnualPlanCategory, currency: String): DetailContent? {
    val label = paceLabel(plan.pace) ?: return null
    val difference = plan.spentYtd - plan.expectedToDate
    val note = buildString {
        append(
            stringResource(
                R.string.budget_year_plan_pace_sentence,
                plan.spentYtd.money(currency),
                plan.expectedToDate.money(currency),
            ),
        )
        append(" ")
        append(
            if (difference.signum() > 0) {
                stringResource(R.string.budget_year_plan_ahead_of_plan, difference.money(currency))
            } else {
                stringResource(R.string.budget_year_plan_behind_plan, difference.negate().money(currency))
            },
        )
        if (plan.pace == AnnualPlanPace.RED) {
            append(" ")
            append(stringResource(R.string.budget_year_plan_no_slack_hint))
        }
    }
    return DetailContent(title = label, note = note)
}

@Composable
fun paceLabel(pace: AnnualPlanPace): String? = when (pace) {
    AnnualPlanPace.GREEN -> stringResource(R.string.budget_year_plan_pace_green)
    AnnualPlanPace.AMBER -> stringResource(R.string.budget_year_plan_pace_amber)
    AnnualPlanPace.RED -> stringResource(R.string.budget_year_plan_pace_red)
    AnnualPlanPace.NONE -> null
}

/**
 * Detailed block for a category with a yearly margin: the amount left, one bar, the month strip, transfers and how
 * the amount adds up. The month strip runs edge to edge; everything else is inset by [horizontalPadding].
 */
@Composable
fun PlanDetails(
    plan: AnnualPlanCategory,
    currentMonth: Int,
    categoryNames: Map<Int, String>,
    currency: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
    showHeadline: Boolean = true,
) {
    val remaining = plan.remainingForYear(currentMonth)
    val inset = Modifier.padding(horizontal = horizontalPadding)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(modifier = inset, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (showHeadline) RemainingHeadline(plan, currentMonth, currency)
            YearMeter(plan = plan, remaining = remaining, currency = currency)
        }
        MonthResults(
            plan = plan,
            currentMonth = currentMonth,
            categoryNames = categoryNames,
            currency = currency,
            edgePadding = horizontalPadding,
        )
        MoneyFlow(plan = plan, categoryNames = categoryNames, currency = currency, modifier = inset)
        RemainingBreakdown(
            plan = plan,
            currentMonth = currentMonth,
            remaining = remaining,
            currency = currency,
            horizontalPadding = horizontalPadding,
        )
    }
}

/** Money that left the budget in each closed month, with the categories it came from, as a month strip. */
@Composable
fun LeftBudgetSection(
    total: BigDecimal,
    months: List<LeftBudgetMonth>,
    categoryNames: Map<Int, String>,
    year: Int,
    currency: String,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
) {
    val byMonth = months.associateBy { it.month }
    var detail by remember { mutableStateOf<DetailContent?>(null) }
    val colors = MaterialTheme.colorScheme
    val totalLabel = stringResource(R.string.annual_total)
    val notClosedNote = stringResource(R.string.budget_year_month_not_closed_note)
    val tiles = (1..12).map { month ->
        val entry = byMonth[month]
        val fullName = monthFullName(month)
        if (entry != null) {
            MonthTileModel(
                month = month,
                label = monthShortName(month),
                value = entry.amount.wholeMoney(currency, signed = true),
                caption = null,
                tone = when {
                    entry.amount.signum() > 0 -> MonthTone.GOOD
                    entry.amount.signum() < 0 -> MonthTone.BAD
                    else -> MonthTone.EVEN
                },
                amount = entry.amount,
                detail = DetailContent(
                    title = fullName,
                    rows = entry.categories.map {
                        DetailRow(categoryName(categoryNames, it.categoryId), it.amount.money(currency))
                    } + DetailRow(totalLabel, entry.amount.money(currency), isStrong = true),
                ),
            )
        } else {
            MonthTileModel(
                month = month,
                label = monthShortName(month),
                value = "—",
                caption = null,
                tone = MonthTone.NONE,
                amount = null,
                detail = DetailContent(title = fullName, note = notClosedNote),
            )
        }
    }
    val focusIndex = tiles.indexOfLast { it.amount != null }.coerceAtLeast(0)
    if (showHeader) {
        val edge = 20.dp
        Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerLow) {
            Column(modifier = Modifier.padding(vertical = edge), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(modifier = Modifier.padding(horizontal = edge), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.annual_left_budget_title, year),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = total.money(currency),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (total.signum() < 0) AnnualColors.error else AnnualColors.success,
                        )
                    }
                    Text(
                        text = stringResource(R.string.annual_left_budget_short),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                MonthStripScroller(tiles = tiles, focusIndex = focusIndex, edgePadding = edge) { detail = it.detail }
            }
        }
    } else {
        MonthStripScroller(tiles = tiles, focusIndex = focusIndex, modifier = modifier) { detail = it.detail }
    }
    detail?.let { DetailDialog(it) { detail = null } }
}
/*endregion*/
