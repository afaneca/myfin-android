package com.afaneca.myfin.ui.goals.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LowPriority
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.model.Goal
import com.afaneca.myfin.domain.model.GoalFundingType
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.domain.model.isPastDue
import com.afaneca.myfin.domain.model.monthlyAmountNeeded
import com.afaneca.myfin.ui.accounts.accountIconResource
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.goals.GoalColors
import com.afaneca.myfin.ui.goals.GOAL_SECONDARY_ALPHA
import com.afaneca.myfin.ui.goals.GoalIconCircle
import com.afaneca.myfin.ui.goals.accountName
import com.afaneca.myfin.ui.goals.goalColors
import com.afaneca.myfin.ui.goals.goalDueMonth
import com.afaneca.myfin.ui.goals.goalFill
import com.afaneca.myfin.ui.goals.toPercentLabel
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency

private val milestones = listOf(25, 50, 75, 100)

@Composable
fun GoalDetailsContent(
    uiState: GoalDetailsContract.MainState,
    currency: String,
    modifier: Modifier = Modifier,
    onBackClicked: () -> Unit,
    onEditClicked: () -> Unit,
    onArchiveToggled: () -> Unit,
    onDeleteClicked: () -> Unit,
) {
    val loadingState = LocalLoadingState.current
    LaunchedEffect(uiState.isLoading, uiState.isMutating) {
        loadingState.setLoading(uiState.isLoading || uiState.isMutating)
    }
    val goal = uiState.goal
    val spacing = LocalSpacing.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        if (goal == null) {
            Row(modifier = Modifier.statusBarsPadding().padding(spacing.extraSmall)) {
                IconButton(onClick = onBackClicked) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back_24),
                        contentDescription = stringResource(R.string.go_back),
                    )
                }
            }
            return@Column
        }
        val colors = goalColors(goal.displayColorGradient)
        GoalDetailsHeader(
            goal = goal,
            colors = colors,
            currency = currency,
            isMutating = uiState.isMutating,
            onBackClicked = onBackClicked,
            onEditClicked = onEditClicked,
            onArchiveToggled = onArchiveToggled,
            onDeleteClicked = onDeleteClicked,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.medium)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            goal.dueDate?.let { dueDate -> DueDateCard(goal = goal, dueDate = dueDate, currency = currency) }
            uiState.priorityShortfall?.let { shortfall ->
                PriorityShortfallCard(shortfall = shortfall, currency = currency)
            }
            Text(
                text = stringResource(R.string.goals_paid_from),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = spacing.small),
            )
            PaidFromCard(goal = goal, accounts = uiState.accounts, currency = currency)
        }
    }
}

/** The due date the user set, and what it takes to meet it, as two separate facts. */
@Composable
private fun DueDateCard(goal: Goal, dueDate: Long, currency: String) {
    val monthly = monthlyAmountNeeded(goal.remainingAmount, dueDate)
    val status = when {
        goal.isFunded || monthly == null -> stringResource(R.string.goals_due_funded)
        isPastDue(dueDate) -> stringResource(R.string.goals_due_passed)
        else -> stringResource(
            R.string.goals_monthly_needed,
            monthly.formatLocalizedCurrency(currency, wholeUnits = true),
        )
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.goals_due_on, goalDueMonth(dueDate, alwaysWithYear = true)),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GoalDetailsHeader(
    goal: Goal,
    colors: GoalColors,
    currency: String,
    isMutating: Boolean,
    onBackClicked: () -> Unit,
    onEditClicked: () -> Unit,
    onArchiveToggled: () -> Unit,
    onDeleteClicked: () -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(colors.container)
            .goalFill(goal.progressPercent / 100f, colors.fill),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBackClicked) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_back_24),
                        contentDescription = stringResource(R.string.go_back),
                        tint = colors.content,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onEditClicked, enabled = !isMutating) {
                    Icon(
                        painter = painterResource(R.drawable.edit_24),
                        contentDescription = stringResource(R.string.edit),
                        tint = colors.content,
                    )
                }
                Box {
                    IconButton(onClick = { isMenuOpen = true }, enabled = !isMutating) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert_24),
                            contentDescription = stringResource(R.string.goals_more_options),
                            tint = colors.content,
                        )
                    }
                    DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(if (goal.isArchived) R.string.goals_unarchive else R.string.goals_archive))
                            },
                            onClick = {
                                isMenuOpen = false
                                onArchiveToggled()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.goals_delete)) },
                            onClick = {
                                isMenuOpen = false
                                onDeleteClicked()
                            },
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoalIconCircle(iconKey = goal.displayIconKey, colors = colors, size = 56.dp, iconSize = 30.dp)
                    if (goal.isArchived) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(shape = CircleShape, color = colors.iconBackground) {
                            Text(
                                text = stringResource(R.string.goals_archived_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.content,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = goal.name,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                )
                if (goal.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = goal.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.content.copy(alpha = GOAL_SECONDARY_ALPHA),
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = goal.currentlyFundedAmount.formatLocalizedCurrency(currency, wholeUnits = true),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.content,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.goals_of_target,
                            goal.amount.formatLocalizedCurrency(currency, wholeUnits = true),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.content.copy(alpha = GOAL_SECONDARY_ALPHA),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                MilestoneDots(progress = goal.progressPercent, colors = colors)
            }
        }
    }
}

@Composable
private fun MilestoneDots(progress: Int, colors: GoalColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        milestones.forEach { milestone ->
            val reached = progress >= milestone
            val description = stringResource(
                if (reached) R.string.goals_milestone_reached else R.string.goals_milestone_not_reached,
                milestone,
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description },
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .then(
                            if (reached) {
                                Modifier.background(colors.content, CircleShape)
                            } else {
                                Modifier.drawBehind {
                                    val stroke = 2.dp.toPx()
                                    drawRoundRect(
                                        color = colors.content,
                                        cornerRadius = CornerRadius(size.minDimension / 2),
                                        style = Stroke(
                                            width = stroke,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                                        ),
                                    )
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (reached) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.container,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$milestone%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.content,
                )
            }
        }
    }
}

@Composable
private fun PriorityShortfallCard(shortfall: GoalDetailsContract.PriorityShortfall, currency: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Icon(
                imageVector = Icons.Filled.LowPriority,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(
                    if (shortfall.accountCount == 1) R.string.goals_priority_limited_one
                    else R.string.goals_priority_limited_many,
                    shortfall.gets.formatLocalizedCurrency(currency),
                    shortfall.configured.formatLocalizedCurrency(currency),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PaidFromCard(goal: Goal, accounts: Map<Int, UserAccount>, currency: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        if (goal.fundingAccounts.isEmpty()) {
            Text(
                text = stringResource(R.string.goals_no_funding_accounts),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
            return@Surface
        }
        Column {
            goal.fundingAccounts.forEachIndexed { index, funding ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val account = accounts[funding.accountId]
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColorGradientIcon(
                        colorGradient = account?.colorGradient,
                        iconRes = accountIconResource(account?.type ?: AccountType.UNKNOWN),
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = accountName(funding.accountId, accounts),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = when (funding.type) {
                                GoalFundingType.RELATIVE -> stringResource(
                                    R.string.goals_share_of_balance,
                                    funding.amount.toPercentLabel(),
                                )
                                GoalFundingType.ABSOLUTE -> stringResource(
                                    R.string.goals_fixed_amount,
                                    funding.amount.formatLocalizedCurrency(currency),
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = funding.currentFunding.formatLocalizedCurrency(currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
