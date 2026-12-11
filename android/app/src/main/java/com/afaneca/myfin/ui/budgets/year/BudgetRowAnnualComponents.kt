package com.afaneca.myfin.ui.budgets.year

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.BudgetRowAnnual
import com.afaneca.myfin.domain.model.remainingForYear

/**
 * Compact badge on a budget row whose category went over its year, has no room left or is spending fast.
 * Tapping it shows the figures behind the alert.
 */
@Composable
fun AnnualRowBadge(row: BudgetRowAnnual?, currency: String, modifier: Modifier = Modifier) {
    val plan = row?.plan ?: return
    val alert = row.alert ?: return
    var isDetailVisible by remember { mutableStateOf(false) }
    val remaining = plan.remainingForYear(row.currentMonth)
    val detail = DetailContent(
        title = alertLabel(alert),
        rows = listOf(
            DetailRow(stringResource(R.string.annual_spent_in_year), plan.spentYtd.money(currency)),
            DetailRow(stringResource(R.string.annual_expected_today), plan.expectedToDate.money(currency)),
            DetailRow(stringResource(R.string.annual_envelope), plan.envelope.money(currency)),
            DetailRow(stringResource(R.string.annual_available_until_december), remaining.money(currency), isStrong = true),
        ),
        note = alertHint(alert),
    )
    AnnualAlertBadge(
        alert = alert,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button) { isDetailVisible = true },
    )
    if (isDetailVisible) DetailDialog(detail) { isDetailVisible = false }
}

/** Year section of an expense category in a monthly budget: the yearly plan or the year to date, and the leftovers. */
@Composable
fun AnnualRowDetails(
    row: BudgetRowAnnual,
    categoryNames: Map<Int, String>,
    currency: String,
    onOpenYear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val plan = row.plan
    val ytd = row.ytd
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.onSurface.copy(alpha = 0.035f),
        border = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.08f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.annual_section_title, row.year),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (plan == null && ytd != null) {
                        Text(
                            text = stringResource(R.string.annual_ytd_range, monthFullName(ytd.lastMonth.coerceAtLeast(1))),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                TextButton(onClick = onOpenYear) {
                    Text(stringResource(R.string.annual_open_year))
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            if (plan != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        RemainingHeadline(plan = plan, currentMonth = row.currentMonth, currency = currency, compact = true)
                    }
                    PaceChip(plan.pace)
                }
                YearProgressBar(plan = plan, remaining = plan.remainingForYear(row.currentMonth), currency = currency)
                MonthResults(plan = plan, currentMonth = row.currentMonth, categoryNames = categoryNames, currency = currency)
            } else if (ytd != null) {
                val difference = ytd.planned - ytd.actual
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Figure(stringResource(R.string.annual_spent_in_year), ytd.actual.money(currency), Modifier.weight(1f))
                    Figure(stringResource(R.string.annual_budgeted_in_year), ytd.planned.money(currency), Modifier.weight(1f))
                    Figure(
                        label = stringResource(
                            if (difference.signum() < 0) R.string.annual_over_budget else R.string.annual_under_budget,
                        ),
                        value = difference.abs().money(currency),
                        modifier = Modifier.weight(1f),
                        color = if (difference.signum() < 0) AnnualColors.error else AnnualColors.success,
                    )
                }
            }
            HorizontalDivider(color = colors.onSurface.copy(alpha = 0.08f))
            LeftoverLines(row = row, categoryNames = categoryNames, currency = currency)
        }
    }
}

@Composable
private fun Figure(label: String, value: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color,
            maxLines = 1,
        )
    }
}

/** What happens to this month's leftovers: what was sent and received, or where they go when it closes. */
@Composable
private fun LeftoverLines(row: BudgetRowAnnual, categoryNames: Map<Int, String>, currency: String) {
    val monthName = monthFullName(row.month)
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (row.isMonthClosed) {
            val leftBudget = row.leftBudget?.takeIf { it.signum() != 0 }
            val isEmpty = row.sent.isEmpty() && row.received.isEmpty() && leftBudget == null
            Text(
                text = stringResource(R.string.annual_leftovers_closed_title, monthName),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            if (isEmpty) {
                Text(
                    text = stringResource(R.string.annual_no_leftover_moves, monthName),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
            row.sent.forEach {
                ValueRow("↗ " + stringResource(R.string.annual_sent_to, categoryName(categoryNames, it.categoryId)), it.amount.money(currency))
            }
            row.received.forEach {
                ValueRow(
                    "↙ " + stringResource(R.string.annual_received_from, categoryName(categoryNames, it.categoryId)),
                    it.amount.money(currency),
                )
            }
            leftBudget?.let {
                ValueRow(
                    label = stringResource(
                        if (it.signum() > 0) R.string.annual_left_budget_row else R.string.annual_overspent_row,
                    ),
                    value = it.money(currency),
                    valueColor = if (it.signum() < 0) AnnualColors.error else colors.onSurface,
                )
            }
        } else {
            Text(
                text = stringResource(R.string.annual_leftovers_open_title, monthName),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.annual_leftovers_open_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            row.rules.forEach {
                ValueRow("↗ " + categoryName(categoryNames, it.destinationCategoryId), "${it.percent}%")
            }
            val total = row.rules.sumOf { it.percent }
            if (total < 100) {
                ValueRow(
                    label = stringResource(
                        if (row.plan?.keepsSurplus == true) R.string.annual_stays_in_category else R.string.annual_leaves_budget,
                    ),
                    value = "${100 - total}%",
                )
            }
        }
    }
}
