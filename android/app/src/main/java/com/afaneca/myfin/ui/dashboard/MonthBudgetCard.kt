package com.afaneca.myfin.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.Wallpapers
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.MonthBudgetSummary
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.appLocale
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
    val containerColor = MaterialTheme.colorScheme.primaryContainer

    if (summary.hasBudget) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = containerColor) {
            MonthBudgetOverview(summary = summary, monthName = monthName, currency = currency)
        }
    } else {
        Surface(modifier = modifier, shape = shape, color = containerColor) {
            NoMonthBudget(monthName = monthName, onGoToBudgetsClick = onGoToBudgetsClick)
        }
    }
}

/** Holds the card's place on first load so the content below does not jump when it arrives. */
@Composable
internal fun MonthBudgetCardPlaceholder(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(244.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        content = {},
    )
}

@Composable
private fun MonthBudgetOverview(
    summary: MonthBudgetSummary,
    monthName: String,
    currency: String,
) {
    val isOverBudget = summary.isOverBudget
    val accent = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(LocalSpacing.current.large),
        verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.medium),
    ) {
        DashboardCardHeader(
            icon = R.drawable.dashboard_24,
            iconContainerColor = accent,
            iconColor = MaterialTheme.colorScheme.onPrimary,
            title = stringResource(R.string.dashboard_month_budget_title, monthName),
            subtitle = daysLeftLabel(summary.daysLeft),
            subtitleColor = mutedContentColor(),
        )
        Column {
            if (isOverBudget) {
                OverBudgetLabel()
            } else {
                Text(
                    text = stringResource(R.string.dashboard_month_budget_left_to_spend),
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedContentColor(),
                )
            }
            CurrencyAmount(
                value = summary.remaining.abs().formatLocalizedCurrencyParts(currency),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 40.sp,
                    lineHeight = 46.sp,
                ),
                color = LocalContentColor.current,
            )
        }
        LinearProgressIndicator(
            progress = { summary.spentFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
            color = accent,
            trackColor = accent.copy(alpha = 0.24f),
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
    }
}

/**
 * Marks the overrun with the card's own accent: the error roles do not follow the wallpaper, so they
 * clash with or fade into the card depending on the phone's colors.
 */
@Composable
private fun OverBudgetLabel() {
    Surface(
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.padding(bottom = 4.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Text(
            text = stringResource(R.string.dashboard_month_budget_over_by),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun daysLeftLabel(daysLeft: Int): String = if (daysLeft > 0) {
    pluralStringResource(R.plurals.dashboard_month_budget_days_left, daysLeft, daysLeft)
} else {
    stringResource(R.string.dashboard_month_budget_last_day)
}

@Composable
private fun mutedContentColor(): Color = LocalContentColor.current.copy(alpha = 0.78f)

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
            color = mutedContentColor(),
        )
        CurrencyAmount(
            value = value.formatLocalizedCurrencyParts(currency),
            style = MaterialTheme.typography.titleMedium,
            color = LocalContentColor.current,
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
        )
        Text(
            text = stringResource(R.string.dashboard_month_budget_empty_title, monthName),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.dashboard_month_budget_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = mutedContentColor(),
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

@Preview(name = "Red wallpaper", wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE)
@Preview(name = "Green wallpaper", wallpaper = Wallpapers.GREEN_DOMINATED_EXAMPLE)
@Preview(name = "Blue wallpaper", wallpaper = Wallpapers.BLUE_DOMINATED_EXAMPLE)
@Preview(name = "Yellow wallpaper", wallpaper = Wallpapers.YELLOW_DOMINATED_EXAMPLE)
@Preview(name = "Red wallpaper, dark", wallpaper = Wallpapers.RED_DOMINATED_EXAMPLE, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Green wallpaper, dark", wallpaper = Wallpapers.GREEN_DOMINATED_EXAMPLE, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Blue wallpaper, dark", wallpaper = Wallpapers.BLUE_DOMINATED_EXAMPLE, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Yellow wallpaper, dark", wallpaper = Wallpapers.YELLOW_DOMINATED_EXAMPLE, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MonthBudgetCardPhoneColorsPreview() {
    MonthBudgetCardPreview(planned = "1850", spent = "1986.2", dynamicColor = true)
}

@LightAndDarkPreview
@Composable
private fun MonthBudgetCardNoBudgetPreview() {
    MonthBudgetCardPreview(planned = "0", spent = "0")
}

@Composable
private fun MonthBudgetCardPreview(planned: String, spent: String, dynamicColor: Boolean = false) {
    AppTheme(dynamicColor = dynamicColor) {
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
