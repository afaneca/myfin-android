package com.afaneca.myfin.ui.goals.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.isPastDue
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.model.GoalFundingType
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.ui.accounts.accountIconResource
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.ColorGradientSwatch
import com.afaneca.myfin.ui.common.MFAmountInput
import com.afaneca.myfin.ui.common.MFBottomSheet
import com.afaneca.myfin.ui.common.MFHorizontalScrollRow
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.MFSecondaryButton
import com.afaneca.myfin.ui.common.MFSelectionBottomSheet
import com.afaneca.myfin.ui.common.MFTextInput
import com.afaneca.myfin.ui.common.goalIconForKey
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.common.normalizeAmountInput
import com.afaneca.myfin.ui.common.supportedGoalIconKeys
import com.afaneca.myfin.ui.goals.GoalColors
import com.afaneca.myfin.ui.goals.currencySymbol
import com.afaneca.myfin.ui.goals.goalColors
import com.afaneca.myfin.ui.goals.goalDueDay
import com.afaneca.myfin.ui.goals.goalOrdinal
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.colorGradientOptions
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import java.util.Calendar
import java.util.TimeZone

private val goalColorOptions = colorGradientOptions.filter { it.isNotBlank() }

@Composable
fun GoalEditorContent(
    uiState: GoalEditorContract.MainState,
    currency: String,
    modifier: Modifier = Modifier,
    onEvent: (GoalEditorContract.Event) -> Unit,
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current
    var isAppearanceSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isAccountPickerOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoading, uiState.isSaving) {
        loadingState.setLoading(uiState.isLoading || uiState.isSaving)
    }

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.medium, vertical = spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.medium),
        ) {
            NameRow(
                uiState = uiState,
                onPreviewClicked = { isAppearanceSheetOpen = true },
                onNameUpdated = { onEvent(GoalEditorContract.Event.NameUpdated(it)) },
            )
            MFTextInput(
                modifier = Modifier.fillMaxWidth(),
                value = uiState.description,
                onValueChange = { onEvent(GoalEditorContract.Event.DescriptionUpdated(it)) },
                label = stringResource(R.string.goals_description_optional),
                singleLine = false,
            )
            FormSection(title = stringResource(R.string.goals_target)) {
                TargetSection(uiState = uiState, currency = currency, onEvent = onEvent)
                PrioritySection(uiState = uiState, onEvent = onEvent)
            }
            FormSection(
                title = stringResource(R.string.goals_paid_from),
                subtitle = stringResource(R.string.goals_paid_from_subtitle),
            ) {
                PaidFromSection(
                    uiState = uiState,
                    currency = currency,
                    onEvent = onEvent,
                    onAddAccountClicked = { isAccountPickerOpen = true },
                )
            }
            Spacer(modifier = Modifier.height(spacing.small))
        }
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            MFPrimaryButton(
                text = stringResource(if (uiState.isEditing) R.string.save else R.string.goals_add_goal),
                isEnabled = uiState.isValid && !uiState.isSaving && !uiState.isLoading,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = spacing.medium, vertical = 12.dp),
                onClick = { onEvent(GoalEditorContract.Event.SaveClicked) },
            )
        }
    }

    if (isAppearanceSheetOpen && uiState.supportsAppearance) {
        AppearanceSheet(
            uiState = uiState,
            onDismiss = { isAppearanceSheetOpen = false },
            onEvent = onEvent,
        )
    }

    if (isAccountPickerOpen) {
        MFSelectionBottomSheet(
            title = stringResource(R.string.goals_choose_account),
            items = uiState.availableAccounts,
            selectedItems = emptyList(),
            itemLabel = { it.name },
            itemLeadingContent = { account -> AccountIcon(account) },
            itemSupportingContent = { account ->
                Text(stringResource(R.string.goals_balance, account.balance.formatLocalizedCurrency(currency)))
            },
            onSelectionChange = { selected ->
                selected.firstOrNull()?.let { onEvent(GoalEditorContract.Event.AccountAdded(it.id)) }
            },
            onDismissRequest = { isAccountPickerOpen = false },
        )
    }
}

