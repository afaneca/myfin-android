package com.afaneca.myfin.ui.transactions.add

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.model.Category
import com.afaneca.myfin.domain.model.Entity
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.MFSelectionField
import com.afaneca.myfin.ui.common.MFSecondaryButton
import com.afaneca.myfin.ui.theme.AppTheme
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.toDisplayDate
import java.math.BigDecimal
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionContent(
    uiState: AddTransactionContract.MainState,
    modifier: Modifier = Modifier,
    onTypeUpdated: (TransactionType) -> Unit,
    onDismissClicked: () -> Unit,
    onDateUpdated: (Long) -> Unit,
    onAmountUpdated: (BigDecimal?) -> Unit,
    onAccountFromUpdated: (UserAccount?) -> Unit,
    onAccountToUpdated: (UserAccount?) -> Unit,
    onCategoryUpdated: (Category?) -> Unit,
    onEntityUpdated: (Entity?) -> Unit,
    onDescriptionUpdated: (String) -> Unit,
    onIsEssentialUpdated: (Boolean) -> Unit,
    onAutoCategorizeClicked: () -> Unit,
    onSaveClicked: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val amountBringIntoViewRequester = remember { BringIntoViewRequester() }
    val descriptionBringIntoViewRequester = remember { BringIntoViewRequester() }

    var amountInput by rememberSaveable {
        mutableStateOf(uiState.amount?.toPlainString().orEmpty())
    }
    var descriptionInput by rememberSaveable {
        mutableStateOf(uiState.description.orEmpty())
    }

    val parsedAmount = parseAmount(amountInput)
    val isAmountInvalid = amountInput.isNotBlank() &&
        (parsedAmount == null || parsedAmount <= BigDecimal.ZERO)
    val isAutoCategorizeVisible = descriptionInput.isNotBlank()
    val isAutoCategorizeEnabled = !uiState.isLoadingAutoCategorization &&
        parsedAmount != null &&
        parsedAmount > BigDecimal.ZERO

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        SheetHeader(
            type = uiState.type,
            onDismissClicked = onDismissClicked,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TransactionTypeInput(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 12.dp),
                selectedType = uiState.type,
                onTypeSelected = onTypeUpdated,
            )

            AnimatedVisibility(
                visible = uiState.isLoadingFormData,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50)),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.amount),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    OutlinedTextField(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .bringIntoViewRequester(amountBringIntoViewRequester)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch { amountBringIntoViewRequester.bringIntoView() }
                                }
                            },
                        value = amountInput,
                        onValueChange = { input ->
                            amountInput = input
                            onAmountUpdated(parseAmount(input))
                        },
                        placeholder = { Text("0.00") },
                        leadingIcon = {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.account_balance_wallet_24),
                                    contentDescription = null,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        suffix = {
                            Text(
                                text = uiState.currency,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        isError = isAmountInvalid,
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.date),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    TransactionDateInput(
                        modifier = Modifier.fillMaxWidth(),
                        selectedDate = uiState.date,
                        onDateSelected = onDateUpdated,
                    )
                }
            }
            AnimatedVisibility(
                visible = isAmountInvalid,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text(
                    text = stringResource(R.string.error_invalid_amount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            AnimatedVisibility(visible = uiState.isAccountFromVisible || uiState.isAccountToVisible) {
                FormSection(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    title = stringResource(R.string.accounts),
                ) {
                    GroupedFields {
                        if (uiState.isAccountFromVisible) {
                            MFSelectionField(
                                label = stringResource(R.string.transactions_sender_account),
                                placeholder = stringResource(R.string.select_account),
                                leadingIconRes = R.drawable.account_balance_wallet_24,
                                selectedItems = listOfNotNull(uiState.accountFrom),
                                items = uiState.availableAccounts,
                                itemLabel = { it.name },
                                onSelectionChange = { onAccountFromUpdated(it.firstOrNull()) },
                                shape = RoundedCornerShape(0.dp),
                                showBorder = false,
                            )
                        }
                        if (uiState.isAccountFromVisible && uiState.isAccountToVisible) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = 10.dp),
                            )
                        }
                        if (uiState.isAccountToVisible) {
                            MFSelectionField(
                                label = stringResource(R.string.transactions_destination_account),
                                placeholder = stringResource(R.string.select_account),
                                leadingIconRes = R.drawable.account_balance_wallet_24,
                                selectedItems = listOfNotNull(uiState.accountTo),
                                items = uiState.availableAccounts,
                                itemLabel = { it.name },
                                onSelectionChange = { onAccountToUpdated(it.firstOrNull()) },
                                shape = RoundedCornerShape(0.dp),
                                showBorder = false,
                            )
                        }
                    }
                }
            }

            FormSection(
                modifier = Modifier.padding(horizontal = 12.dp),
                title = stringResource(R.string.details),
            ) {
                GroupedFields {
                    MFSelectionField(
                        label = stringResource(R.string.category),
                        placeholder = stringResource(R.string.select_category),
                        leadingIconRes = R.drawable.sell_24,
                        selectedItems = listOfNotNull(uiState.category),
                        items = uiState.availableCategories,
                        itemLabel = { it.name.orEmpty() },
                        onSelectionChange = { onCategoryUpdated(it.firstOrNull()) },
                        shape = RoundedCornerShape(0.dp),
                        showBorder = false,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    MFSelectionField(
                        label = stringResource(R.string.entity),
                        placeholder = stringResource(R.string.select_entity),
                        leadingIconRes = R.drawable.business_24,
                        selectedItems = listOfNotNull(uiState.entity),
                        items = uiState.availableEntities,
                        itemLabel = { it.name.orEmpty() },
                        onSelectionChange = { onEntityUpdated(it.firstOrNull()) },
                        shape = RoundedCornerShape(0.dp),
                        showBorder = false,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    TransactionDescriptionInput(
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(descriptionBringIntoViewRequester)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch { descriptionBringIntoViewRequester.bringIntoView() }
                                }
                            },
                        value = descriptionInput,
                        onValueChange = { input ->
                            descriptionInput = input
                            onDescriptionUpdated(input)
                        },
                        shape = RoundedCornerShape(0.dp),
                        showBorder = false,
                    )
                }

                AnimatedVisibility(visible = isAutoCategorizeVisible) {
                    MFSecondaryButton(
                        text = stringResource(
                            if (uiState.isLoadingAutoCategorization) {
                                R.string.auto_categorize_loading
                            } else {
                                R.string.auto_categorize
                            },
                        ),
                        isEnabled = isAutoCategorizeEnabled,
                        leadingIcon = {
                            if (uiState.isLoadingAutoCategorization) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.auto_awesome_24),
                                    contentDescription = null,
                                )
                            }
                        },
                        onClick = onAutoCategorizeClicked,
                    )
                }
            }

            AnimatedVisibility(visible = uiState.type == TransactionType.EXPENSE) {
                EssentialToggle(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    checked = uiState.isEssential,
                    onCheckedChange = onIsEssentialUpdated,
                )
            }

            Spacer(modifier = Modifier.height(spacing.small))
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 12.dp,
                    vertical = 8.dp,
                )
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(visible = uiState.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50)),
                )
            }
            MFPrimaryButton(
                text = stringResource(R.string.save),
                isEnabled = uiState.isSubmitButtonEnabled && !uiState.isLoading,
                onClick = onSaveClicked,
            )
        }
    }
}

