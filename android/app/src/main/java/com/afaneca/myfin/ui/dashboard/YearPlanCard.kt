package com.afaneca.myfin.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.MonthBudgetCategory
import com.afaneca.myfin.ui.budgets.year.monthInText
import com.afaneca.myfin.ui.budgets.year.wholeMoney
import com.afaneca.myfin.ui.goals.GOAL_SECONDARY_ALPHA
import com.afaneca.myfin.ui.goals.GoalIconCircle
import com.afaneca.myfin.ui.goals.goalColors
import com.afaneca.myfin.ui.goals.goalFill
import com.afaneca.myfin.ui.theme.LocalSpacing

/** Share of the card's width a tile takes, so the next one peeks in and the row reads as scrollable. */
private const val TILE_WIDTH_FRACTION = 0.72f

/**
 * The Year plan card on the home screen: what is left this month in each favourite category, as tiles that scroll
 * sideways, or an invitation to pick favourites. Its header opens Year to date, a tile that category.
 */
@Composable
fun YearPlanCard(
    card: DashboardContract.FavoritesCard,
    currency: String,
    onClick: () -> Unit,
    onFavoriteClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    val accent = MaterialTheme.colorScheme.secondary
    val monthName = monthInText(card.month)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(vertical = spacing.large)) {
            Column(modifier = Modifier.padding(horizontal = spacing.large)) {
                DashboardCardHeader(
                    icon = R.drawable.calendar_24,
                    iconContainerColor = accent.copy(alpha = 0.18f),
                    iconColor = accent,
                    title = stringResource(R.string.dashboard_year_plan_title),
                    subtitle = if (card.hasFavorites) {
                        stringResource(R.string.dashboard_year_plan_favorites_in, monthName)
                    } else {
                        stringResource(R.string.dashboard_year_plan_no_favorites)
                    },
                    subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (card.items.isEmpty()) {
                Column(
                    modifier = Modifier.padding(start = spacing.large, end = spacing.large, top = spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(spacing.medium),
                ) {
                    Text(
                        text = if (card.hasFavorites) {
                            stringResource(R.string.dashboard_year_plan_favorites_without_budget, monthName)
                        } else {
                            stringResource(R.string.dashboard_year_plan_pick_hint)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(onClick = onClick, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.dashboard_year_plan_pick))
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = spacing.medium)) {
                    val tileWidth = maxWidth * TILE_WIDTH_FRACTION
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = spacing.large),
                        horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    ) {
                        items(card.items, key = { it.id }) { item ->
                            MonthFavoriteTile(
                                item = item,
                                monthName = monthName,
                                currency = currency,
                                onClick = { onFavoriteClick(item.id) },
                                modifier = Modifier.width(tileWidth),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A favourite's month: what is left or overspent, in the category's tint, filling with the share spent. */
@Composable
private fun MonthFavoriteTile(
    item: MonthBudgetCategory,
    monthName: String,
    currency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = goalColors(item.colorGradient)
    val secondary = colors.content.copy(alpha = GOAL_SECONDARY_ALPHA)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(colors.container)
            .goalFill(item.spentShare, colors.fill)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 170.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        GoalIconCircle(iconKey = item.iconKey, colors = colors, size = 36.dp, iconSize = 20.dp)
        Text(
            text = item.name,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = colors.content,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            text = item.left.abs().wholeMoney(currency),
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            color = colors.content,
        )
        Text(
            text = stringResource(
                if (item.isOver) R.string.budget_year_over_in_month else R.string.budget_year_left_in_month,
                monthName,
            ),
            fontSize = 13.sp,
            lineHeight = 17.sp,
            color = secondary,
        )
        Text(
            text = stringResource(
                R.string.budget_year_detail_month_spent_of,
                item.spent.wholeMoney(currency),
                item.planned.wholeMoney(currency),
            ),
            fontSize = 13.sp,
            lineHeight = 17.sp,
            color = secondary,
        )
    }
}
