package com.afaneca.myfin.domain.model

import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.TimeZone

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

    @Test fun yearActivityListsRuleTransfersLeftoversAndMovesNewestFirst() {
        val march = java.time.LocalDate.of(2026, 3, 10).atStartOfDay(java.time.ZoneOffset.UTC).toEpochSecond()
        val car = annualPlanCategory(id = 1, receivedFrom = listOf(CategoryAmount(7, money("40")))).let {
            it.copy(
                account = AnnualPlanAccount(
                    margin = money("300"), keptSurplus = money("0"), overspent = money("0"), leftBudget = money("0"),
                    received = money("40"), routedOut = money("0"),
                    moves = listOf(
                        AnnualPlanAccountMove(id = 5, categoryId = 2, amount = money("-100"), movedTimestamp = march),
                        AnnualPlanAccountMove(id = 6, categoryId = 3, amount = money("25"), movedTimestamp = march),
                    ),
                    thisMonthRemaining = money("0"), freeNow = money("0"),
                ),
            )
        }
        val plan = annualPlanDetails(
            categories = listOf(car),
            leftBudgetMonths = listOf(LeftBudgetMonth(2, money("30"), listOf(CategoryAmount(8, money("30"))))),
        )

        val activity = buildYearActivity(plan, listOf(AnnualPlanRoute(7, 1, 60)), TimeZone.getTimeZone("UTC"))

        assertEquals(
            listOf(
                YearActivityEntry("move-5", 3, YearActivityType.MOVE, 1, 2, money("100"), timestamp = march),
                YearActivityEntry("left-2-8", 2, YearActivityType.LEFT_BUDGET, 8, null, money("30")),
                YearActivityEntry("rule-1-7-1", 1, YearActivityType.RULE, 7, 1, money("40"), percent = 60),
            ),
            activity,
        )
    }

    @Test fun yearActivityTakesTheMonthOfAMoveFromTheTimeZone() {
        // 2026-03-31 23:30 UTC, already April in Lisbon.
        val car = annualPlanCategory(id = 1).copy(
            account = AnnualPlanAccount(
                margin = money("300"), keptSurplus = money("0"), overspent = money("0"), leftBudget = money("0"),
                received = money("0"), routedOut = money("0"),
                moves = listOf(AnnualPlanAccountMove(id = 5, categoryId = 2, amount = money("-100"), movedTimestamp = 1_774_999_800)),
                thisMonthRemaining = money("0"), freeNow = money("0"),
            ),
        )
        val plan = annualPlanDetails(categories = listOf(car))

        fun monthIn(zone: String) =
            buildYearActivity(plan, timeZone = TimeZone.getTimeZone(zone)).single { it.key == "move-5" }.month

        assertEquals(3, monthIn("UTC"))
        assertEquals(4, monthIn("Europe/Lisbon"))
    }
}
