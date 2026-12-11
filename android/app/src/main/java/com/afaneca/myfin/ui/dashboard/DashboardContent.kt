package com.afaneca.myfin.ui.dashboard

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.ui.common.MFChip
import com.afaneca.myfin.ui.common.MFHorizontalScrollRow
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.FormattedCurrency
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import com.afaneca.myfin.ui.utils.formatLocalizedCurrencyParts
import com.afaneca.myfin.ui.utils.toLocalizedDisplayDate
import java.math.BigDecimal

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun DashboardContent(
    uiState: DashboardContract.MainState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    onAddTransactionShortcutClicked: () -> Unit = {},
    onTransactionsShortcutClicked: () -> Unit = {},
    onAccountsShortcutClicked: () -> Unit = {},
    onBudgetsShortcutClicked: () -> Unit = {},
    onMonthBudgetClicked: () -> Unit = {},
    onTransactionsClicked: () -> Unit = {},
    onRefresh: () -> Unit = {},
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current
    val layoutDirection = LocalLayoutDirection.current

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection),
                top = contentPadding.calculateTopPadding() + spacing.default,
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding() + spacing.larger3,
            ),
            verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.large),
        ) {
            stickyHeader(key = "dashboard-quick-actions") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    QuickActions(
                    onAddTransactionClicked = onAddTransactionShortcutClicked,
                    onTransactionsClicked = onTransactionsShortcutClicked,
                    onAccountsClicked = onAccountsShortcutClicked,
                    onBudgetsClicked = onBudgetsShortcutClicked,
                    )
                }
            }
            item {
                BalanceHeroCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.large),
                    digest = uiState.balanceDigest,
                    accountCount = uiState.accountCount,
                    onClick = onAccountsShortcutClicked,
                )
            }
            uiState.monthBudget?.let { monthBudget ->
                item(key = "dashboard-month-budget") {
                    MonthBudgetCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.large),
                        summary = monthBudget,
                        currency = uiState.balanceDigest.currency,
                        onClick = onMonthBudgetClicked,
                        onCreateBudgetClick = onBudgetsShortcutClicked,
                    )
                }
            }
            item {
                BalanceBreakdown(digest = uiState.balanceDigest)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                    SectionHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.large),
                        title = stringResource(R.string.dashboard_recent_activity),
                        actionLabel = stringResource(R.string.dashboard_view_all),
                        onActionClick = onTransactionsClicked,
                    )
                    RecentTransactionsCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.large),
                        transactions = uiState.recentTransactions,
                        currency = uiState.balanceDigest.currency,
                        onClick = onTransactionsClicked,
                        onAddTransactionClick = onAddTransactionShortcutClicked,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActions(
    onAddTransactionClicked: () -> Unit,
    onTransactionsClicked: () -> Unit,
    onAccountsClicked: () -> Unit,
    onBudgetsClicked: () -> Unit,
) {
    MFHorizontalScrollRow(
        contentPadding = PaddingValues(horizontal = LocalSpacing.current.large),
        horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
        content = {
            MFChip(
                modifier = Modifier.heightIn(min = 44.dp),
                onClick = onAddTransactionClicked,
                label = stringResource(R.string.add_transaction),
                leadingIcon = { ShortcutIcon(R.drawable.add_24) },
                colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
            MFChip(
                modifier = Modifier.heightIn(min = 44.dp),
                onClick = onBudgetsClicked,
                label = stringResource(R.string.shortcut_budgets),
                leadingIcon = { ShortcutIcon(R.drawable.dashboard_24) },
            )
            MFChip(
                modifier = Modifier.heightIn(min = 44.dp),
                onClick = onTransactionsClicked,
                label = stringResource(R.string.transactions),
                leadingIcon = { ShortcutIcon(R.drawable.list_alt_24) },
            )
            MFChip(
                modifier = Modifier.heightIn(min = 44.dp),
                onClick = onAccountsClicked,
                label = stringResource(R.string.accounts),
                leadingIcon = { ShortcutIcon(R.drawable.account_balance_wallet_24) },
            )
        },
    )
}

@Composable
private fun ShortcutIcon(icon: Int) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier.size(18.dp),
    )
}

