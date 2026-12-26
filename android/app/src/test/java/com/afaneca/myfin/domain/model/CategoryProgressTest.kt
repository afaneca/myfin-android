package com.afaneca.myfin.domain.model

import com.afaneca.myfin.budgets.budgetTransaction
import com.afaneca.myfin.testing.account
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummaryCategory
import java.math.BigDecimal
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryProgressTest {
    private fun at(year: Int, month: Int, day: Int, hour: Int = 12): Long = Calendar.getInstance().run {
        clear()
        set(year, month - 1, day, hour, 0)
        timeInMillis / 1000
    }

    private fun trx(amount: String, day: Int, type: TransactionType = TransactionType.EXPENSE, from: String? = "1", to: String? = null) =
        budgetTransaction().copy(
            amount = money(amount), dateTimestamp = at(2026, 6, day), type = type,
            accountsAccountFromId = from, accountsAccountToId = to,
        )

    private val accounts = mapOf(
        1 to account(1),
        2 to account(2, "Broker", AccountType.INVESTMENT),
        3 to account(3, "Kept apart").copy(isToExcludeFromBudgets = true),
    )

    @Test fun theWeekGetsWhatWasLeftOfTheMonthSpreadOverTheDaysLeft() {
        // Monday 15 June 2026: 850 budget, 620 spent before it, 16 days left from then, 7 of them this week.
        assertEquals(money("100.63"), weekBudget(money("850"), money("620"), daysInMonth = 30, firstDay = 15, weekDays = 7))
        val bar = weekBar(Day(2026, 6, 17), money("850"), mapOf(3 to money("620"), 15 to money("30"), 17 to money("12")))!!
        assertEquals(money("42"), bar.spent)
        assertEquals(money("100.63"), bar.budget)
        assertEquals(42, bar.percent)
        assertEquals(3f / 7, bar.elapsed!!, 1e-6f)
    }

    @Test fun aWeekThatCrossesIntoAnotherMonthCountsOnlyItsDaysInThisOne() {
        // Tuesday 1 December 2026: the week began on 30 November, so it counts 1 to 6 December.
        assertEquals(WeekInMonth(firstDay = 1, weekDays = 6, daysSoFar = 1), weekInMonth(Day(2026, 12, 1)))
        val start = weekBar(Day(2026, 12, 1), money("310"), mapOf(1 to money("5")))!!
        assertEquals(money("60.00"), start.budget)
        assertEquals(1f / 6, start.elapsed!!, 1e-6f)
        // Thursday 31 December: the week ends in January, so it counts 28 to 31 December.
        assertEquals(WeekInMonth(firstDay = 28, weekDays = 4, daysSoFar = 4), weekInMonth(Day(2026, 12, 31)))
        val end = weekBar(Day(2026, 12, 31), money("310"), mapOf(10 to money("200"), 29 to money("20")))!!
        assertEquals(money("110.00"), end.budget)
        assertEquals(money("20"), end.spent)
        assertEquals(1f, end.elapsed!!, 1e-6f)
    }

    @Test fun aLeapFebruaryEndsOnTheTwentyNinth() {
        // Monday 28 February 2028: two days left, both in this week.
        assertEquals(WeekInMonth(firstDay = 28, weekDays = 2, daysSoFar = 1), weekInMonth(Day(2028, 2, 28)))
        assertEquals(money("90.00"), weekBar(Day(2028, 2, 28), money("290"), mapOf(3 to money("200")))!!.budget)
        // 2027 is not a leap year: Monday 22 February to Sunday 28 is a whole week, all that is left.
        assertEquals(WeekInMonth(firstDay = 22, weekDays = 7, daysSoFar = 7), weekInMonth(Day(2027, 2, 28)))
    }

    @Test fun nothingLeftWhenTheWeekBeganGivesAWeekOfNothingAndNoPercentage() {
        val bar = weekBar(Day(2026, 6, 17), money("100"), mapOf(2 to money("120"), 16 to money("8")))!!
        assertEquals(0, bar.budget.signum())
        assertNull(bar.percent)
        assertTrue(bar.isOver)
        assertEquals(1f, bar.fill)
        // Nothing left and nothing spent says nothing: no week.
        assertNull(weekBar(Day(2026, 6, 17), money("100"), mapOf(2 to money("120"))))
        // With something left and nothing spent, the week shows.
        assertEquals(0, weekBar(Day(2026, 6, 17), money("100"), mapOf(2 to money("20")))!!.percent)
    }

    @Test fun overBudgetFillsTheBarAndKeepsTheRealPercentage() {
        val bar = SpendingBar(money("141"), money("100"), 0.5f)
        assertTrue(bar.isOver)
        assertEquals(141, bar.percent)
        assertEquals(1f, bar.fill)
        assertFalse(SpendingBar(money("100"), money("100"), 0.5f).isOver)
    }

    @Test fun spendingIsCountedAsTheServerCountsItSoTheMonthAddsUp() {
        val transactions = listOf(
            trx("40", 2),
            trx("10", 3, from = "2"), // an expense from an investment account
            trx("25", 4, TransactionType.TRANSFER, from = "1", to = "3"), // into an account kept out of budgets
            trx("50", 5, TransactionType.TRANSFER, from = "1", to = "2"),
            trx("15", 5, TransactionType.INCOME, from = null, to = "1"), // a refund does not lower spending
            trx("5", 5).copy(dateTimestamp = at(2026, 7, 1)), // another month
        )
        val byDay = transactions.budgetSpendByDay(2026, 6, accounts)
        assertEquals(mapOf(2 to money("40"), 4 to money("25")), byDay)
        // The month's spent from the server, for the same transactions.
        assertEquals(money("65"), byDay.values.fold(BigDecimal.ZERO, BigDecimal::add))
    }

    @Test fun theMarkForTodayFollowsTheDaysOrTheBudgetsSoFar() {
        // Without a margin: five past months of 10, June's 10 half gone, out of 60 so far.
        val category = yearSummaryCategory(1, "Café", plannedYtd = "60", actualYtd = "30")
        val time = YearTime(YearPhase.RUNNING, 6)
        val figures = category.figures(time)
        val today = Day(2026, 6, 15)
        val progress = categoryProgress(figures, category.categoryMonths(time), today, week = null)!!
        assertEquals(55f / 60, progress.year!!.elapsed!!, 1e-4f)
        assertTrue(progress.isYearSoFar)
        assertEquals(0.5f, progress.month!!.elapsed!!, 1e-6f)
        assertEquals(6, progress.monthNumber)
        assertNull(progress.week)
    }

    @Test fun aPastYearShowsOnlyTheYearAndAYearToComeNothing() {
        val category = yearSummaryCategory(1, "Café", plannedYtd = "120", actualYtd = "90")
        val ended = YearTime(YearPhase.ENDED, 12)
        val past = categoryProgress(category.figures(ended), category.categoryMonths(ended), Day(2026, 6, 15), week = null)
        assertNotNull(past)
        assertNull(past!!.week)
        assertNull(past.month)
        assertNull(past.year!!.elapsed)
        val coming = YearTime(YearPhase.NOT_STARTED, 1)
        assertNull(categoryProgress(category.figures(coming), category.categoryMonths(coming), Day(2026, 6, 15), week = null))
    }

    @Test fun nothingBudgetedHidesTheCard() {
        val category = yearSummaryCategory(1, "Café", plannedYtd = "0", actualYtd = "0").let { c ->
            c.copy(months = c.months.map { it.copy(hasBudget = false, planned = money("0")) })
        }
        val time = YearTime(YearPhase.RUNNING, 6)
        assertNull(categoryProgress(category.figures(time), category.categoryMonths(time), Day(2026, 6, 15), week = null))
    }
}
