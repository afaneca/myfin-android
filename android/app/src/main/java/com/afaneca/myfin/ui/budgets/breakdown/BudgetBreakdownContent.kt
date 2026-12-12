package com.afaneca.myfin.ui.budgets.breakdown

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.Event
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.ItemDraft
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.MainState
import com.afaneca.myfin.ui.common.MFAmountInput
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.MFSecondaryButton
import com.afaneca.myfin.ui.common.MFTextButton
import com.afaneca.myfin.ui.common.MFTextInput
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency
import java.math.BigDecimal

/** Fits an amount in the thousands next to the currency code. */
private val AmountFieldWidth = 136.dp

/** The editor of the items one category's planned amount is split into. */
@Composable
fun BudgetBreakdownContent(
    uiState: MainState,
    currency: String,
    onEvent: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        when {
            uiState.budget != null -> BreakdownEditor(uiState = uiState, currency = currency, onEvent = onEvent)
            uiState.hasLoadFailed -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(LocalSpacing.current.medium),
                verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
            ) {
                Text(
                    text = stringResource(R.string.error_generic),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { onEvent(Event.Retry) }) { Text(stringResource(R.string.annual_retry)) }
            }
        }
    }
}

@Composable
private fun ColumnScope.BreakdownEditor(uiState: MainState, currency: String, onEvent: (Event) -> Unit) {
    val spacing = LocalSpacing.current
    var isConfirmingSingleAmount by rememberSaveable { mutableStateOf(false) }
    var shouldFocusNewItem by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.medium, vertical = spacing.small),
        verticalArrangement = Arrangement.spacedBy(spacing.medium),
    ) {
        Text(
            text = stringResource(
                if (uiState.showExpenses) R.string.budget_breakdown_help_expenses else R.string.budget_breakdown_help_income,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        uiState.items.forEachIndexed { index, item ->
            key(item.key) {
                BreakdownItemRow(
                    item = item,
                    currency = currency,
                    isEnabled = uiState.isEditable,
                    canMoveUp = index > 0,
                    canMoveDown = index < uiState.items.lastIndex,
                    canRemove = uiState.canRemoveItems,
                    requestsFocus = shouldFocusNewItem && index == uiState.items.lastIndex,
                    onFocusRequested = { shouldFocusNewItem = false },
                    onEvent = onEvent,
                )
            }
        }
        MFSecondaryButton(
            text = stringResource(R.string.budget_breakdown_add_item),
            isEnabled = uiState.isEditable,
            leadingIcon = { Icon(painter = painterResource(R.drawable.add_24), contentDescription = null) },
            onClick = {
                onEvent(Event.ItemAdded)
                shouldFocusNewItem = true
            },
        )
        TotalCard(total = uiState.total, itemCount = uiState.items.size, currency = currency)
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .padding(horizontal = spacing.medium, vertical = spacing.small),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        MFTextButton(
            text = stringResource(R.string.budget_breakdown_use_single_amount),
            modifier = Modifier.weight(3f),
            isEnabled = uiState.canUseSingleAmount,
            onClick = { isConfirmingSingleAmount = true },
        )
        MFPrimaryButton(
            text = stringResource(R.string.save),
            modifier = Modifier.weight(2f),
            isEnabled = uiState.canSave,
            onClick = { onEvent(Event.SaveClicked) },
        )
    }

    if (isConfirmingSingleAmount) {
        SingleAmountDialog(
            total = uiState.total,
            currency = currency,
            onDismiss = { isConfirmingSingleAmount = false },
            onConfirm = {
                isConfirmingSingleAmount = false
                onEvent(Event.SingleAmountConfirmed)
            },
        )
    }
}

@Composable
private fun BreakdownItemRow(
    item: ItemDraft,
    currency: String,
    isEnabled: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    requestsFocus: Boolean,
    onFocusRequested: () -> Unit,
    onEvent: (Event) -> Unit,
) {
    val nameFocus = remember { FocusRequester() }
    LaunchedEffect(requestsFocus) {
        if (requestsFocus) {
            nameFocus.requestFocus()
            onFocusRequested()
        }
    }
    val labelError = when {
        item.isLabelTooLong -> stringResource(
            R.string.budget_breakdown_item_name_too_long,
            BudgetBreakdownContract.MAX_LABEL_LENGTH,
        )
        item.isLabelTouched && item.isLabelMissing -> stringResource(R.string.budget_breakdown_item_name_missing)
        else -> null
    }
    val amountError = if (item.isAmountTouched && item.validAmount == null) {
        stringResource(R.string.budget_breakdown_item_amount_missing)
    } else {
        null
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
        verticalAlignment = Alignment.Top,
    ) {
        MFTextInput(
            modifier = Modifier
                .weight(1f)
                .focusRequester(nameFocus)
                .onFocusLost { onEvent(Event.LabelLeft(item.key)) },
            value = item.label,
            onValueChange = { onEvent(Event.LabelUpdated(item.key, it)) },
            label = stringResource(R.string.budget_breakdown_item_name),
            enabled = isEnabled,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            isError = labelError != null,
            supportingText = labelError?.let { { Text(it) } },
        )
        MFAmountInput(
            modifier = Modifier
                .width(AmountFieldWidth)
                .onFocusLost { onEvent(Event.AmountLeft(item.key)) },
            value = item.amount,
            currency = currency,
            onValueChange = { onEvent(Event.AmountUpdated(item.key, it)) },
            label = stringResource(R.string.budget_breakdown_item_amount),
            enabled = isEnabled,
            allowNegative = false,
            isError = amountError != null,
            supportingText = amountError?.let { { Text(it) } },
        )
        ItemMenu(
            itemKey = item.key,
            isEnabled = isEnabled,
            canMoveUp = canMoveUp,
            canMoveDown = canMoveDown,
            canRemove = canRemove,
            onEvent = onEvent,
            // Centred on the 56 dp fields, which start 8 dp down to leave room for their floating label.
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun ItemMenu(
    itemKey: Int,
    isEnabled: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onEvent: (Event) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }

    @Composable
    fun MenuItem(text: Int, icon: Int, enabled: Boolean, event: Event) {
        DropdownMenuItem(
            text = { Text(stringResource(text)) },
            leadingIcon = { Icon(painter = painterResource(icon), contentDescription = null) },
            enabled = enabled,
            onClick = {
                isExpanded = false
                onEvent(event)
            },
        )
    }

    // The box anchors the menu to its button.
    Box(modifier = modifier) {
        IconButton(onClick = { isExpanded = true }, enabled = isEnabled) {
            Icon(
                painter = painterResource(R.drawable.more_vert_24),
                contentDescription = stringResource(R.string.budget_breakdown_item_options),
            )
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            MenuItem(R.string.budget_breakdown_move_up, R.drawable.ic_arrow_upward, canMoveUp, Event.ItemMovedUp(itemKey))
            MenuItem(R.string.budget_breakdown_move_down, R.drawable.ic_arrow_downward, canMoveDown, Event.ItemMovedDown(itemKey))
            MenuItem(R.string.budget_breakdown_remove_item, R.drawable.close_24, canRemove, Event.ItemRemoved(itemKey))
        }
    }
}

@Composable
private fun TotalCard(total: BigDecimal, itemCount: Int, currency: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(LocalSpacing.current.medium),
            horizontalArrangement = Arrangement.spacedBy(LocalSpacing.current.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.budget_category_planned_amount),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = pluralStringResource(R.plurals.budget_breakdown_item_count, itemCount, itemCount),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                text = total.formatLocalizedCurrency(currency),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SingleAmountDialog(
    total: BigDecimal,
    currency: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.budget_breakdown_single_amount_title)) },
        text = {
            Text(
                stringResource(
                    R.string.budget_breakdown_single_amount_message,
                    total.formatLocalizedCurrency(currency),
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.budget_breakdown_single_amount_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Calls [onLost] when a field that had the focus loses it, but not when it first appears unfocused. */
@Composable
private fun Modifier.onFocusLost(onLost: () -> Unit): Modifier {
    var hadFocus by remember { mutableStateOf(false) }
    return onFocusChanged { state ->
        if (hadFocus && !state.isFocused) onLost()
        hadFocus = state.isFocused
    }
}

@Preview(name = "Light", showBackground = true, heightDp = 640)
@Preview(name = "Dark", showBackground = true, heightDp = 640, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BudgetBreakdownContentPreview() {
    AppTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            BudgetBreakdownContent(
                uiState = MainState(
                    budget = BudgetDetails(
                        month = 10,
                        year = 2026,
                        observations = null,
                        isOpen = true,
                        initialBalance = BigDecimal.ZERO,
                        essentialExpenses = BigDecimal.ZERO,
                        transactionCount = 0,
                        categories = emptyList(),
                    ),
                    items = listOf(
                        ItemDraft(key = 0, label = "Electricity", amount = "62.50"),
                        ItemDraft(key = 1, label = "Water", amount = "28"),
                        ItemDraft(key = 2, amount = "34.90", isLabelTouched = true),
                    ),
                ),
                currency = "EUR",
                onEvent = {},
            )
        }
    }
}