/** A group of the form in the card that settings use, with its title inside, so groups stand apart. */
@Composable
private fun FormSection(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val spacing = LocalSpacing.current
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.medium),
            verticalArrangement = Arrangement.spacedBy(spacing.medium),
        ) {
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun GoalPreview(
    iconKey: String,
    colors: GoalColors,
    size: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.fill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = goalIconForKey(iconKey),
            contentDescription = null,
            tint = colors.content,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun NameRow(
    uiState: GoalEditorContract.MainState,
    onPreviewClicked: () -> Unit,
    onNameUpdated: (String) -> Unit,
) {
    val colors = goalColors(uiState.colorGradient)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .padding(end = 12.dp)
                .then(
                    if (uiState.supportsAppearance) {
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClickLabel = stringResource(R.string.goals_change_icon), onClick = onPreviewClicked)
                    } else {
                        Modifier
                    },
                ),
        ) {
            GoalPreview(iconKey = uiState.iconKey, colors = colors, size = 64.dp, iconSize = 32.dp)
            if (uiState.supportsAppearance) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.edit_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        MFTextInput(
            modifier = Modifier.weight(1f),
            value = uiState.name,
            onValueChange = onNameUpdated,
            label = stringResource(R.string.goals_name),
        )
    }
}

@Composable
private fun TargetSection(
    uiState: GoalEditorContract.MainState,
    currency: String,
    onEvent: (GoalEditorContract.Event) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MFAmountInput(
                modifier = Modifier.weight(1f),
                value = uiState.amount,
                currency = currency,
                allowNegative = false,
                label = stringResource(R.string.goals_amount),
                onValueChange = { onEvent(GoalEditorContract.Event.AmountUpdated(it)) },
            )
            DueDateField(
                modifier = Modifier.weight(1f),
                dueDate = uiState.dueDate,
                onDueDateUpdated = { onEvent(GoalEditorContract.Event.DueDateUpdated(it)) },
            )
        }
        val dueDate = uiState.dueDate
        val monthly = uiState.monthlyNeeded
        val helper = when {
            dueDate == null -> stringResource(R.string.goals_due_date_helper_empty)
            uiState.target.signum() <= 0 -> null
            monthly == null -> stringResource(R.string.goals_due_date_helper_covered)
            isPastDue(dueDate) -> stringResource(R.string.goals_due_date_helper_passed)
            else -> stringResource(
                R.string.goals_due_date_helper_monthly,
                monthly.formatLocalizedCurrency(currency, wholeUnits = true),
            )
        }
        helper?.let { HelperText(it) }
    }
}

