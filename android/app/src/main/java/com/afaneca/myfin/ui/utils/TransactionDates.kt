package com.afaneca.myfin.ui.utils

import java.util.Calendar
import java.util.TimeZone

/*
 * A transaction's day is its UTC calendar day. Every MyFin app saves that day at 09:00 UTC and shows the UTC day, so a
 * transaction lands on the same date whatever the time zone of the phone or browser that reads it.
 */

internal val UTC_TIME_ZONE: TimeZone = TimeZone.getTimeZone("UTC")
private const val TRANSACTION_HOUR_UTC = 9

/** Seconds at 09:00 UTC of the UTC calendar day that [utcMillis] falls on, such as a date picker's selection. */
fun transactionTimestampForUtcDay(utcMillis: Long): Long = transactionTimestampForDay(utcMillis, UTC_TIME_ZONE)

/** Seconds at 09:00 UTC of today's calendar day in [timeZone], the default date of a new transaction. */
fun todayTransactionTimestamp(
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
): Long = transactionTimestampForDay(nowMillis, timeZone)

private fun transactionTimestampForDay(millis: Long, timeZone: TimeZone): Long {
    val day = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
    return Calendar.getInstance(UTC_TIME_ZONE).apply {
        clear()
        set(day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH), TRANSACTION_HOUR_UTC, 0)
    }.timeInMillis / 1000
}
