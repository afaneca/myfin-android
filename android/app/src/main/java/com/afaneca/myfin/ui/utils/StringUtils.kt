package com.afaneca.myfin.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.os.ConfigurationCompat
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Date
import java.util.GregorianCalendar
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

/** [wholeUnits] drops the cents, rounding down, for headline figures such as goal totals. */
fun BigDecimal.formatAsCurrency(
    currency: String? = "EUR",
    signingBehaviour: SigningBehaviour = SigningBehaviour.NEGATIVE_ONLY,
    locale: Locale = Locale.getDefault(),
    wholeUnits: Boolean = false,
): String {
    val formattedAmount = currencyNumberFormat(currency, locale, wholeUnits).format(this.abs())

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
    locale: Locale = Locale.getDefault(),
): FormattedCurrency {
    val iterator = currencyNumberFormat(currency, locale).formatToCharacterIterator(this.abs())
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

private fun currencyNumberFormat(currency: String?, locale: Locale, wholeUnits: Boolean = false): NumberFormat =
    NumberFormat.getCurrencyInstance(locale).apply {
        minimumIntegerDigits = 1
        maximumFractionDigits = 2
        val mappedCurrency = try {
            Currency.getInstance(currency ?: "EUR")
        } catch (_: Exception) {
            Currency.getInstance("EUR")
        }

        this.currency = mappedCurrency
        if (wholeUnits) {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
            roundingMode = RoundingMode.DOWN
        }
    }

fun Long.toDisplayDate(
    dateFormat: String = "dd MMM yyyy",
    timeZone: TimeZone = TimeZone.getDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    val formatter = SimpleDateFormat(dateFormat, locale)
    formatter.timeZone = timeZone
    return formatter.format(Date(this * 1000))
}

/** Month name as it reads on its own or inside a sentence. [month] is 1-based. */
fun monthDisplayName(month: Int, locale: Locale = Locale.getDefault()): String =
    SimpleDateFormat("LLLL", locale).format(
        GregorianCalendar(2000, Calendar.JANUARY + month - 1, 1).time,
    )

@Composable
fun appLocale(): Locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()

@Composable
fun BigDecimal.formatLocalizedCurrency(
    currency: String?,
    signingBehaviour: SigningBehaviour = SigningBehaviour.NEGATIVE_ONLY,
    wholeUnits: Boolean = false,
): String = formatAsCurrency(currency, signingBehaviour, appLocale(), wholeUnits)

@Composable
fun BigDecimal.formatLocalizedCurrencyParts(currency: String?): FormattedCurrency =
    formatAsCurrencyParts(currency, locale = appLocale())

/** A transaction's date in the app's language. Transaction dates are UTC days, see TransactionDates.kt. */
@Composable
fun Long.toLocalizedDisplayDate(dateFormat: String = "dd MMM yyyy"): String =
    toDisplayDate(dateFormat, timeZone = UTC_TIME_ZONE, locale = appLocale())

/** A transaction's UTC day as yyyy-MM-dd, for grouping transactions by day. */
fun Long.toDayKey(): String = toDisplayDate("yyyy-MM-dd", timeZone = UTC_TIME_ZONE, locale = Locale.ROOT)