@Composable
private fun HelperText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueDateField(
    dueDate: Long?,
    onDueDateUpdated: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isPickerOpen by remember { mutableStateOf(false) }
    Surface(
        onClick = { isPickerOpen = true },
        modifier = modifier.height(64.dp).padding(top = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.goals_due_date),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (dueDate != null) {
                    Text(text = goalDueDay(dueDate), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                }
            }
            if (dueDate != null) {
                IconButton(onClick = { onDueDateUpdated(null) }) {
                    Icon(
                        painter = painterResource(R.drawable.close_24),
                        contentDescription = stringResource(R.string.goals_due_date_clear),
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Icon(
                    painter = painterResource(R.drawable.calendar_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
        }
    }

    if (isPickerOpen) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dueDate?.let(::localDayToUtcMillis))
        DatePickerDialog(
            onDismissRequest = { isPickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDueDateUpdated(utcMillisToLocalDay(it)) }
                        isPickerOpen = false
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { isPickerOpen = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** A due date is saved as the start of the day in the phone's time zone, as the web app does. */
private fun utcMillisToLocalDay(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis / 1000
}

private fun localDayToUtcMillis(seconds: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = seconds * 1000 }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

@Composable
private fun PrioritySection(
    uiState: GoalEditorContract.MainState,
    onEvent: (GoalEditorContract.Event) -> Unit,
) {
    var isAboutOpen by rememberSaveable { mutableStateOf(false) }
    val hasPriority = uiState.priorityValue >= 1
    val rank = uiState.rank
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MFTextInput(
                modifier = Modifier.weight(1f),
                value = uiState.priority,
                onValueChange = { onEvent(GoalEditorContract.Event.PriorityUpdated(it)) },
                label = stringResource(R.string.goals_priority),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                trailingIcon = {
                    IconButton(onClick = { isAboutOpen = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.goals_priority_info))
                    }
                },
            )
            FilledTonalIconButton(
                onClick = { onEvent(GoalEditorContract.Event.PriorityDecreased) },
                enabled = uiState.priorityValue > 1,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.size(56.dp).padding(top = 8.dp),
            ) {
                Icon(imageVector = Icons.Filled.Remove, contentDescription = stringResource(R.string.goals_priority_decrease))
            }
            FilledTonalIconButton(
                onClick = { onEvent(GoalEditorContract.Event.PriorityIncreased) },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.size(56.dp).padding(top = 8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.add_24),
                    contentDescription = stringResource(R.string.goals_priority_increase),
                )
            }
        }
        HelperText(
            if (hasPriority) {
                stringResource(R.string.goals_priority_hint, goalOrdinal(rank.position), rank.total)
            } else {
                stringResource(R.string.goals_priority_hint_empty)
            },
        )
    }

    if (isAboutOpen) {
        AlertDialog(
            onDismissRequest = { isAboutOpen = false },
            title = { Text(stringResource(R.string.goals_priority)) },
            text = {
                Text(
                    if (hasPriority) {
                        stringResource(
                            R.string.goals_priority_about,
                            uiState.priorityValue,
                            goalOrdinal(rank.position),
                            rank.total,
                        )
                    } else {
                        stringResource(R.string.goals_priority_about_empty)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { isAboutOpen = false }) { Text(stringResource(R.string.annual_close)) }
            },
        )
    }
}

@Composable
private fun PaidFromSection(
    uiState: GoalEditorContract.MainState,
    currency: String,
    onEvent: (GoalEditorContract.Event) -> Unit,
    onAddAccountClicked: () -> Unit,
) {
    val spacing = LocalSpacing.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (uiState.funding.isEmpty()) {
            val outline = MaterialTheme.colorScheme.outline
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawRoundRect(
                            color = outline,
                            cornerRadius = CornerRadius(16.dp.toPx()),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                            ),
                        )
                    }
                    .padding(spacing.medium),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.goals_no_accounts_yet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                AddAccountButton(uiState = uiState, onClick = onAddAccountClicked)
            }
            return@Column
        }
        uiState.funding.forEach { row ->
            FundingRowCard(uiState = uiState, row = row, currency = currency, onEvent = onEvent)
        }
        AddAccountButton(uiState = uiState, onClick = onAddAccountClicked)
        CoverageCard(uiState = uiState, currency = currency)
    }
}

@Composable
private fun AddAccountButton(uiState: GoalEditorContract.MainState, onClick: () -> Unit) {
    if (uiState.accounts.isNotEmpty() && uiState.availableAccounts.isEmpty()) {
        HelperText(stringResource(R.string.goals_no_more_accounts))
        return
    }
    MFSecondaryButton(
        text = stringResource(R.string.goals_add_account),
        isEnabled = uiState.availableAccounts.isNotEmpty(),
        leadingIcon = { Icon(painter = painterResource(R.drawable.add_24), contentDescription = null) },
        onClick = onClick,
    )
}

@Composable
private fun AccountIcon(account: UserAccount?) {
    ColorGradientIcon(
        colorGradient = account?.colorGradient,
        iconRes = accountIconResource(account?.type ?: AccountType.UNKNOWN),
        contentDescription = null,
        modifier = Modifier.size(40.dp),
    )
}

