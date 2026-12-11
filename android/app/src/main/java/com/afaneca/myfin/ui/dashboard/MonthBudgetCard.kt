package com.afaneca.myfin.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.MonthBudgetSummary
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.appLocale
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import com.afaneca.myfin.ui.utils.formatLocalizedCurrencyParts
import com.afaneca.myfin.ui.utils.monthDisplayName
import java.math.BigDecimal

@Composable
internal fun MonthBudgetCard(
    summary: MonthBudgetSummary,
    currency: String,
    onClick: () -> Unit,
    onGoToBudgetsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthName = monthDisplayName(summary.month, appLocale())
    val shape = MaterialTheme.shapes.extraLarge
    val color = MaterialTheme.colorScheme.surfaceContainerLow
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    if (summary.hasBudget) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = color,
            border = border,
        ) {
            MonthBudgetOverview(summary = summary, monthName = monthName, currency = currency)
        }
    } else {
        Surface(modifier = modifier, shape = shape, color = color, border = border) {
            NoMonthBudget(monthName = monthName, onGoToBudgetsClick = onGoToBudgetsClick)
        }
    }
}

@Composable
private fun MonthBudgetOverview(
    summary: MonthBudgetSummary,
    monthName: String,
    currency: String,
) {
    val accent = if (summary.isOverBudget) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.secondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(LocalSpacing.current.large),
        verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.medium),
    ) {
        MonthBudgetHeader(monthName = monthName, daysLeft = summary.daysLeft, accent = accent)
        Column {
            Text(
                text = stringResource(
                    if (summary.isOverBudget) {
                        R.string.dashboard_month_budget_over_by
                    } else {
                        R.string.dashboard_month_budget_left_to_spend
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CurrencyAmount(
                value = summary.remaining.abs().formatLocalizedCurrencyParts(currency),
                style = MaterialTheme.typography.headlineMedium,
                color = if (summary.isOverBudget) accent else MaterialTheme.colorScheme.onSurface,
            )
        }
        LinearProgressIndicator(
            progress = { summary.spentFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = accent,
            trackColor = accent.copy(alpha = 0.18f),
            // Round caps would leave a notch between the bar and the track.
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.medium),
        ) {
            MonthBudgetTotal(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.dashboard_month_budget_spent),
                value = summary.spent,
                currency = currency,
                horizontalAlignment = Alignment.Start,
            )
            MonthBudgetTotal(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.dashboard_month_budget_planned),
                value = summary.planned,
                currency = currency,
                horizontalAlignment = Alignment.End,
            )
        }
        summary.availablePerDay?.let { perDay ->
            PerDayHint(amount = perDay.formatLocalizedCurrency(currency), monthName = monthName)
        }
    }
}

@Composable
private fun MonthBudgetHeader(
    monthName: String,
    daysLeft: Int,
    accent: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(accent.copy(alpha = 0.18f), MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.dashboard_24),
                contentDescription = null,
                tint = accent,
            )
        }
        Spacer(modifier = Modifier.width(LocalSpacing.current.small))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.dashboard_month_budget_title, monthName),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = if (daysLeft > 0) {
                    pluralStringResource(
                        R.plurals.dashboard_month_budget_days_left,
                        daysLeft,
                        daysLeft,
                    )
                } else {
                    stringResource(R.string.dashboard_month_budget_last_day)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(R.drawable.expand_more_24),
            contentDescription = null,
            modifier = Modifier.size(24.dp).rotate(-90f),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MonthBudgetTotal(
    label: String,
    value: BigDecimal,
    currency: String,
    horizontalAlignment: Alignment.Horizontal,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = horizontalAlignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CurrencyAmount(
            value = value.formatLocalizedCurrencyParts(currency),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun PerDayHint(amount: String, monthName: String) {
    val text = stringResource(R.string.dashboard_month_budget_per_day, amount, monthName)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = buildAnnotatedString {
                append(text)
                val start = text.indexOf(amount)
                if (start >= 0) {
                    addStyle(
                        style = SpanStyle(fontWeight = FontWeight.SemiBold),
                        start = start,
                        end = start + amount.length,
                    )
                }
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun NoMonthBudget(monthName: String, onGoToBudgetsClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(LocalSpacing.current.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
    ) {
        Icon(
            painter = painterResource(R.drawable.dashboard_24),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.dashboard_month_budget_empty_title, monthName),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.dashboard_month_budget_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onGoToBudgetsClick) {
            Text(stringResource(R.string.dashboard_month_budget_go_to_budgets))
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
private annotation class LightAndDarkPreview

@LightAndDarkPreview
@Composable
private fun MonthBudgetCardOnTrackPreview() {
    MonthBudgetCardPreview(planned = "1850", spent = "1214.35")
}

@LightAndDarkPreview
@Composable
private fun MonthBudgetCardOverBudgetPreview() {
    MonthBudgetCardPreview(planned = "1850", spent = "1986.2")
}

@LightAndDarkPreview
@Composable
private fun MonthBudgetCardNoBudgetPreview() {
    MonthBudgetCardPreview(planned = "0", spent = "0")
}

@Composable
private fun MonthBudgetCardPreview(planned: String, spent: String) {
    AppTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            MonthBudgetCard(
                summary = MonthBudgetSummary(
                    month = 12,
                    year = 2026,
                    daysLeft = 20,
                    planned = planned.toBigDecimal(),
                    spent = spent.toBigDecimal(),
                ),
                currency = "EUR",
                onClick = {},
                onGoToBudgetsClick = {},
                modifier = Modifier.padding(LocalSpacing.current.medium),
            )
        }
    }
}
