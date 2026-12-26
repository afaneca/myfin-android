package com.afaneca.myfin.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar

/** A calendar day, in the phone's time zone. */
data class Day(val year: Int, val month: Int, val day: Int) {
    val daysInMonth: Int get() = daysInMonth(year, month)

    companion object {
        fun today(): Day = Calendar.getInstance().let {
            Day(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH))
        }
    }
}

fun daysInMonth(year: Int, month: Int): Int = Calendar.getInstance().run {
    clear()
    set(year, month - 1, 1)
    getActualMaximum(Calendar.DAY_OF_MONTH)
}

private fun daysInYear(year: Int): Int = Calendar.getInstance().run {
    clear()
    set(year, Calendar.JANUARY, 1)
    getActualMaximum(Calendar.DAY_OF_YEAR)
}

private fun dayOfYear(day: Day): Int = Calendar.getInstance().run {
    clear()
    set(day.year, day.month - 1, day.day)
    get(Calendar.DAY_OF_YEAR)
}

/** Days since Monday: 0 on a Monday, 6 on a Sunday. */
private fun daysSinceMonday(day: Day): Int = Calendar.getInstance().run {
    clear()
    set(day.year, day.month - 1, day.day)
    (get(Calendar.DAY_OF_WEEK) + 5) % 7
}

/**
 * Whether a transaction counts as spending of a budget, as the server counts it: an expense, unless it moves money
 * in or out of an investment account, or a transfer into an account left out of budgets. Income never lowers it.
 */
fun Transaction.countsAsBudgetSpend(accounts: Map<Int, UserAccount>): Boolean {
    val from = accountsAccountFromId?.toIntOrNull()?.let(accounts::get)
    val to = accountsAccountToId?.toIntOrNull()?.let(accounts::get)
    return when (type) {
        TransactionType.EXPENSE -> from?.type != AccountType.INVESTMENT && to?.type != AccountType.INVESTMENT
        TransactionType.TRANSFER -> to?.isToExcludeFromBudgets == true
        TransactionType.INCOME -> false
    }
}

/** The day of the month a transaction happened on, in the phone's time zone, or null outside [year]/[month]. */
private fun Transaction.dayIn(year: Int, month: Int): Int? = Calendar.getInstance().run {
    timeInMillis = dateTimestamp * 1000
    if (get(Calendar.YEAR) == year && get(Calendar.MONTH) + 1 == month) get(Calendar.DAY_OF_MONTH) else null
}

/** What a category spent of its budget in a month, day by day, counted as the server counts it. */
fun List<Transaction>.budgetSpendByDay(year: Int, month: Int, accounts: Map<Int, UserAccount>): Map<Int, BigDecimal> =
    filter { it.countsAsBudgetSpend(accounts) }
        .mapNotNull { trx -> trx.dayIn(year, month)?.let { it to trx.amount } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, amounts) -> amounts.fold(BigDecimal.ZERO, BigDecimal::add) }

/** The days of this Monday-to-Sunday week inside today's month: from [firstDay], [weekDays] long, [daysSoFar] begun. */
data class WeekInMonth(val firstDay: Int, val weekDays: Int, val daysSoFar: Int)

fun weekInMonth(today: Day): WeekInMonth {
    val back = daysSinceMonday(today)
    val first = maxOf(1, today.day - back)
    val last = minOf(today.daysInMonth, today.day + 6 - back)
    return WeekInMonth(first, last - first + 1, today.day - first + 1)
}

/**
 * The week's share of the month's budget: what was left of it when the week began, spread over the days left from
 * then, for the week's days in the month. Never below zero.
 */
fun weekBudget(monthBudget: BigDecimal, spentBeforeWeek: BigDecimal, daysInMonth: Int, firstDay: Int, weekDays: Int): BigDecimal {
    val left = (monthBudget - spentBeforeWeek).max(BigDecimal.ZERO)
    val daysLeft = daysInMonth - firstDay + 1
    return left.multiply(BigDecimal(weekDays)).divide(BigDecimal(daysLeft), 2, RoundingMode.HALF_UP)
}

/** A bar of spending against a budget, and how much of its period has gone by (null when it is over). */
data class SpendingBar(val spent: BigDecimal, val budget: BigDecimal, val elapsed: Float?) {
    val isOver: Boolean get() = spent.compareTo(budget) > 0