@Composable
private fun FundingRowCard(
    uiState: GoalEditorContract.MainState,
    row: GoalEditorContract.FundingRow,
    currency: String,
    onEvent: (GoalEditorContract.Event) -> Unit,
) {
    val account = uiState.accountsById[row.accountId]
    val error = uiState.rowError(row)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccountIcon(account)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account?.name ?: stringResource(R.string.goals_account_fallback, row.accountId),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    account?.let {
                        Text(
                            text = stringResource(R.string.goals_balance, it.balance.formatLocalizedCurrency(currency)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = { onEvent(GoalEditorContract.Event.AccountRemoved(row.accountId)) }) {
                    Icon(
                        painter = painterResource(R.drawable.close_24),
                        contentDescription = stringResource(R.string.goals_remove_account),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val symbol = currencySymbol(currency)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.width(104.dp)) {
                    SegmentedButton(
                        selected = row.type == GoalFundingType.ABSOLUTE,
                        onClick = {
                            onEvent(GoalEditorContract.Event.FundingTypeUpdated(row.accountId, GoalFundingType.ABSOLUTE))
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {},
                        label = { Text(symbol, maxLines = 1) },
                    )
                    SegmentedButton(
                        selected = row.type == GoalFundingType.RELATIVE,
                        onClick = {
                            onEvent(GoalEditorContract.Event.FundingTypeUpdated(row.accountId, GoalFundingType.RELATIVE))
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {},
                        label = { Text("%", maxLines = 1) },
                    )
                }
                OutlinedTextField(
                    modifier = Modifier.weight(1f),
                    value = row.amount,
                    onValueChange = { value ->
                        onEvent(
                            GoalEditorContract.Event.FundingAmountUpdated(
                                row.accountId,
                                normalizeAmountInput(value, fractionDigits = 2, allowNegative = false),
                            ),
                        )
                    },
                    singleLine = true,
                    isError = error != null,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
                    suffix = {
                        Text(
                            text = if (row.type == GoalFundingType.RELATIVE) "%" else symbol,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.large,
                    colors = mfOutlinedTextFieldColors(),
                    label = {
                        Text(
                            stringResource(
                                if (row.type == GoalFundingType.RELATIVE) R.string.goals_funding_percent
                                else R.string.goals_funding_fixed,
                            ),
                            maxLines = 1,
                        )
                    },
                )
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = 64.dp)) {
                    Text(
                        text = stringResource(R.string.goals_gives),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = uiState.gives(row).formatLocalizedCurrency(currency, wholeUnits = true),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            error?.let {
                Text(
                    text = stringResource(it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun CoverageCard(uiState: GoalEditorContract.MainState, currency: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.goals_covers,
                        uiState.covered.formatLocalizedCurrency(currency, wholeUnits = true),
                        uiState.target.formatLocalizedCurrency(currency, wholeUnits = true),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${uiState.coveredPercent}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            LinearProgressIndicator(
                progress = { uiState.coveredPercent / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.18f),
                drawStopIndicator = {},
            )
            if (uiState.original?.isUnderfundedByPriority == true) {
                Text(
                    text = stringResource(R.string.goals_coverage_limited),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceSheet(
    uiState: GoalEditorContract.MainState,
    onDismiss: () -> Unit,
    onEvent: (GoalEditorContract.Event) -> Unit,
) {
    val spacing = LocalSpacing.current
    val colors = goalColors(uiState.colorGradient)
    var query by rememberSaveable { mutableStateOf("") }
    val icons = remember(query) {
        val normalized = query.trim()
        supportedGoalIconKeys.filter { normalized.isBlank() || it.replace('_', ' ').contains(normalized, ignoreCase = true) }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = { WindowInsets.safeDrawing.union(WindowInsets.ime) },
    ) {
        MFBottomSheet(
            title = stringResource(R.string.goals_icon_and_colour),
            onDismissClicked = onDismiss,
            modifier = Modifier.fillMaxHeight(0.9f),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = spacing.small),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GoalPreview(iconKey = uiState.iconKey, colors = colors, size = 88.dp, iconSize = 44.dp)
                if (uiState.name.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.name,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = spacing.medium),
                    )
                }
            }
            Text(
                text = stringResource(R.string.goals_colour),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.small),
            )
            MFHorizontalScrollRow(
                contentPadding = PaddingValues(horizontal = spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                goalColorOptions.forEach { option ->
                    ColorGradientSwatch(
                        colorGradient = option,
                        selected = uiState.colorGradient == option,
                        onClick = { onEvent(GoalEditorContract.Event.ColorSelected(option)) },
                    )
                }
            }
            Text(
                text = stringResource(R.string.goals_icon),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = spacing.medium, end = spacing.medium, top = spacing.medium),
            )
            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium, vertical = spacing.small),
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.goals_search_icons)) },
                leadingIcon = { Icon(painter = painterResource(R.drawable.search_24), contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = mfOutlinedTextFieldColors(),
            )
            if (icons.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.goals_no_icons),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = spacing.medium, vertical = spacing.small),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(icons, key = { it }) { key ->
                        val selected = key == uiState.iconKey
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .background(if (selected) colors.fill else MaterialTheme.colorScheme.surfaceContainerLow)
                                .clickable(onClickLabel = key.replace('_', ' ')) {
                                    onEvent(GoalEditorContract.Event.IconSelected(key))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = goalIconForKey(key),
                                contentDescription = key.replace('_', ' '),
                                tint = if (selected) colors.content else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