@Composable
private fun SheetHeader(
    type: TransactionType?,
    onDismissClicked: () -> Unit,
) {
    val accentColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.add_transaction),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = when (type) {
                    TransactionType.INCOME -> stringResource(R.string.transaction_type_income)
                    TransactionType.EXPENSE -> stringResource(R.string.transaction_type_expense)
                    TransactionType.TRANSFER -> stringResource(R.string.transaction_type_transfer)
                    null -> stringResource(R.string.transaction_type_expense)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = accentColor,
            )
        }
        Surface(
            onClick = onDismissClicked,
            modifier = Modifier.size(44.dp),
            shape = androidx.compose.foundation.shape.CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Icon(
                painter = painterResource(R.drawable.close_24),
                contentDescription = stringResource(R.string.cancel),
                modifier = Modifier.padding(13.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDateInput(
    selectedDate: Long?,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Surface(
        onClick = { showDatePicker = true },
        modifier = modifier.height(64.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    painter = painterResource(R.drawable.calendar_24),
                    contentDescription = null,
                    modifier = Modifier.padding(8.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedDate?.toDisplayDate().orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                selectedDate?.let { date ->
                    Text(
                        text = date.toDisplayDate("EEEE"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = (selectedDate ?: (System.currentTimeMillis() / 1000)) * 1000
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(millis / 1000)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun TransactionDescriptionInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    showBorder: Boolean = true,
) {
    Surface(
        modifier = modifier.heightIn(min = 64.dp),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (showBorder) {
            androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    painter = painterResource(R.drawable.notes_24),
                    contentDescription = null,
                    modifier = Modifier.padding(9.dp),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                minLines = 1,
                maxLines = 3,
                decorationBox = { innerTextField ->
                    Column {
                        Text(
                            text = stringResource(R.string.description),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Box {
                            if (value.isBlank()) {
                                Text(
                                    text = stringResource(R.string.add_note_optional),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            innerTextField()
                        }
                    }
                },
            )
        }
    }
}


@Composable
private fun EssentialToggle(
    modifier: Modifier = Modifier,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colorAnimationSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 300)
    val containerColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = colorAnimationSpec,
        label = "essentialContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = colorAnimationSpec,
        label = "essentialContentColor",
    )
    val supportingColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = colorAnimationSpec,
        label = "essentialSupportingColor",
    )
    val iconColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        animationSpec = colorAnimationSpec,
        label = "essentialIconColor",
    )
    val iconContainerColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = colorAnimationSpec,
        label = "essentialIconContainerColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = colorAnimationSpec,
        label = "essentialBorderColor",
    )
    val tonalElevation by animateDpAsState(
        targetValue = if (checked) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = 300),
        label = "essentialElevation",
    )

    Surface(
        onClick = { onCheckedChange(!checked) },
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = borderColor,
        ),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = tonalElevation,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = iconContainerColor,
                contentColor = iconColor,
            ) {
                Icon(
                    painter = painterResource(R.drawable.bookmark_star_24),
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.essential),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.essential_description),
                    style = MaterialTheme.typography.labelSmall,
                    color = supportingColor,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
private fun GroupedFields(
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(content = content)
    }
}


@Composable
private fun FormSection(
    modifier: Modifier = Modifier,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 4.dp),
            )
            content()
        }
    }
}

