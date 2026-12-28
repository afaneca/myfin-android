package com.afaneca.myfin.ui.accounts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource


import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.ui.common.ColorGradientIcon
import com.afaneca.myfin.ui.common.MFColorGradientPicker
import com.afaneca.myfin.ui.common.MFBottomSheet
import com.afaneca.myfin.ui.common.MFPrimaryButton
import com.afaneca.myfin.ui.common.MFSelectionField
import com.afaneca.myfin.ui.common.MFSwitchCard
import com.afaneca.myfin.ui.common.MFHorizontalScrollRow
import com.afaneca.myfin.ui.common.mfOutlinedTextFieldColors
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.utils.SigningBehaviour
import com.afaneca.myfin.ui.utils.formatLocalizedCurrency

private data class AccountTypeOption(
    val type: AccountType,
    val label: String,
)

private data class AccountStatusOption(
    val value: String,
    val label: String,
)

@Composable
private fun accountTypeOptions(): List<AccountTypeOption> {
    return listOf(
        AccountType.CHECKING to stringResource(R.string.account_type_checking),
        AccountType.SAVINGS to stringResource(R.string.account_type_savings),
        AccountType.CREDIT to stringResource(R.string.account_type_credit),
        AccountType.INVESTMENT to stringResource(R.string.account_type_investment),
        AccountType.WALLET to stringResource(R.string.account_type_wallet),
        AccountType.MEAL to stringResource(R.string.account_type_meal),
        AccountType.OTHER to stringResource(R.string.account_type_other),
    ).map { (type, label) -> AccountTypeOption(type, label) }
}

@Composable
private fun accountTypeLabel(type: AccountType): String {
    return when (type) {
        AccountType.CHECKING -> stringResource(R.string.account_type_checking)
        AccountType.SAVINGS -> stringResource(R.string.account_type_savings)
        AccountType.CREDIT -> stringResource(R.string.account_type_credit)
        AccountType.INVESTMENT -> stringResource(R.string.account_type_investment)
        AccountType.OTHER -> stringResource(R.string.account_type_other)
        AccountType.WALLET -> stringResource(R.string.account_type_wallet)
        AccountType.MEAL -> stringResource(R.string.account_type_meal)
        AccountType.UNKNOWN -> stringResource(R.string.account_type_other)
    }
}

@Composable
private fun accountStatusLabel(status: String): String {
    return when (status) {
        AccountsContract.INACTIVE_STATUS -> stringResource(R.string.account_status_inactive)
        else -> stringResource(R.string.account_status_active)
    }
}

internal fun accountIconResource(type: AccountType): Int {
    return when (type) {
        AccountType.CHECKING -> R.drawable.account_balance_24
        AccountType.SAVINGS -> R.drawable.savings_24
        AccountType.INVESTMENT -> R.drawable.trending_up_24
        AccountType.CREDIT -> R.drawable.credit_card_24
        AccountType.MEAL -> R.drawable.restaurant_24
        AccountType.WALLET -> R.drawable.wallet_24
        AccountType.OTHER,
        AccountType.UNKNOWN,
        -> R.drawable.account_balance_wallet_24
    }
}

