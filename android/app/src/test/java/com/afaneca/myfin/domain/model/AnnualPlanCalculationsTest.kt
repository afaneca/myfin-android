package com.afaneca.myfin.domain.model

import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnnualPlanCalculationsTest {
    @Test fun spendStatusUsesTwoPercentToleranceAndTwentyFivePercentForWayOver() {
        assertEquals(SpendStatus.NONE, spendStatus(money("0"), money("0")))
        assertEquals(SpendStatus.WAY_OVER, spendStatus(money("0"), money("5")))
        assertEquals(SpendStatus.ON_PLAN, spendStatus(money("1000"), money("1019")))
        assertEquals(SpendStatus.ON_PLAN, spendStatus(money("10"), money("10.90")))
        assertEquals(SpendStatus.UNDER, spendStatus(money("1000"), money("900")))
        assertEquals(SpendStatus.OVER, spendStatus(money("1000"), money("1250")))
        assertEquals(SpendStatus.WAY_OVER, spendStatus(money("1000"), money("1251")))
    }

    @Test fun remainingForYearAddsTheBudgetsOfTheMonthsStillToCome() {
        val plan = annualPlanCategory(freeNow = "300", closedMonths = 5)
        // Free now plus July to December; June is the current month and is already part of free now.
        assertEquals(money("900"), plan.remainingForYear(currentMonth = 6))
        assertEquals(7, plan.monthsLeft())
        assertEquals(money("128.57"), plan.perMonth(currentMonth = 6))
        assertEquals(money("1200"), plan.plannedYear())
    }

    @Test fun perMonthIsZeroWhenNothingIsLeft() {
        val plan = annualPlanCategory(freeNow = "-700", closedMonths = 5)
        assertEquals(money("-100"), plan.remainingForYear(currentMonth = 6))
        assertEquals(java.math.BigDecimal.ZERO, plan.perMonth(currentMonth = 6))
    }

    @Test fun annualAlertGoesFromExceededToNoSlackToFast() {
        assertEquals(AnnualAlert.EXCEEDED, annualPlanCategory(spentYtd = "1600", envelope = "1500").annualAlert(6))
        assertEquals(AnnualAlert.NO_SLACK, annualPlanCategory(freeNow = "-700").annualAlert(6))
        assertEquals(AnnualAlert.NO_SLACK, annualPlanCategory(pace = AnnualPlanPace.RED).annualAlert(6))
        assertEquals(AnnualAlert.FAST, annualPlanCategory(pace = AnnualPlanPace.AMBER).annualAlert(6))
        assertNull(annualPlanCategory().annualAlert(6))
    }

    @Test fun transfersComeFromWhatEachCategoryReceived() {
        val plan = annualPlanDetails(
            categories = listOf(
                annualPlanCategory(id = 1, receivedFrom = listOf(CategoryAmount(7, money("40")))),
                annualPlanCategory(id = 2, receivedFrom = listOf(CategoryAmount(8, money("60")))),
            ),
        )
        assertEquals(
            listOf(LeftoverTransfer(8, 2, money("60")), LeftoverTransfer(7, 1, money("40"))),
            plan.transfers(),
        )
        assertEquals(2, plan.transfers(month = 1).size)
        assertEquals(0, plan.transfers(month = 2).size)
    }

    @Test fun budgetRowsMixThePlanTheYearToDateAndTheLeftovers() {
        val plan = annualPlanDetails(
            categories = listOf(annualPlanCategory(id = 1, receivedFrom = listOf(CategoryAmount(7, money("40"))))),
            leftBudgetMonths = listOf(LeftBudgetMonth(1, money("25"), listOf(CategoryAmount(7, money("25"))))),
        )
        val summary = yearSummary(categories = listOf(yearSummaryCategory(7, "Food", "600", "550")))
        val config = AnnualPlanConfig(
            year = 2026, version = 3, isInherited = false, inheritedFromYear = null,
            margins = listOf(AnnualPlanMargin(1, money("300"))),
            routes = listOf(AnnualPlanRoute(7, 1, 60)),
        )

        val rows = buildBudgetAnnualRows(year = 2026, month = 1, plan = plan, summary = summary, config = config)

        val planned = rows.rows.getValue(1)
        assertEquals(listOf(CategoryAmount(7, money("40"))), planned.received)
        assertNull(planned.ytd)
        assertNull(planned.leftBudget)
        val food = rows.rows.getValue(7)
        assertEquals(listOf(CategoryAmount(1, money("40"))), food.sent)
        assertEquals(money("25"), food.leftBudget)
        assertEquals(BudgetRowAnnual.YearToDate(money("600"), money("550"), 6), food.ytd)
        assertEquals(listOf(AnnualPlanRoute(7, 1, 60)), food.rules)
        assertEquals(true, food.isMonthClosed)
        assertEquals("Food", rows.categoryNames[7])
        assertEquals("Car", rows.categoryNames[1])
    }

    @Test fun openMonthsShowNoTransfersYet() {
        val plan = annualPlanDetails(
            categories = listOf(annualPlanCategory(id = 1, receivedFrom = listOf(CategoryAmount(7, money("40"))))),
        )
        val rows = buildBudgetAnnualRows(year = 2026, month = 6, plan = plan, summary = null, config = null)
        assertEquals(false, rows.rows.getValue(1).isMonthClosed)
        assertEquals(emptyList<CategoryAmount>(), rows.rows.getValue(1).received)
    }

    @Test fun yearPlanBalanceTakesTheMarginsFromThePlannedIncome() {
        val summary = yearSummary(categories = emptyList(), lastMonthToDate = 0).let {
            it.copy(totals = it.totals.copy(plannedYear = money("31200"), plannedIncomeYear = money("38400")))
        }
        val plan = annualPlanDetails(
            categories = listOf(annualPlanCategory(id = 1, margin = "1200"), annualPlanCategory(id = 2, margin = "600")),
        )

        val balance = yearPlanBalance(summary, plan)!!

        assertEquals(money("5400"), balance.balance)
        assertEquals(14, balance.shareOfIncome)
        assertEquals(money("1800"), balance.margins)
        assertEquals(money("-12600"), yearPlanBalance(summary.copy(totals = summary.totals.copy(plannedIncomeYear = money("20400"))), plan)!!.balance)
    }

    @Test fun yearPlanBalanceNeedsIncomeFromTheServerAndSomethingPlanned() {
        val summary = yearSummary(categories = emptyList())
        assertNull(yearPlanBalance(summary, null))
        assertNull(yearPlanBalance(summary.copy(totals = summary.totals.copy(plannedIncomeYear = money("0"))), null))
        val withoutIncome = yearPlanBalance(
            summary.copy(totals = summary.totals.copy(plannedIncomeYear = money("0"), plannedYear = money("100"))),
            null,
        )!!
        assertNull(withoutIncome.shareOfIncome)
        assertEquals(money("-100"), withoutIncome.balance)
    }
}
