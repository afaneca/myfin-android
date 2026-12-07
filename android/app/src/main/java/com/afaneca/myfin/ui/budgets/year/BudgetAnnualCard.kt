package com.afaneca.myfin.ui.budgets.year

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AnnualAlert
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.remainingForYear
import com.afaneca.myfin.domain.model.transfers
import com.afaneca.myfin.domain.model.watchedCategories
import com.afaneca.myfin.ui.theme.LocalSpacing
import java.math.BigDecimal

private enum class AnnualCardDialog { LEFT, ROUTED, WATCH }

/** Yearly plan summary at the top of the budgets list: three tiles that open the details. */
@Composable
fun BudgetAnnualCard(
    year: Int,
    plan: AnnualPlanDetails,
    categoryNames: Map<Int, String>,
    currency: String,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    onOpenYear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = LocalSpacing.current
    var dialog by rememberSaveable { mutableStateOf<AnnualCardDialog?>(null) }
    val transfers = plan.transfers()
    val routedAmount = transfers.fold(BigDecimal.ZERO) { acc, item -> acc + item.amount }
    val watched = plan.watchedCategories()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(spacing.medium), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AnnualColors.info.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = AnnualColors.info)
                }
                Spacer(modifier = Modifier.width(spacing.small))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.annual_strip_title, year),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (plan.closedMonths < 12) {
                        Text(
                            text = pluralStringResource(R.plurals.annual_strip_closed_hint, plan.closedMonths, plan.closedMonths),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onPreviousYear) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.annual_previous_year))
                }
                IconButton(onClick = onNextYear) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.annual_next_year))
                }
            }
            AnnualTile(
                label = stringResource(R.string.annual_left_tile, year),
                value = plan.leftBudgetTotal.money(currency),
                caption = stringResource(R.string.annual_left_tile_caption),
                valueColor = if (plan.leftBudgetTotal.signum() < 0) AnnualColors.error else colors.onSurface,
                onClick = { dialog = AnnualCardDialog.LEFT },
            )
            AnnualTile(
                label = stringResource(R.string.annual_routed_tile, year),
                value = routedAmount.money(currency),
                caption = pluralStringResource(R.plurals.annual_routed_tile_caption, transfers.size, transfers.size),
                onClick = { dialog = AnnualCardDialog.ROUTED },
            )
            AnnualTile(
                label = stringResource(R.string.annual_watch_tile),
                value = pluralStringResource(R.plurals.annual_watch_count, watched.size, watched.size),
                caption = if (watched.isEmpty()) {
                    stringResource(R.string.annual_watch_none)
                } else {
                    watched.take(3).joinToString(", ") { it.first.name }
                },
                valueColor = when {
                    watched.any { it.second != AnnualAlert.FAST } -> AnnualColors.error
                    watched.isNotEmpty() -> AnnualColors.warning
                    else -> colors.onSurface
                },
                onClick = { dialog = AnnualCardDialog.WATCH },
            )
            TextButton(onClick = onOpenYear, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.annual_open_year))
                Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }

    when (dialog) {
        AnnualCardDialog.LEFT -> AnnualInfoDialog(
            title = stringResource(R.string.annual_left_tile, year),
            onDismiss = { dialog = null },
        ) {
            LeftBudgetSection(
                total = plan.leftBudgetTotal,
                months = plan.leftBudgetMonths,
                categoryNames = categoryNames,
                year = year,
                currency = currency,
                showHeader = false,
            )
            Text(
                text = stringResource(R.string.annual_left_budget_description),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        AnnualCardDialog.ROUTED -> AnnualInfoDialog(
            title = stringResource(R.string.annual_routed_tile, year),
            onDismiss = { dialog = null },
        ) {
            Text(
                text = stringResource(R.string.annual_routed_description),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (transfers.isEmpty()) {
                Text(stringResource(R.string.annual_routed_none, year), style = MaterialTheme.typography.bodyMedium)
            } else {
                transfers.forEach {
                    ValueRow(
                        label = "${categoryName(categoryNames, it.sourceCategoryId)} → " +
                            categoryName(categoryNames, it.destinationCategoryId),
                        value = it.amount.money(currency),
                    )
                }
                HorizontalDivider(color = colors.outlineVariant)
                ValueRow(stringResource(R.string.annual_total), routedAmount.money(currency), isStrong = true)
            }
        }

        AnnualCardDialog.WATCH -> AnnualInfoDialog(
            title = stringResource(R.string.annual_watch_tile),
            onDismiss = { dialog = null },
        ) {
            Text(
                text = stringResource(R.string.annual_watch_description),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (watched.isEmpty()) {
                Text(stringResource(R.string.annual_watch_none), style = MaterialTheme.typography.bodyMedium)
            }
            watched.forEach { (categoryPlan, alert) ->
                val remaining = categoryPlan.remainingForYear(plan.currentMonth)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = categoryPlan.name,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        AnnualChip(label = alertLabel(alert), color = alertColor(alert))
                    }
                    Text(
                        text = alertHint(alert),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    ValueRow(stringResource(R.string.annual_spent_in_year), categoryPlan.spentYtd.money(currency))
                    ValueRow(stringResource(R.string.annual_expected_today), categoryPlan.expectedToDate.money(currency))
                    ValueRow(stringResource(R.string.annual_envelope), categoryPlan.envelope.money(currency))
                    ValueRow(
                        label = stringResource(R.string.annual_available_until_december),
                        value = remaining.money(currency),
                        isStrong = true,
                        valueColor = if (remaining.signum() < 0) AnnualColors.error else colors.onSurface,
                    )
                }
            }
        }

        null -> Unit
    }
}

@Composable
private fun AnnualTile(
    label: String,
    value: String,
    caption: String,
    onClick: () -> Unit,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.onSurface.copy(alpha = 0.03f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = valueColor)
            Text(text = caption, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 2)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun AnnualInfoDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) { content() }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.annual_close)) }
        },
    )
}