    /** How full the bar is, from 0 to 1; full when anything was spent of nothing. */
    val fill: Float
        get() = when {
            budget.signum() > 0 -> (spent.toDouble() / budget.toDouble()).toFloat().coerceIn(0f, 1f)
            spent.signum() > 0 -> 1f
            else -> 0f
        }

    /** Whole percentage spent; null when there is no budget to measure against. */
    val percent: Int?
        get() = if (budget.signum() > 0) {
            spent.multiply(BigDecimal(100)).divide(budget, 0, RoundingMode.HALF_UP).toInt()
        } else {
            null
        }
}

/**
 * This week's bar, from the month's budget and its spending by day; only the week's days in this month count.
 * None when nothing was left for the week and nothing was spent in it.
 */
fun weekBar(today: Day, monthBudget: BigDecimal, spentByDay: Map<Int, BigDecimal>): SpendingBar? {
    val week = weekInMonth(today)
    val lastDay = week.firstDay + week.weekDays - 1
    val before = spentByDay.filterKeys { it < week.firstDay }.values.fold(BigDecimal.ZERO, BigDecimal::add)
    val spent = spentByDay.filterKeys { it in week.firstDay..lastDay }.values.fold(BigDecimal.ZERO, BigDecimal::add)
    val budget = weekBudget(monthBudget, before, today.daysInMonth, week.firstDay, week.weekDays)
    if (budget.signum() == 0 && spent.signum() == 0) return null
    return SpendingBar(spent, budget, week.daysSoFar.toFloat() / week.weekDays)
}

/** Week, month and year bars of a category; each is null when it has nothing to show. */
data class CategoryProgress(
    val week: SpendingBar?,
    val month: SpendingBar?,
    val monthNumber: Int,
    val year: SpendingBar?,
    /** The year is measured against its budgets so far. */
    val isYearSoFar: Boolean,
) {
    val isEmpty: Boolean get() = week == null && month == null && year == null
}

/**
 * The progress of a category for [today]: none for a year to come. A past year shows only the year, without a mark
 * for today; a month without a budget shows no week or month. [week] is null when the week's spending did not load.
 */
fun categoryProgress(figures: CategoryFigures, months: List<CategoryMonth>, today: Day, week: SpendingBar?): CategoryProgress? {
    val time = figures.time
    if (time.phase == YearPhase.NOT_STARTED) return null
    val isRunning = time.phase == YearPhase.RUNNING
    val month = figures.month?.takeIf { isRunning }
    val isToday = month != null && month.month == today.month
    val monthBar = month?.let {
        SpendingBar(it.spent, it.planned, if (isToday) today.day.toFloat() / today.daysInMonth else 1f)
    }?.takeIf { it.budget.signum() > 0 }
    val yearBar = SpendingBar(
        spent = figures.spentYear,
        budget = figures.plannedYear,
        elapsed = if (isRunning) yearElapsed(figures, months, today) else null,
    ).takeIf { it.budget.signum() > 0 }
    return CategoryProgress(
        week = if (month != null && isToday) week else null,
        month = monthBar,
        monthNumber = month?.month ?: time.currentMonth,
        year = yearBar,
        isYearSoFar = figures.isSoFar,
    ).takeIf { !it.isEmpty }
}

/**
 * How much of the year has gone by: by days with a margin; without one, by the budgets so far, this month's in part,
 * and all of them without a budget this month.
 */
private fun yearElapsed(figures: CategoryFigures, months: List<CategoryMonth>, today: Day): Float {
    if (figures.hasMargin) return dayOfYear(today).toFloat() / daysInYear(today.year)
    val current = months.firstOrNull { it.stage == MonthStage.CURRENT }
    if (current == null || !current.hasBudget || current.planned.signum() <= 0) return 1f
    val past = months.filter { it.stage == MonthStage.PAST }.fold(BigDecimal.ZERO) { sum, it -> sum + it.planned }
    val monthShare = if (current.month == today.month) today.day.toDouble() / today.daysInMonth else 1.0
    val total = figures.plannedYear.toDouble()
    if (total <= 0.0) return 1f
    return ((past.toDouble() + current.planned.toDouble() * monthShare) / total).toFloat().coerceIn(0f, 1f)
}
