package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.budgets.FakeBudgetGateway
import com.afaneca.myfin.budgets.budget
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import com.afaneca.myfin.domain.model.MonthBudgetSummary
import com.afaneca.myfin.domain.model.StatsMonthlyCategory
import com.afaneca.myfin.testing.FakeStats
import com.afaneca.myfin.testing.monthlyCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GetMonthBudgetSummaryUseCaseTest {
    private val stats = FakeStats()
    private val budgets = FakeBudgetGateway()
    private val useCase = GetMonthBudgetSummaryUseCase(stats, budgets)

    @Test fun totalsIgnoreCategoriesExcludedFromBudgets() = runTest {
        val summary = summaryOf(
            monthlyCategory(planned = "300.10", spent = "100.05"),
            monthlyCategory(planned = "200", spent = "50"),
            monthlyCategory(planned = "999", spent = "999", excluded = true),
        )

        assertEquals(listOf(10 to 2026), stats.monthRequests)
        assertEquals("500.10", summary.planned.toPlainString())
        assertEquals("150.05", summary.spent.toPlainString())
        assertEquals("350.05", summary.remaining.toPlainString())
        assertTrue(summary.hasBudget)
        assertFalse(summary.isOverBudget)
        assertEquals(0.3f, summary.spentFraction, 0.001f)
    }

    @Test fun dailyAmountIsRoundedDownOverTheRemainingDays() = runTest {
        val summary = summaryOf(monthlyCategory(planned = "100", spent = "0"), day = 25)

        assertEquals(6, summary.daysLeft)
        assertEquals("16.66", summary.availablePerDay?.toPlainString())
    }

    @Test fun lastDayOfTheMonthHasNoDailyAmount() = runTest {
        val summary = summaryOf(monthlyCategory(planned = "100", spent = "0"), day = 31)

        assertEquals(0, summary.daysLeft)
        assertNull(summary.availablePerDay)
    }

    @Test fun daysLeftAccountForLeapYears() = runTest {
        val result = useCase(GetMonthBudgetSummaryUseCase.Params(day = 1, month = 2, year = 2028))

        assertEquals(28, (result as Result.Success).data.daysLeft)
    }

    @Test fun spendingPastThePlanIsOverBudget() = runTest {
        val summary = summaryOf(monthlyCategory(planned = "100", spent = "130"))

        assertTrue(summary.isOverBudget)
        assertEquals("-30", summary.remaining.toPlainString())
        assertEquals(1f, summary.spentFraction)
        assertNull(summary.availablePerDay)
    }

    @Test fun spendingExactlyThePlanIsNotOverBudget() = runTest {
        val summary = summaryOf(monthlyCategory(planned = "100", spent = "100.0"))

        assertFalse(summary.isOverBudget)
        assertEquals(1f, summary.spentFraction)
    }

    @Test fun nothingPlannedOrSpentMeansThereIsNoBudget() = runTest {
        assertFalse(summaryOf().hasBudget)
        assertFalse(
            summaryOf(
                monthlyCategory(planned = "0.0", spent = "0.0"),
                monthlyCategory(planned = "50", spent = "50", excluded = true),
            ).hasBudget,
        )
    }

    @Test fun spendingWithNothingPlannedMeansThereIsNoBudget() = runTest {
        val summary = summaryOf(
            monthlyCategory(planned = "0", spent = "75"),
            monthlyCategory(planned = "50", spent = "10", excluded = true),
        )

        assertEquals("75", summary.spent.toPlainString())
        assertFalse(summary.hasBudget)
        assertFalse(summary.isOverBudget)
        assertNull(summary.availablePerDay)
    }

    @Test fun budgetIdComesFromTheBudgetOfThatMonthAndYear() = runTest {
        budgets.pageResponse = {
            Result.Success(
                FilteredResultsByPage(
                    listOf(budget(id = 1, month = 11), budget(id = 2).copy(year = 2025), budget(id = 3)),
                    3,
                    3,
                ),
            )
        }

        assertEquals(3, summaryOf().budgetId)
        assertEquals("2026", budgets.pageRequests.single().query)
    }

    @Test fun summaryIsStillAvailableWhenTheBudgetLookupFails() = runTest {
        budgets.pageResponse = { Result.Error(DomainError.Network) }

        val summary = summaryOf(monthlyCategory(planned = "100", spent = "10"))

        assertNull(summary.budgetId)
        assertEquals("100", summary.planned.toPlainString())
    }

    @Test fun distributionErrorsArePropagated() = runTest {
        stats.monthResponse = { Result.Error(DomainError.Network) }

        assertEquals(
            Result.Error(DomainError.Network),
            useCase(GetMonthBudgetSummaryUseCase.Params(day = 1, month = 10, year = 2026)),
        )
    }

    private suspend fun summaryOf(
        vararg categories: StatsMonthlyCategory,
        day: Int = 1,
    ): MonthBudgetSummary {
        stats.monthResponse = { Result.Success(categories.toList()) }
        val result = useCase(GetMonthBudgetSummaryUseCase.Params(day = day, month = 10, year = 2026))
        return (result as Result.Success).data
    }
}
