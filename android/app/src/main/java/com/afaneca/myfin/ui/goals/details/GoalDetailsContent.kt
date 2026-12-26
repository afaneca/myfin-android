package com.afaneca.myfin.ui.goals.details

import androidx.compose.foundation.background
import com.afaneca.myfin.domain.model.progressFraction
import com.afaneca.myfin.domain.model.nextMilestone
import com.afaneca.myfin.domain.model.isMilestoneReached
import com.afaneca.myfin.domain.model.goalMilestones
import com.afaneca.myfin.domain.model.amountToMilestone
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
            Row(modifier = Modifier.windowInsetsPadding(headerInsets).padding(spacing.extraSmall)) {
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
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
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
                .windowInsetsPadding(headerInsets)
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
                MilestoneTrack(goal = goal, colors = colors, currency = currency)
            }
        }
    }
}

/** The tinted header runs edge to edge; its content stays clear of the status bar, the cutout and side navigation bars. */
private val headerInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

private val trackInset = 12.dp
private val pointSize = 28.dp
private val labelWidth = 56.dp

/**
 * Where the filled part of the milestone track ends, from the track start, for [progress] (0 to 1).
 * Points sit at each milestone's share of [trackWidth]. Between two points the fill grows with the progress made in
 * that stretch, but stops [gap] before the edge of the next point, so a point only looks reached once it is.
 */
internal fun milestoneFillPosition(progress: Float, trackWidth: Float, pointRadius: Float, gap: Float): Float {
    var previousMilestone = 0f
    var previousX = 0f
    goalMilestones.forEachIndexed { index, milestone ->
        val share = milestone / 100f
        val x = trackWidth * share
        if (progress < share) {
            val start = if (index == 0) 0f else previousX + pointRadius
            val end = (x - pointRadius - gap).coerceAtLeast(start)
            val within = (progress - previousMilestone) / (share - previousMilestone)
            return start + (end - start) * within.coerceIn(0f, 1f)
        }
        previousMilestone = share
        previousX = x
    }
    return trackWidth
}

@Composable
private fun MilestoneTrack(goal: Goal, colors: GoalColors, currency: String) {
    val progress = progressFraction(goal.currentlyFundedAmount, goal.amount)
    val next = nextMilestone(goal.currentlyFundedAmount, goal.amount)
    val onMilestone = goalMilestones.any { progress == it / 100f }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val trackWidth = maxWidth - trackInset * 2
            val fillEnd = with(density) {
                milestoneFillPosition(
                    progress = progress,
                    trackWidth = trackWidth.toPx(),
                    pointRadius = (pointSize / 2).toPx(),
                    gap = 4.dp.toPx(),
                ).toDp()
            }
            Box(modifier = Modifier.fillMaxWidth().height(pointSize)) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(horizontal = trackInset)
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(colors.content.copy(alpha = 0.18f), CircleShape),
                )
                if (fillEnd > 0.dp) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = trackInset)
                            .width(fillEnd)
                            .height(6.dp)
                            .background(colors.content, CircleShape),
                    )
                }
                if (progress > 0f && progress < 1f && !onMilestone) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = trackInset + fillEnd - 9.dp)
                            .size(18.dp)
                            .background(colors.container, CircleShape)
                            .padding(3.dp)
                            .background(colors.content, CircleShape),
                    )
                }
            }
            goalMilestones.forEach { milestone ->
                val reached = isMilestoneReached(goal.currentlyFundedAmount, goal.amount, milestone)
                MilestonePoint(
                    milestone = milestone,
                    reached = reached,
                    isNext = milestone == next,
                    colors = colors,
                    modifier = Modifier.offset(x = trackInset + trackWidth * (milestone / 100f) - labelWidth / 2),
                )
            }
        }
        Text(
            text = if (next == null) {
                stringResource(R.string.goals_milestone_done)
            } else {
                stringResource(
                    R.string.goals_milestone_to_go,
                    amountToMilestone(goal.currentlyFundedAmount, goal.amount, next)
                        .formatLocalizedCurrency(currency, wholeUnits = true),
                    next,
                )
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.content,
        )
    }
}

@Composable
private fun MilestonePoint(
    milestone: Int,
    reached: Boolean,
    isNext: Boolean,
    colors: GoalColors,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        if (reached) R.string.goals_milestone_reached else R.string.goals_milestone_not_reached,
        milestone,
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .width(labelWidth)
            .semantics(mergeDescendants = true) { contentDescription = description },
    ) {
        val circle = when {
            reached -> Modifier.background(colors.content, CircleShape)
            isNext -> Modifier
                .background(colors.container, CircleShape)
                .border(2.5.dp, colors.content, CircleShape)
            else -> Modifier
                .background(colors.container.copy(alpha = 0.92f), CircleShape)
                .border(2.dp, colors.content.copy(alpha = 0.35f), CircleShape)
        }
        Box(modifier = Modifier.size(pointSize).then(circle), contentAlignment = Alignment.Center) {
            if (reached) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = colors.container,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = "$milestone%",
            fontSize = 12.sp,
            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
            // Later milestones are lighter, but no lighter than captions, so they still read on every goal colour.
            color = if (reached || isNext) colors.content else colors.content.copy(alpha = GOAL_SECONDARY_ALPHA),
        )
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
