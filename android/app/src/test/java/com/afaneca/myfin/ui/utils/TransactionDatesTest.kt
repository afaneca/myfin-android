package com.afaneca.myfin.ui.utils

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionDatesTest {
    private val saoPaulo = TimeZone.getTimeZone("America/Sao_Paulo")
    private val auckland = TimeZone.getTimeZone("Pacific/Auckland")

    // 2026-03-05T09:00:00Z
    private val march5At9Utc = 1_772_701_200L

    @Test
    fun pickedDateIsSavedAt9UtcOfThatDay() {
        // The date picker reports 5 March as midnight UTC.
        val march5MidnightUtcMillis = 1_772_668_800_000L

        assertEquals(march5At9Utc, transactionTimestampForUtcDay(march5MidnightUtcMillis))
    }

    @Test
    fun newTransactionDefaultsToTodaysLocalDayAt9Utc() {
        // 22:00 on 5 March in Sao Paulo is already 6 March in UTC.
        val lateEveningInSaoPaulo = 1_772_758_800_000L
        // 07:00 on 5 March in Auckland is still 4 March in UTC.
        val earlyMorningInAuckland = 1_772_647_200_000L

        assertEquals(march5At9Utc, todayTransactionTimestamp(lateEveningInSaoPaulo, saoPaulo))
        assertEquals(march5At9Utc, todayTransactionTimestamp(earlyMorningInAuckland, auckland))
    }

    @Test
    fun dayKeyIsTheUtcDayWhateverThePhoneTimeZone() {
        listOf(saoPaulo, auckland).forEach { zone ->
            withDefaultTimeZone(zone) {
                assertEquals("2026-03-05", march5At9Utc.toDayKey())
            }
        }
    }

    private fun withDefaultTimeZone(timeZone: TimeZone, block: () -> Unit) {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(timeZone)
            block()
        } finally {
            TimeZone.setDefault(previous)
        }
    }
}
