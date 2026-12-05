package com.afaneca.myfin.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.BalanceDigest
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.ui.utils.FormattedCurrency
import com.afaneca.myfin.ui.utils.formatLocalizedCurrencyParts
import java.math.BigDecimal

@Composable
fun MFModalNavigationDrawer(
    modifier: Modifier = Modifier,
    drawerState: DrawerState,
    gesturesEnabled: Boolean = true,
    balanceDigest: BalanceDigest,
    onSettingsClicked: () -> Unit = {},
    onNetWorthClicked: () -> Unit,
    onOpFundsClicked: () -> Unit,
    onInvestingClicked: () -> Unit,
    onDebtClicked: () -> Unit,
    itemContent: @Composable (() -> Unit),
    footerContent: @Composable (() -> Unit)? = null,
    content: @Composable (() -> Unit),
) {
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(drawerState.targetValue) {
        if (drawerState.targetValue == DrawerValue.Open) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    ModalNavigationDrawer(
        modifier = modifier,
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp, vertical = 16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scrollState),
                    ) {
                        DrawerHeader(
                            netWorth = balanceDigest.netWorth,
                            opFunds = balanceDigest.operatingFunds,
                            investing = balanceDigest.investing,
                            debt = balanceDigest.debt,
                            currency = balanceDigest.currency,
                            onSettingsClicked = onSettingsClicked,
                            onNetWorthClicked = onNetWorthClicked,
                            onOpFundsClicked = onOpFundsClicked,
                            onInvestingClicked = onInvestingClicked,
                            onDebtClicked = onDebtClicked,
                        )
                        Spacer(modifier = Modifier.height(28.dp))
                        itemContent()
                    }
                    footerContent?.let {
                        Spacer(modifier = Modifier.height(12.dp))
                        it()
                    }
                }
            }
        },
    ) {
        content()
    }
}

@Composable
fun DrawerHeader(
    netWorth: BigDecimal,
    opFunds: BigDecimal,
    investing: BigDecimal,
    debt: BigDecimal,
    currency: String?,
    onSettingsClicked: () -> Unit = {},
    onNetWorthClicked: () -> Unit,
    onOpFundsClicked: () -> Unit,
    onInvestingClicked: () -> Unit,
    onDebtClicked: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colorResource(R.color.ic_launcher_background)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = ContentScale.Fit,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.drawer_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onSettingsClicked,
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            ) {
                Icon(
                    painter = painterResource(R.drawable.settings_24),
                    contentDescription = stringResource(R.string.settings),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        DrawerSummaryGrid(
            netWorth = netWorth,
            opFunds = opFunds,
            investing = investing,
            debt = debt,
            currency = currency,
            onNetWorthClicked = onNetWorthClicked,
            onOpFundsClicked = onOpFundsClicked,
            onInvestingClicked = onInvestingClicked,
            onDebtClicked = onDebtClicked,
        )
    }
}

@Composable
private fun DrawerSummaryGrid(
    netWorth: BigDecimal,
    opFunds: BigDecimal,
    investing: BigDecimal,
    debt: BigDecimal,
    currency: String?,
    onNetWorthClicked: () -> Unit,
    onOpFundsClicked: () -> Unit,
    onInvestingClicked: () -> Unit,
    onDebtClicked: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, dividerColor, shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
            ) {
                DrawerSummaryCell(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    icon = R.drawable.account_balance_wallet_24,
                    label = stringResource(R.string.net_worth),
                    value = netWorth.formatLocalizedCurrencyParts(currency),
                    onClick = onNetWorthClicked,
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(dividerColor),
                )
                DrawerSummaryCell(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    icon = R.drawable.business_24,
                    label = stringResource(R.string.operating_funds_short),
                    value = opFunds.formatLocalizedCurrencyParts(currency),
                    onClick = onOpFundsClicked,
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = dividerColor,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
            ) {
                DrawerSummaryCell(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    icon = R.drawable.auto_awesome_24,
                    label = stringResource(R.string.investing),
                    value = investing.formatLocalizedCurrencyParts(currency),
                    onClick = onInvestingClicked,
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(dividerColor),
                )
                DrawerSummaryCell(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    icon = R.drawable.sell_24,
                    label = stringResource(R.string.debt),
                    value = debt.formatLocalizedCurrencyParts(currency),
                    onClick = onDebtClicked,
                )
            }
        }
    }
}

@Composable
private fun DrawerSummaryCell(
    modifier: Modifier,
    @DrawableRes icon: Int,
    label: String,
    value: FormattedCurrency,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                painter = painterResource(R.drawable.expand_more_24),
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(-90f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DrawerCurrencyValue(value = value)
    }
}

@Composable
private fun DrawerCurrencyValue(value: FormattedCurrency) {
    val amountTextStyle = MaterialTheme.typography.titleMedium.copy(
        fontWeight = FontWeight.SemiBold,
    )
    val amountSpanStyle = SpanStyle(
        fontWeight = FontWeight.SemiBold,
    )
    val currencySpanStyle = SpanStyle(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Normal,
        fontSize = amountTextStyle.fontSize * 0.82f,
    )

    Text(
        text = value.toAnnotatedString(
            amountStyle = amountSpanStyle,
            currencyStyle = currencySpanStyle,
        ),
        style = amountTextStyle,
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

        withStyle(
            style = if (isCurrency) currencyStyle else amountStyle,
        ) {
            append(text.substring(index, endIndex))
        }
        index = endIndex
    }
}

@Composable
fun MFNavigationDrawerItem(
    label: String,
    @DrawableRes icon: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    contentColor: Color = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    },
    containerColor: Color = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        Color.Transparent
    },
    borderColor: Color = Color.Transparent,
) {
    val shape = MaterialTheme.shapes.large

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .border(1.dp, borderColor, shape),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (supportingText == null) 6.dp else 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        contentColor
                    },
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor,
                )
                supportingText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.72f),
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.expand_more_24),
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(-90f),
                tint = contentColor.copy(alpha = 0.75f),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MFModalNavigationDrawerPreview() {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Open)
    AppTheme(dynamicColor = false) {
        MFModalNavigationDrawer(
            drawerState = drawerState,
            itemContent = {
                MFNavigationDrawerItem(
                    label = "Dashboard",
                    icon = R.drawable.dashboard_24,
                    selected = true,
                    onClick = {},
                )
                Spacer(modifier = Modifier.height(8.dp))
                MFNavigationDrawerItem(
                    label = "Transactions",
                    icon = R.drawable.list_alt_24,
                    selected = false,
                    onClick = {},
                )
            },
            footerContent = {
                MFNavigationDrawerItem(
                    label = "Logout",
                    icon = R.drawable.logout_24,
                    selected = false,
                    onClick = {},
                    supportingText = "See you next time!",
                    contentColor = MaterialTheme.colorScheme.error,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                )
            },
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Main Content Area")
                }
            },
            balanceDigest = BalanceDigest(
                netWorth = 1000.toBigDecimal(),
                operatingFunds = 500.toBigDecimal(),
                investing = 200.toBigDecimal(),
                debt = 300.toBigDecimal(),
                currency = "USD",
            ),
            onSettingsClicked = {},
            onNetWorthClicked = {},
            onOpFundsClicked = {},
            onInvestingClicked = {},
            onDebtClicked = {},
        )
    }
}