@Composable
private fun BalanceHeroCard(
    modifier: Modifier = Modifier,
    digest: BalanceDigest,
    accountCount: Int,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = LocalSpacing.current.large,
                vertical = LocalSpacing.current.large,
            ),
            verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = MaterialTheme.shapes.medium,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.account_balance_wallet_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Spacer(modifier = Modifier.width(LocalSpacing.current.small))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.net_worth),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = if (accountCount > 0) {
                            stringResource(R.string.dashboard_accounts_count, accountCount)
                        } else {
                            stringResource(R.string.dashboard_across_accounts)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.expand_more_24),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp).rotate(-90f),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            CurrencyAmount(
                value = digest.netWorth.formatLocalizedCurrencyParts(digest.currency),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun BalanceBreakdown(digest: BalanceDigest) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
    ) {
        Text(
            text = stringResource(R.string.dashboard_balance_overview),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = LocalSpacing.current.large),
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
            contentPadding = PaddingValues(horizontal = LocalSpacing.current.large),
        ) {
            item {
                BalanceMetricCard(
                    label = stringResource(R.string.operating_funds_short),
                    icon = R.drawable.business_24,
                    value = digest.operatingFunds,
                    currency = digest.currency,
                    accent = MaterialTheme.colorScheme.primary,
                )
            }
            item {
                BalanceMetricCard(
                    label = stringResource(R.string.investing),
                    icon = R.drawable.auto_awesome_24,
                    value = digest.investing,
                    currency = digest.currency,
                    accent = MaterialTheme.colorScheme.tertiary,
                )
            }
            item {
                BalanceMetricCard(
                    label = stringResource(R.string.debt),
                    icon = R.drawable.sell_24,
                    value = digest.debt,
                    currency = digest.currency,
                    accent = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun BalanceMetricCard(
    label: String,
    icon: Int,
    value: BigDecimal,
    currency: String,
    accent: Color,
) {
    Surface(
        modifier = Modifier.width(184.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(LocalSpacing.current.medium),
            verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(accent.copy(alpha = 0.18f), MaterialTheme.shapes.small),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = accent,
                    )
                }
                Spacer(modifier = Modifier.width(LocalSpacing.current.small))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CurrencyAmount(
                value = value.formatLocalizedCurrencyParts(currency),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    modifier: Modifier = Modifier,
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onActionClick,
            contentPadding = PaddingValues(horizontal = LocalSpacing.current.small),
        ) {
            Text(actionLabel)
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    modifier: Modifier = Modifier,
    transactions: List<Transaction>,
    currency: String,
    onClick: () -> Unit,
    onAddTransactionClick: () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        if (transactions.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LocalSpacing.current.large),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
            ) {
                Icon(
                    painter = painterResource(R.drawable.list_alt_24),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.no_transactions),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.dashboard_no_activity),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onAddTransactionClick) {
                    Text(stringResource(R.string.add_transaction))
                }
            }
        } else {
            Column {
                transactions.forEachIndexed { index, transaction ->
                    RecentTransactionRow(
                        transaction = transaction,
                        currency = currency,
                        onClick = onClick,
                    )
                    if (index < transactions.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = LocalSpacing.current.medium),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentTransactionRow(
    transaction: Transaction,
    currency: String,
    onClick: () -> Unit,
) {
    val (icon, iconColor, amountColor, signingBehaviour) = when (transaction.type) {
        TransactionType.INCOME -> Quadruple(
            R.drawable.ic_arrow_upward,
            MaterialTheme.colorScheme.tertiary,
            MaterialTheme.colorScheme.tertiary,
            SigningBehaviour.ALL,
        )
        TransactionType.EXPENSE -> Quadruple(
            R.drawable.ic_arrow_downward,
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.error,
            SigningBehaviour.NEGATIVE_ONLY,
        )
        TransactionType.TRANSFER -> Quadruple(
            R.drawable.ic_swap_horiz,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.onSurface,
            SigningBehaviour.NONE,
        )
    }
    val subtitle = listOfNotNull(
        transaction.categoryName?.takeIf { it.isNotBlank() },
        transaction.entityName?.takeIf { it.isNotBlank() },
        transaction.dateTimestamp.toLocalizedDisplayDate("dd MMM"),
    ).joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = LocalSpacing.current.medium,
                vertical = LocalSpacing.current.medium,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = iconColor.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.medium,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = iconColor,
            )
        }
        Spacer(modifier = Modifier.width(LocalSpacing.current.medium))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.description.ifBlank {
                    stringResource(R.string.no_description)
                },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(LocalSpacing.current.small))
        Text(
            text = transaction.amount.formatLocalizedCurrency(
                currency = transaction.currency ?: currency,
                signingBehaviour = signingBehaviour,
            ),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = amountColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)

@Composable
internal fun CurrencyAmount(
    value: FormattedCurrency,
    style: androidx.compose.ui.text.TextStyle,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val amountStyle = SpanStyle(fontWeight = FontWeight.SemiBold)
    val currencyStyle = SpanStyle(
        color = color.copy(alpha = 0.72f),
        fontWeight = FontWeight.Normal,
        fontSize = style.fontSize * 0.78f,
    )

    Text(
        text = value.toAnnotatedString(
            amountStyle = amountStyle,
            currencyStyle = currencyStyle,
        ),
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun FormattedCurrency.toAnnotatedString(
    amountStyle: SpanStyle,
    currencyStyle: SpanStyle,
): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < text.length) {
        val isCurrency = currencyRanges.any { index in it }
        var endIndex = index + 1
        while (
            endIndex < text.length &&
            currencyRanges.any { endIndex in it } == isCurrency
        ) {
            endIndex += 1
        }
        withStyle(if (isCurrency) currencyStyle else amountStyle) {
            append(text.substring(index, endIndex))
        }
        index = endIndex
    }
}

@Preview(device = Devices.PIXEL_6A, showBackground = true)
@Composable
@androidx.compose.material3.ExperimentalMaterial3Api
fun DashboardPreview() {
    AppTheme {
        DashboardContent(
            uiState = DashboardContract.MainState(),
        )
    }
}
