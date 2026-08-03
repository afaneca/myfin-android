package com.afaneca.myfin.ui.utils

import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.assertTrue
import org.junit.Test

class StringUtilsTest {
    @Test
    fun currencyRangeMatchesPrefixCurrency() {
        withDefaultLocale(Locale.US) {
            val formatted = BigDecimal("1234.5").formatAsCurrencyParts("USD")

            assertTrue(formatted.currencyRanges.isNotEmpty())
            assertTrue(
                formatted.currencyRanges.any { it.first < formatted.text.length / 2 },
            )
        }
    }

    @Test
    fun currencyRangeMatchesSuffixCurrency() {
        withDefaultLocale(Locale.FRANCE) {
            val formatted = BigDecimal("1234.5").formatAsCurrencyParts("EUR")

            assertTrue(formatted.currencyRanges.isNotEmpty())
            assertTrue(
                formatted.currencyRanges.any { it.first > formatted.text.length / 2 },
            )
        }
    }

    private fun withDefaultLocale(locale: Locale, block: () -> Unit) {
        val previousLocale = Locale.getDefault()
        try {
            Locale.setDefault(locale)
            block()
        } finally {
            Locale.setDefault(previousLocale)
        }
    }
}
