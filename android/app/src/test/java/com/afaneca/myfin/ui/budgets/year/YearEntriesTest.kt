package com.afaneca.myfin.ui.budgets.year

import com.afaneca.myfin.domain.model.AnnualPlanPace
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
    @Test
    fun `a year to come without budgets says so instead of totals and drops the nothing-spent banner`() {
        val state = BudgetYearContract.MainState(
            year = 2028,
            summary = summary.copy(year = 2028, lastMonthToDate = 0, budgetMonths = emptyList()),
            thisYear = 2026,
            thisMonth = 12,
        )
        val entries = buildYearEntries(state)

        assertTrue((entries.first() as YearEntry.Hero).hasNoBudgets)
        assertTrue(entries.none { it is YearEntry.NothingToDate })
    }

    @Test
    fun `a past year without budgets is not offered a budget`() {
        val state = BudgetYearContract.MainState(
            year = 2024,
            summary = summary.copy(year = 2024, budgetMonths = emptyList()),
            thisYear = 2026,
            thisMonth = 12,
        )

        assertEquals(false, (buildYearEntries(state).first() as YearEntry.Hero).hasNoBudgets)
    }

    private val summary = yearSummary(
        categories = listOf(
            yearSummaryCategory(id = 1, name = "Car", plannedYtd = "500", actualYtd = "500"),
            yearSummaryCategory(id = 2, name = "Fun", plannedYtd = "300", actualYtd = "400"),
            yearSummaryCategory(id = 3, name = "Food", plannedYtd = "200", actualYtd = "150"),
            yearSummaryCategory(id = 4, name = "Gifts", plannedYtd = "100", actualYtd = "90"),
            yearSummaryCategory(id = 5, name = "Pets", plannedYtd = "100", actualYtd = "100"),
        ),
    )
    private val plan = annualPlanDetails(
        categories = listOf(
            annualPlanCategory(id = 1, name = "Car", pace = AnnualPlanPace.GREEN, freeNow = "400", spentYtd = "400"),
            annualPlanCategory(id = 2, name = "Fun", pace = AnnualPlanPace.RED, freeNow = "100", spentYtd = "600"),
        ),
        leftBudgetMonths = listOf(LeftBudgetMonth(1, money("40"), emptyList())),
    )

    private fun state(favorites: Set<Int> = emptySet(), query: String = "") = BudgetYearContract.MainState(
        year = 2026,
        summary = summary,
        plan = plan,
        favoriteIds = favorites,
        query = query,
        thisYear = 2026,
        thisMonth = 6,
    )

    @Test
    fun `with annual planning the list has the overview, favourite tiles two to a row, both groups and the activity`() {
        val entries = buildYearEntries(state(favorites = setOf(3, 4, 5)))

        assertEquals(
            // Favourites go from most spent to least, like the other rows.
            listOf("hero", "search", "favorites-title", "favorites-5-4", "favorites-3", "planned", "activity"),
            entries.map { it.key },
        )
        val hero = entries.first() as YearEntry.Hero
        assertTrue(hero.hasMargins)
        assertEquals(false, hero.hasNoBudgets)
        // Car: 400 free now plus 600 of budgets to come; Fun: 100 plus 600. Car is below plan, Fun above.
        assertEquals(money("1700"), hero.overview?.total)
        assertEquals(2, hero.overview?.categories)
        assertEquals(1, hero.overview?.below)
        assertEquals(1, hero.overview?.above)
    }

    @Test
    fun `with large text each favourite gets its own row`() {
        val keys = buildYearEntries(state(favorites = setOf(3, 4)), favoritesPerRow = 1).map { it.key }

        assertEquals(listOf("favorites-4", "favorites-3"), keys.filter { it.startsWith("favorites-") && it != "favorites-title" })
    }

    @Test
    fun `without favourites the star hint shows, and without planning the overview is the spending`() {
        val entries = buildYearEntries(BudgetYearContract.MainState(year = 2026, summary = summary))

        assertEquals(listOf("hero", "search", "favorites-hint", "others"), entries.map { it.key })
        val hero = entries.first() as YearEntry.Hero
        assertEquals(false, hero.hasMargins)
        assertEquals(5, hero.overview?.categories)
    }

    @Test
    fun `a search hides the hint and the activity`() {
        val keys = buildYearEntries(state(query = "car")).map { it.key }

        assertEquals(listOf("hero", "search", "planned"), keys)
    }

    @Test
    fun `before the summary loads only the overview and any error show`() {
        val keys = buildYearEntries(BudgetYearContract.MainState(year = 2026, hasLoadFailed = true)).map { it.key }

        assertEquals(listOf("hero", "error"), keys)
        assertEquals(null, (buildYearEntries(BudgetYearContract.MainState(year = 2026)).first() as YearEntry.Hero).overview)
    }

    @Test
    fun `a year that has not started says so only without margins`() {
        val notStarted = summary.copy(lastMonthToDate = 0)

        val withoutPlan = buildYearEntries(BudgetYearContract.MainState(year = 2027, summary = notStarted))
        val withPlan = buildYearEntries(state().copy(year = 2027, summary = notStarted))

        assertTrue(withoutPlan.any { it is YearEntry.NothingToDate })
        assertTrue(withPlan.none { it is YearEntry.NothingToDate })
    }

    @Test
    fun `planning on without margins offers to plan the year`() {
        val entries = buildYearEntries(state().copy(plan = plan.copy(categories = emptyList())))

        assertTrue(entries.any { it is YearEntry.NoPlannedCategories })
        assertEquals(false, (entries.first() as YearEntry.Hero).hasMargins)
    }
}
