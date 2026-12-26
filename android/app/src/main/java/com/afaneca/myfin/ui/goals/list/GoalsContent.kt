package com.afaneca.myfin.ui.goals.list

import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.GoalUnallocatedFunding
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.domain.model.isPastDue
import com.afaneca.myfin.domain.model.monthlyAmountNeeded
import com.afaneca.myfin.ui.accounts.accountIconResource
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.MFBottomSheet
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.goals.GoalPill
import com.afaneca.myfin.ui.goals.GOAL_SECONDARY_ALPHA
import com.afaneca.myfin.ui.goals.GoalIconCircle
import com.afaneca.myfin.ui.goals.accountName
import com.afaneca.myfin.ui.goals.goalColors
import com.afaneca.myfin.ui.goals.goalDueMonth
import com.afaneca.myfin.ui.goals.goalFill
import com.afaneca.myfin.ui.goals.joinWithAnd
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency

@Composable
fun GoalsContent(
    uiState: GoalsContract.MainState,
    currency: String,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit,
    onQueryUpdated: (String) -> Unit,
    onClearQueryClicked: () -> Unit,
    onGoalClicked: (Goal) -> Unit,
    onAddGoalClicked: () -> Unit,
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current
    var isUnallocatedSheetOpen by rememberSaveable { mutableStateOf(false) }
    val overview = uiState.overview
    val goals = uiState.visibleGoals
    val hasNoGoals = overview != null && uiState.goals.isEmpty()

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (hasNoGoals && !uiState.showArchived) {
                GoalsEmptyState(onAddGoalClicked = onAddGoalClicked)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = spacing.medium,
                        end = spacing.medium,
                        top = spacing.small,
                        bottom = 96.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (uiState.isSearchOpen) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            GoalsSearchField(
                                query = uiState.query,
                                onQueryUpdated = onQueryUpdated,
                                onClearQueryClicked = onClearQueryClicked,
                            )
                        }
                    }
                    if (overview != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            if (uiState.showArchived) {
                                Text(
                                    text = stringResource(R.string.goals_archived_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(vertical = spacing.small),
                                )
                            } else {
                                GoalsSummaryLine(uiState = uiState, currency = currency)
                            }
                        }
                    }
                    if (overview != null && goals.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(
                                    if (uiState.query.isNotBlank()) R.string.goals_no_search_results
                                    else R.string.goals_archived_empty,
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = spacing.larger1),
                            )
                        }
                    }
                    items(goals, key = { it.id }) { goal ->
                        GoalTile(goal = goal, currency = currency, onClick = { onGoalClicked(goal) })
                    }
                    if (overview != null && !uiState.showArchived &&
                        overview.unallocatedTotal.signum() > 0 && uiState.query.isBlank()
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            UnallocatedRow(
                                total = overview.unallocatedTotal,
                                accounts = overview.unallocatedAccounts,
                                accountsById = uiState.accounts,
                                currency = currency,
                                onClick = { isUnallocatedSheetOpen = true },
                            )
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                    }
                }
            }
        }

        if (!hasNoGoals && !uiState.showArchived) {
            ExtendedFloatingActionButton(
                onClick = onAddGoalClicked,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(spacing.medium),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = { Icon(painter = painterResource(R.drawable.add_24), contentDescription = null) },
                text = { Text(stringResource(R.string.goals_new)) },
            )
        }
    }

    if (isUnallocatedSheetOpen && overview != null) {
        UnallocatedSheet(
            total = overview.unallocatedTotal,
            accounts = overview.unallocatedAccounts,
            accountsById = uiState.accounts,
            currency = currency,
            onDismiss = { isUnallocatedSheetOpen = false },
        )
    }
}

@Composable
private fun GoalsSearchField(
    query: String,
    onQueryUpdated: (String) -> Unit,
    onClearQueryClicked: () -> Unit,
) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = query,
        onValueChange = onQueryUpdated,
        placeholder = { Text(stringResource(R.string.goals_search)) },
        leadingIcon = { Icon(painter = painterResource(R.drawable.search_24), contentDescription = null) },
        trailingIcon = {
            if (query.isNotBlank()) {
                IconButton(onClick = onClearQueryClicked) {
                    Icon(
                        painter = painterResource(R.drawable.close_24),
                        contentDescription = stringResource(R.string.cancel),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        colors = mfOutlinedTextFieldColors(),
    )
}

@Composable
private fun GoalsSummaryLine(uiState: GoalsContract.MainState, currency: String) {
    val amount = uiState.savedTotal.formatLocalizedCurrency(currency, wholeUnits = true)
    val count = uiState.goals.size
    val caption = pluralStringResource(R.plurals.goals_saved_toward, count, count)
    val amountStyle = MaterialTheme.typography.headlineMedium
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontSize = amountStyle.fontSize,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            ) { append(amount) }
            append(" ")
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(caption) }
        },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(vertical = LocalSpacing.current.small),
    )
}

