package com.afaneca.myfin.ui.budgets.year

import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.LeftBudgetMonth
import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YearEntriesTest {
    private val summary = yearSummary(
        categories = listOf(
            yearSummaryCategory(id = 1, name = "Car", plannedYtd = "500", actualYtd = "500"),
            yearSummaryCategory(id = 2, name = "Fun", plannedYtd = "300", actualYtd = "400"),
            yearSummaryCategory(id = 3, name = "Food", plannedYtd = "200", actualYtd = "150"),
            yearSummaryCategory(id = 4, name = "Gifts", plannedYtd = "100", actualYtd = "90"),
        ),
    )
    private val plan = annualPlanDetails(
        categories = listOf(
            annualPlanCategory(id = 1, name = "Car", pace = AnnualPlanPace.GREEN),
            annualPlanCategory(id = 2, name = "Fun", pace = AnnualPlanPace.RED),
        ),
        leftBudgetMonths = listOf(LeftBudgetMonth(1, money("40"), emptyList())),
    )

    @Test
    fun `with annual planning the list has the summary card, favorites, both groups and the left budget strip`() {
        val state = BudgetYearContract.MainState(year = 2026, summary = summary, plan = plan, favoriteIds = setOf(3))

        val entries = buildYearEntries(state)

        assertEquals(
            listOf(
                "hero", "search", "favorites-title", "favorite-3", "planned", "left-budget", "others", "activity",
            ),
            entries.map { it.key },
        )
        val hero = entries.first() as YearEntry.Hero
        assertEquals(YearPaceCounts(onPace = 1, attention = 1, withoutMargin = 2), hero.counts)
        assertEquals(listOf(4), (entries[entries.size - 2] as YearEntry.OthersGroup).items.map { it.category.id })
    }

    @Test
    fun `without favorites the long press hint shows, and without planning the totals replace the left budget strip`() {
        val state = BudgetYearContract.MainState(year = 2026, summary = summary)

        val entries = buildYearEntries(state)

        assertEquals(listOf("hero", "stats", "search", "favorites-hint", "others"), entries.map { it.key })
        assertEquals(null, (entries.first() as YearEntry.Hero).counts)
    }

    @Test
    fun `a search hides the hint and the left budget strip`() {
        val state = BudgetYearContract.MainState(year = 2026, summary = summary, plan = plan, query = "car")

        val keys = buildYearEntries(state).map { it.key }

        assertEquals(listOf("hero", "search", "planned"), keys)
    }

    @Test
    fun `before the summary loads only the summary card and any error show`() {
        val keys = buildYearEntries(BudgetYearContract.MainState(year = 2026, hasLoadFailed = true)).map { it.key }

        assertEquals(listOf("hero", "error"), keys)
        assertTrue(keys.toSet().size == keys.size)
    }

    @Test
    fun `before the year starts its budgets show as the plan under the summary card`() {
        val budgets = listOf(budget(month = 1), budget(month = 2))
        val state = BudgetYearContract.MainState(
            year = 2027,
            summary = summary.copy(lastMonthToDate = 0),
            plan = plan,
            yearBudgets = budgets,
        )

        val entries = buildYearEntries(state)

        // The not-started note lives in the plan card's info icon, so its banner is gone.
        assertEquals(listOf("hero", "plan-balance"), entries.map { it.key }.take(2))
        assertTrue(entries.none { it is YearEntry.NothingToDate })
        // 600 of income, 1000 of expenses and the two default margins.
        val balance = (entries[1] as YearEntry.PlanBalance).balance
        assertEquals(money("-400") - balance.margins, balance.balance)
    }

    @Test
    fun `once the year has started the plan no longer shows`() {
        val state = BudgetYearContract.MainState(
            year = 2026,
            summary = summary,
            plan = plan,
            yearBudgets = listOf(budget(month = 1)),
        )

        assertTrue(buildYearEntries(state).none { it is YearEntry.PlanBalance })
    }

    private fun budget(month: Int) = Budget(
        id = month, month = month, year = 2027, observations = null, isOpen = true,
        balance = money("-200"), income = money("300"), expenses = money("500"), savingsRatePercentage = null,
    )
}