@Composable
fun TransactionTypeInput(
    modifier: Modifier = Modifier,
    selectedType: TransactionType?,
    onTypeSelected: (TransactionType) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        TransactionType.entries.forEachIndexed { index, transactionType ->
            SegmentedButton(
                selected = selectedType == transactionType,
                onClick = { onTypeSelected(transactionType) },
                shape = transactionTypeSegmentShape(index),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                icon = {
                    SegmentedButtonDefaults.Icon(active = selectedType == transactionType) {
                        Icon(
                            painter = painterResource(transactionType.iconRes()),
                            contentDescription = null,
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(transactionType.labelRes()),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

private fun transactionTypeSegmentShape(index: Int): RoundedCornerShape {
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = 14.dp,
            bottomStart = 14.dp,
        )
        TransactionType.entries.lastIndex -> RoundedCornerShape(
            topEnd = 14.dp,
            bottomEnd = 14.dp,
        )
        else -> RoundedCornerShape(0.dp)
    }
}

@StringRes
private fun TransactionType.labelRes(): Int {
    return when (this) {
        TransactionType.INCOME -> R.string.transaction_type_income
        TransactionType.EXPENSE -> R.string.transaction_type_expense
        TransactionType.TRANSFER -> R.string.transaction_type_transfer
    }
}

@DrawableRes
private fun TransactionType?.iconRes(): Int {
    return when (this) {
        TransactionType.INCOME -> R.drawable.ic_arrow_upward
        TransactionType.EXPENSE -> R.drawable.ic_arrow_downward
        TransactionType.TRANSFER -> R.drawable.ic_swap_horiz
        null -> R.drawable.ic_arrow_downward
    }
}

private fun parseAmount(input: String): BigDecimal? {
    if (input.isBlank()) return null
    val normalized = input.replace(',', '.').trim()
    return normalized.toBigDecimalOrNull()
}

@Preview
@Composable
fun AddTransactionPreview() {
    AppTheme {
        AddTransactionContent(
            uiState = AddTransactionContract.MainState(
                type = TransactionType.EXPENSE,
                date = System.currentTimeMillis() / 1000,
                amount = BigDecimal("23.45"),
                accountFrom = UserAccount(
                    id = 1,
                    name = "Checking",
                    balance = BigDecimal("1234.56"),
                    type = AccountType.CHECKING,
                    description = null,
                    status = "Ativa",
                    colorGradient = null,
                    isToExcludeFromBudgets = false,
                ),
                isAccountFromVisible = true,
                availableAccounts = listOf(
                    UserAccount(
                        id = 1,
                        name = "Checking",
                        balance = BigDecimal("1234.56"),
                        type = AccountType.CHECKING,
                        description = null,
                        status = "Ativa",
                        colorGradient = null,
                        isToExcludeFromBudgets = false,
                    ),
                ),
                category = Category(
                    categoryId = 1,
                    name = "Groceries",
                    description = null,
                    excludeFromBudgets = false,
                    isActive = true,
                ),
                availableCategories = listOf(
                    Category(categoryId = 1, name = "Groceries", description = null, excludeFromBudgets = false, isActive = true),
                ),
                entity = Entity(entityId = 1, name = "Local Market"),
                availableEntities = listOf(
                    Entity(entityId = 1, name = "Local Market"),
                ),
                description = "Weekly shop",
                isEssential = true,
                isSubmitButtonEnabled = true,
            ),
            modifier = Modifier.fillMaxSize(),
            onTypeUpdated = {},
            onDateUpdated = {},
            onDismissClicked = {},
            onAmountUpdated = {},
            onAccountFromUpdated = {},
            onAccountToUpdated = {},
            onCategoryUpdated = {},
            onEntityUpdated = {},
            onDescriptionUpdated = {},
            onIsEssentialUpdated = {},
            onAutoCategorizeClicked = {},
            onSaveClicked = {},
        )
    }
}