@Composable
internal fun GoalTile(goal: Goal, currency: String, onClick: () -> Unit) {
    val colors = goalColors(goal.displayColorGradient)
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.container)
            .goalFill(goal.progressPercent / 100f, colors.fill)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        // The name sits at the bottom of the tile; the icon and the progress pill at the top.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 152.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                GoalIconCircle(iconKey = goal.displayIconKey, colors = colors)
                Spacer(modifier = Modifier.weight(1f))
                if (!goal.isFunded) GoalPill(text = "${goal.progressPercent}%", colors = colors)
            }
            Column(
                modifier = Modifier.padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (goal.isFunded) {
                    GoalPill(
                        text = stringResource(R.string.goals_done),
                        colors = colors,
                        icon = Icons.Filled.EmojiEvents,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                Text(
                    text = goal.name,
                    fontSize = 18.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color = colors.content,
                )
                Text(
                    text = goalTileCaption(goal, currency),
                    fontSize = 13.sp,
                    color = colors.content.copy(alpha = GOAL_SECONDARY_ALPHA),
                )
            }
        }
    }
}

@Composable
private fun goalTileCaption(goal: Goal, currency: String): String {
    val dueDate = goal.dueDate
    val monthly = if (dueDate != null && !goal.isFunded && !isPastDue(dueDate)) {
        monthlyAmountNeeded(goal.remainingAmount, dueDate)
    } else {
        null
    }
    return if (monthly != null && dueDate != null) {
        stringResource(
            R.string.goals_monthly_to,
            monthly.formatLocalizedCurrency(currency, wholeUnits = true),
            goalDueMonth(dueDate, alwaysWithYear = true, short = true),
        )
    } else {
        stringResource(
            R.string.goals_funded_of,
            goal.currentlyFundedAmount.formatLocalizedCurrency(currency, wholeUnits = true),
            goal.amount.formatLocalizedCurrency(currency, wholeUnits = true),
        )
    }
}

@Composable
private fun UnallocatedRow(
    total: java.math.BigDecimal,
    accounts: List<GoalUnallocatedFunding>,
    accountsById: Map<Int, UserAccount>,
    currency: String,
    onClick: () -> Unit,
) {
    val names = accounts.map { accountName(it.accountId, accountsById) }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = LocalSpacing.current.small),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.account_balance_wallet_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.goals_not_in_any_goal,
                        total.formatLocalizedCurrency(currency, wholeUnits = true),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (names.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.goals_unallocated_in, joinWithAnd(names)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.expand_more_24),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(-90f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnallocatedSheet(
    total: java.math.BigDecimal,
    accounts: List<GoalUnallocatedFunding>,
    accountsById: Map<Int, UserAccount>,
    currency: String,
    onDismiss: () -> Unit,
) {
    val spacing = LocalSpacing.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = { WindowInsets.safeDrawing.union(WindowInsets.ime) },
    ) {
        MFBottomSheet(
            title = stringResource(R.string.goals_unallocated_title),
            onDismissClicked = onDismiss,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.medium)
                    .padding(bottom = spacing.medium),
                verticalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                Text(
                    text = stringResource(R.string.goals_unallocated_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(spacing.extraSmall))
                accounts.forEach { item ->
                    val account = accountsById[item.accountId]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.extraSmall),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ColorGradientIcon(
                            colorGradient = account?.colorGradient,
                            iconRes = accountIconResource(account?.type ?: com.afaneca.myfin.domain.model.AccountType.UNKNOWN),
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = accountName(item.accountId, accountsById),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            account?.let {
                                Text(
                                    text = stringResource(
                                        R.string.goals_balance,
                                        it.balance.formatLocalizedCurrency(currency),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = item.amount.formatLocalizedCurrency(currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = spacing.small),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.goals_total),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = total.formatLocalizedCurrency(currency),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsEmptyState(onAddGoalClicked: () -> Unit) {
    val spacing = LocalSpacing.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.large),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.goals_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.small))
        Text(
            text = stringResource(R.string.goals_empty_message),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(spacing.large))
        MFPrimaryButton(text = stringResource(R.string.goals_new), onClick = onAddGoalClicked)
    }
}
