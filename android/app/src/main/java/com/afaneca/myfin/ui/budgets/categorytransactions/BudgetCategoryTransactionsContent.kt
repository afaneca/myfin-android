package com.afaneca.myfin.ui.budgets.categorytransactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.afaneca.myfin.R
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.ui.main.MainContract.LocalLoadingState
import com.afaneca.myfin.ui.theme.LocalSpacing
import com.afaneca.myfin.ui.transactions.list.TransactionListItem
import com.afaneca.myfin.ui.utils.toLocalDayKey
import com.afaneca.myfin.ui.utils.toLocalizedDisplayDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetCategoryTransactionsContent(
    uiState: BudgetCategoryTransactionsContract.MainState,
    modifier: Modifier = Modifier,
    onQueryUpdated: (String) -> Unit,
    onClearQueryClicked: () -> Unit,
    categoryIconKey: String?,
    onTransactionClicked: (Transaction) -> Unit,
) {
    val loadingState = LocalLoadingState.current
    val spacing = LocalSpacing.current

    LaunchedEffect(uiState.isLoading) {
        loadingState.setLoading(uiState.isLoading)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = spacing.medium),
    ) {
        SearchBar(
            modifier = Modifier.fillMaxWidth(),
            inputField = {
                SearchBarDefaults.InputField(
                    query = uiState.query,
                    onQueryChange = onQueryUpdated,
                    expanded = false,
                    onExpandedChange = {},
                    placeholder = {
                        Text(stringResource(R.string.budget_category_transactions_search_placeholder))
                    },
                    onSearch = {},
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.search_24),
                            contentDescription = null,
                        )
                    },
                    trailingIcon = if (uiState.query.isNotBlank()) {
                        {
                            androidx.compose.material3.IconButton(onClick = onClearQueryClicked) {
                                Icon(
                                    painter = painterResource(R.drawable.close_24),
                                    contentDescription = stringResource(R.string.clear),
                                    modifier = Modifier.padding(4.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            },
            expanded = false,
            onExpandedChange = {},
        ) {}

        Spacer(modifier = Modifier.height(spacing.small))

        if (uiState.filteredTransactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (uiState.query.isBlank()) {
                            R.string.no_transactions
                        } else {
                            R.string.budget_category_transactions_no_search_results
                        },
                    ),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            val groupedTransactions = uiState.filteredTransactions
                .sortedByDescending { it.dateTimestamp }
                .groupBy { it.dateTimestamp.toLocalDayKey() }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    bottom = spacing.small + WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.small),
            ) {
                groupedTransactions.forEach { (date, transactions) ->
                    item(key = "header-$date") {
                        Text(
                            text = transactions.first().dateTimestamp.toLocalizedDisplayDate(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.default),
                            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(
                        items = transactions,
                        key = { it.transactionId },
                    ) { transaction ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.material3.MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, androidx.compose.material3.MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            TransactionListItem(
                                transaction = transaction,
                                iconKeyOverride = categoryIconKey,
                                onTransactionClicked = onTransactionClicked,
                            )
                        }
                    }
                }
            }
        }
    }
}
