package com.afaneca.myfin.ui.budgets.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFAmountInput
import com.afaneca.myfin.ui.theme.LocalSpacing

@Composable
fun BudgetCategoryPlannedAmountDialog(
    state: BudgetCategoriesContract.CategoryDetailsState,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onSplitIntoItems: (() -> Unit)? = null,
) {
    var amountInput by remember(state.category.id) {
        mutableStateOf(state.plannedAmountInput)
    }
    val parsedAmount = amountInput.replace(',', '.').toBigDecimalOrNull()
    val amountInvalid = amountInput.isNotBlank() && parsedAmount?.signum()?.let { it < 0 } != false
    val canSave = parsedAmount?.let {
        it.signum() >= 0 && it.compareTo(state.originalPlannedAmount) != 0
    } == true && !state.isSaving

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.budget_category_planned_amount))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(LocalSpacing.current.small)) {
                MFAmountInput(
                    modifier = Modifier.fillMaxWidth(),
                    value = amountInput,
                    currency = currency,
                    onValueChange = { amountInput = it },
                    enabled = !state.isSaving,
                    allowNegative = false,
                    isError = amountInvalid,
                    supportingText = if (amountInvalid) {
                        {
                            Text(stringResource(R.string.budget_category_planned_amount_invalid))
                        }
                    } else {
                        null
                    },
                )
                onSplitIntoItems?.let { onClick ->
                    TextButton(
                        enabled = !state.isSaving,
                        onClick = onClick,
                        contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add_24),
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.budget_breakdown_split))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = { onSave(amountInput) },
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                enabled = !state.isSaving,
                onClick = onDismiss,
            ) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
