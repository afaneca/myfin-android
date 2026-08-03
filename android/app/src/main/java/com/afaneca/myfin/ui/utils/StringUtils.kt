package com.afaneca.myfin.ui.utils

import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class SigningBehaviour {
    ALL, // Will show '+' for positive and '-' for negative
    NEGATIVE_ONLY, // Will only show '-' for negative
    NONE // Will show no signs
}

data class FormattedCurrency(
    val text: String,
    val currencyRanges: List<IntRange>,
)

fun BigDecimal.formatAsCurrency(
    currency: String? = "EUR",
    signingBehaviour: SigningBehaviour = SigningBehaviour.NEGATIVE_ONLY,
): String {
    val formattedAmount = currencyNumberFormat(currency).format(this.abs())

    return when (signingBehaviour) {
        SigningBehaviour.ALL -> when {
            this > BigDecimal.ZERO -> "+ $formattedAmount"
            this < BigDecimal.ZERO -> "- $formattedAmount"
            else -> formattedAmount
        }

        SigningBehaviour.NEGATIVE_ONLY -> if (this < BigDecimal.ZERO) {
            "- $formattedAmount"
        } else {
            formattedAmount
        }

        SigningBehaviour.NONE -> formattedAmount
    }
}

fun BigDecimal.formatAsCurrencyParts(
    currency: String? = "EUR",
    signingBehaviour: SigningBehaviour = SigningBehaviour.NEGATIVE_ONLY,
): FormattedCurrency {
    val iterator = currencyNumberFormat(currency).formatToCharacterIterator(this.abs())
    val formattedAmount = StringBuilder()
    val currencyRanges = mutableListOf<IntRange>()
    var index = iterator.beginIndex

    while (index < iterator.endIndex) {
        iterator.setIndex(index)
        val runLimit = iterator.runLimit
        val isCurrency = iterator.getAttribute(NumberFormat.Field.CURRENCY) != null
        val runStart = formattedAmount.length

        while (index < runLimit) {
            formattedAmount.append(iterator.current())
            index += 1
            if (index < runLimit) {
                iterator.setIndex(index)
            }
        }

        if (isCurrency) {
            currencyRanges += runStart until formattedAmount.length
        }
    }

    val signPrefix = when (signingBehaviour) {
        SigningBehaviour.ALL -> when {
            this > BigDecimal.ZERO -> "+ "
            this < BigDecimal.ZERO -> "- "
            else -> ""
        }

        SigningBehaviour.NEGATIVE_ONLY -> if (this < BigDecimal.ZERO) "- " else ""
        SigningBehaviour.NONE -> ""
    }

    val offset = signPrefix.length
    return FormattedCurrency(
        text = signPrefix + formattedAmount,
        currencyRanges = currencyRanges.map { range ->
            (range.first + offset) until (range.last + 1 + offset)
        },
    )
}

private fun currencyNumberFormat(currency: String?): NumberFormat =
    NumberFormat.getCurrencyInstance().apply {
        minimumIntegerDigits = 1
        maximumFractionDigits = 2
        val mappedCurrency = try {
            Currency.getInstance(currency ?: "EUR")
        } catch (_: Exception) {
            Currency.getInstance("EUR")
        }

        this.currency = mappedCurrency
    }

fun Long.toDisplayDate(
    dateFormat: String = "dd MMM yyyy",
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val formatter = SimpleDateFormat(dateFormat, Locale.getDefault())
    formatter.timeZone = timeZone
    return formatter.format(Date(this * 1000))
}