@Composable
fun AccountsContent(
    uiState: AccountsContract.MainState,
    currency: String,
    modifier: Modifier = Modifier,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onQueryUpdated: (String) -> Unit,
    onClearQueryClicked: () -> Unit,
    onTypeFilterUpdated: (AccountType?) -> Unit,
    onAddAccountClicked: () -> Unit,
    onEditAccountClicked: (UserAccount) -> Unit,
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current
    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                value = uiState.query,
                onValueChange = onQueryUpdated,
                placeholder = { Text(stringResource(R.string.search)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.search_24),
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (uiState.query.isNotBlank()) {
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

            Spacer(modifier = Modifier.height(spacing.small))

            MFHorizontalScrollRow(
                contentPadding = PaddingValues(horizontal = spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                content = {
                    FilterChip(
                        selected = uiState.selectedType == null,
                        onClick = { onTypeFilterUpdated(null) },
                        label = { Text(stringResource(R.string.account_type_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                    accountTypeOptions().forEach { option ->
                        FilterChip(
                            selected = uiState.selectedType == option.type,
                            onClick = { onTypeFilterUpdated(option.type) },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(spacing.small)
                    .padding(horizontal = spacing.medium),
                contentAlignment = Alignment.Center,
            ) {
                if (uiState.isRefreshing) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }

            if (uiState.accounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = spacing.medium),
                    contentAlignment = Alignment.Center,
                ) {
                    if (uiState.failedPage != null) {
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.accounts_retry)) }
                    } else if (!uiState.isLoading && !uiState.isRefreshing) {
                        Text(
                            text = stringResource(R.string.account_no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                val listState = rememberLazyListState()
                if (uiState.hasMore) {
                    LaunchedEffect(listState, uiState.accounts.size) {
                        val threshold = (uiState.accounts.size - 4).coerceAtLeast(0)
                        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                            .first { it >= threshold }
                        onLoadMore()
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = spacing.medium),
                    contentPadding = PaddingValues(bottom = spacing.larger3),
                    verticalArrangement = Arrangement.spacedBy(spacing.small),
                ) {
                    items(uiState.accounts, key = { it.id }) { account ->
                        AccountListItem(
                            account = account,
                            currency = currency,
                            onEditClicked = { onEditAccountClicked(account) },
                        )
                    }
                    if (uiState.isLoadingMore) {
                        item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    } else if (uiState.failedPage != null) {
                        item {
                            TextButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.accounts_retry))
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddAccountClicked,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = spacing.medium, bottom = spacing.medium)
                .navigationBarsPadding(),
        ) {
            Icon(
                painter = painterResource(R.drawable.add_24),
                contentDescription = stringResource(R.string.add_account),
            )
        }
    }
}

@Composable
private fun AccountListItem(
    account: UserAccount,
    currency: String,
    onEditClicked: () -> Unit,
) {
    val spacing = LocalSpacing.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onEditClicked,
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                ColorGradientIcon(
                    colorGradient = account.colorGradient,
                    iconRes = accountIconResource(account.type),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = accountTypeLabel(account.type),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = account.balance.formatLocalizedCurrency(
                        currency = currency,
                        signingBehaviour = SigningBehaviour.NEGATIVE_ONLY,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            account.description?.takeIf { it.isNotBlank() }?.let { description ->
                Text(
                    text = description,
                    modifier = Modifier.padding(top = spacing.small),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = accountStatusLabel(account.status.orEmpty()),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (account.status == AccountsContract.INACTIVE_STATUS) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun AccountEditorContent(
    editor: AccountsContract.EditorState,
    isSaving: Boolean,
    isDeleting: Boolean,
    modifier: Modifier = Modifier,
    onDismissClicked: () -> Unit,
    onNameUpdated: (String) -> Unit,
    onTypeUpdated: (AccountType) -> Unit,
    onColorGradientUpdated: (String?) -> Unit,
    onDescriptionUpdated: (String) -> Unit,
    onStatusUpdated: (String) -> Unit,
    onExcludeFromBudgetsUpdated: (Boolean) -> Unit,
    onSaveClicked: () -> Unit,
    onRemoveClicked: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val typeOptions = accountTypeOptions()
    val statusOptions = listOf(
        AccountStatusOption(
            value = AccountsContract.ACTIVE_STATUS,
            label = stringResource(R.string.account_status_active),
        ),
        AccountStatusOption(
            value = AccountsContract.INACTIVE_STATUS,
            label = stringResource(R.string.account_status_inactive),
        ),
    )

    MFBottomSheet(
        modifier = modifier.fillMaxSize(),
        title = stringResource(if (editor.isEditing) R.string.edit_account else R.string.add_account),
        onDismissClicked = onDismissClicked,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                ) {
                    statusOptions.forEach { option ->
                        val selected = option.value == editor.status
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            onClick = { onStatusUpdated(option.value) },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                value = editor.name,
                onValueChange = onNameUpdated,
                label = { Text(stringResource(R.string.account_name)) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = mfOutlinedTextFieldColors(),
            )

            MFSelectionField(
                label = stringResource(R.string.account_type),
                modifier = Modifier.padding(horizontal = spacing.medium),
                items = typeOptions,
                selectedItems = typeOptions.filter { it.type == editor.type },
                itemLabel = { it.label },
                onSelectionChange = { selected ->
                    selected.firstOrNull()?.let { onTypeUpdated(it.type) }
                },
                leadingIconRes = R.drawable.account_balance_wallet_24,
            )


            MFColorGradientPicker(
                title = stringResource(R.string.account_color),
                selectedColorGradient = editor.colorGradient,
                onColorGradientSelected = onColorGradientUpdated,
            )

            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                value = editor.description,
                onValueChange = onDescriptionUpdated,
                label = { Text(stringResource(R.string.description)) },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.large,
                colors = mfOutlinedTextFieldColors(),
            )

            MFSwitchCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium),
                iconRes = R.drawable.account_balance_wallet_24,
                title = stringResource(R.string.account_exclude_from_budgets),
                description = stringResource(R.string.account_exclude_from_budgets_description),
                checked = editor.excludeFromBudgets,
                onCheckedChange = onExcludeFromBudgetsUpdated,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.medium, vertical = spacing.small)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            if (isSaving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (editor.isEditing) {
                TextButton(
                    enabled = !isSaving && !isDeleting,
                    onClick = onRemoveClicked,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = stringResource(R.string.account_remove_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            MFPrimaryButton(
                text = stringResource(R.string.save),
                isEnabled = editor.isValid && !isSaving && !isDeleting,
                onClick = onSaveClicked,
            )
        }
    }
}
