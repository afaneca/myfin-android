package com.afaneca.myfin.ui.common

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import java.util.Currency
import java.util.Locale

@Composable
fun MFAmountInput(
    value: String,
    currency: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    allowNegative: Boolean = true,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.large,
) {
    val fractionDigits = currencyFractionDigits(currency)
    var fieldValue by remember(currency) {
        mutableStateOf(
            TextFieldValue(
                text = formatAmountForDisplay(value, fractionDigits),
                selection = TextRange(formatAmountForDisplay(value, fractionDigits).length),
            ),
        )
    }

    LaunchedEffect(value, currency) {
        val formattedValue = formatAmountForDisplay(value, fractionDigits)
        if (fieldValue.text != formattedValue) {
            fieldValue = TextFieldValue(
                text = formattedValue,
                selection = TextRange(formattedValue.length),
            )
        }
    }

    OutlinedTextField(
        modifier = modifier,
        value = fieldValue,
        onValueChange = { newValue ->
            val normalized = normalizeAmountInput(
                input = newValue.text,
                fractionDigits = fractionDigits,
                allowNegative = allowNegative,
            )
            val formattedValue = formatAmountForDisplay(normalized, fractionDigits)
            val cursorInput = newValue.text.take(newValue.selection.start.coerceAtMost(newValue.text.length))
            val cursor = formatAmountForDisplay(
                normalizeAmountInput(
                    input = cursorInput,
                    fractionDigits = fractionDigits,
                    allowNegative = allowNegative,
                ),
                fractionDigits,
            ).length.coerceAtMost(formattedValue.length)

            fieldValue = TextFieldValue(
                text = formattedValue,
                selection = TextRange(cursor),
            )
            onValueChange(normalized)
        },
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        suffix = {
            Text(
                text = currency.uppercase(Locale.US),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        supportingText = supportingText,
        leadingIcon = leadingIcon,
        isError = isError,
        shape = shape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
}

fun normalizeAmountInput(
    input: String,
    fractionDigits: Int = 2,
    allowNegative: Boolean = true,
): String {
    val compactInput = input.replace(" ", "").replace(',', '.')
    val negative = allowNegative && compactInput.startsWith("-")
    val unsignedInput = compactInput.removePrefix("-").replace("-", "")
    val separatorIndex = unsignedInput.indexOf('.')
    val integerPart = if (separatorIndex >= 0) {
        unsignedInput.substring(0, separatorIndex)
    } else {
        unsignedInput
    }
    val fractionPart = if (separatorIndex >= 0) {
        unsignedInput.substring(separatorIndex + 1).filter(Char::isDigit)
    } else {
        ""
    }.take(fractionDigits.coerceAtLeast(0))

    return buildString {
        if (negative) append('-')
        append(integerPart.filter(Char::isDigit))
        if (separatorIndex >= 0 && fractionDigits > 0) {
            append('.')
            append(fractionPart)
        }
    }
}

private fun formatAmountForDisplay(value: String, fractionDigits: Int): String {
    val normalized = normalizeAmountInput(value, fractionDigits)
    if (normalized.isBlank()) return ""

    val negative = normalized.startsWith('-')
    val unsigned = normalized.removePrefix("-")
    val separatorIndex = unsigned.indexOf('.')
    val integerPart = if (separatorIndex >= 0) {
        unsigned.substring(0, separatorIndex)
    } else {
        unsigned
    }
    val fractionPart = if (separatorIndex >= 0) {
        unsigned.substring(separatorIndex + 1)
    } else {
        null
    }

    return buildString {
        if (negative) append('-')
        append(groupIntegerDigits(integerPart))
        if (fractionPart != null) {
            append('.')
            append(fractionPart)
        }
    }
}

private fun groupIntegerDigits(value: String): String {
    if (value.length <= 3) return value
    return value.reversed().chunked(3).joinToString(" ").reversed()
}

private fun currencyFractionDigits(currency: String): Int {
    return try {
        Currency.getInstance(currency.uppercase(Locale.US)).defaultFractionDigits
            .takeIf { it >= 0 }
            ?: 2
    } catch (_: IllegalArgumentException) {
        2
    }
}
