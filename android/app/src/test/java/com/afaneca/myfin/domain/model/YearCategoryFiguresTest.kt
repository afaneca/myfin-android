package com.afaneca.myfin.domain.model

import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class YearCategoryFiguresTest {
    private val june = YearTime(YearPhase.RUNNING, 6)

    @Test fun aPastYearHasEndedAFutureOneHasNotStartedAndTheCurrentOneUsesThePlanMonth() {
        assertEquals(YearTime(YearPhase.ENDED, 0), yearTime(2025, null, thisYear = 2026, thisMonth = 6))
        assertEquals(YearTime(YearPhase.NOT_STARTED, 0), yearTime(2027, null, thisYear = 2026, thisMonth = 6))
        assertEquals(YearTime(YearPhase.RUNNING, 6), yearTime(2026, null, thisYear = 2026, thisMonth = 6))
        // Around the turn of a month the server's month wins.
        val plan = annualPlanDetails(currentMonth = 5)
        assertEquals(YearTime(YearPhase.RUNNING, 5), yearTime(2026, plan, thisYear = 2026, thisMonth = 6))
    }

    @Test fun whileTheYearRunsTheMonthLeftComesFromItsBudgetAndThePaceFromTheMonthsLeft() {
        val category = annualPlanCategory(freeNow = "400", spentYtd = "380", expectedToDate = "500")
            .withMonth(6, actual = "40")

        val figures = category.figures(june)

        assertEquals(6, figures.month?.month)
        assertEquals(money("60"), figures.month?.left)
        assertEquals(0.4f, figures.month!!.spentShare, 0.001f)
        // Free now plus the budgets of July to December.
        assertEquals(money("1000"), figures.untilDecember)
        assertEquals(7, figures.monthsLeft)
        assertEquals(money("142.86"), figures.perMonth)
        assertEquals(money("120"), figures.belowPlan)
        assertEquals(PlanGap.BELOW, planGap(figures.belowPlan!!))
    }

    @Test fun anOverspentMonthLeavesANegativeAmountButNeverOverfillsTheTile() {
        val figures = annualPlanCategory().withMonth(6, actual = "130").figures(june)

        assertEquals(money("-30"), figures.month?.left)
        assertEquals(1f, figures.month!!.spentShare)
    }

    @Test fun aMonthWithoutABudgetHasNoMonthFigures() {
        val figures = annualPlanCategory().withMonth(6, hasBudget = false).figures(june)

        assertNull(figures.month)
    }

    @Test fun anEndedYearHasNoMonthInProgressNorAPace() {
        val category = annualPlanCategory(closedMonths = 12, freeNow = "250", spentYtd = "1250", envelope = "1500")

        val figures = category.figures(YearTime(YearPhase.ENDED, 0))

        assertNull(figures.month)
        assertEquals(money("250"), figures.untilDecember)
        assertEquals(0, figures.monthsLeft)
        assertNull(figures.perMonth)
        assertEquals(0.8333f, figures.yearSpentShare, 0.001f)
    }

    @Test fun aYearThatHasNotStartedHasNoPlanGapYet() {
        val figures = annualPlanCategory(closedMonths = 0).figures(YearTime(YearPhase.NOT_STARTED, 0))

        assertNull(figures.belowPlan)
        assertEquals(12, figures.monthsLeft)
    }

    @Test fun monthsArePastCurrentOrFuture() {
        val stages = annualPlanCategory().categoryMonths(june).map { it.stage }

        assertEquals(List(5) { MonthStage.PAST } + MonthStage.CURRENT + List(6) { MonthStage.FUTURE }, stages)
        assertEquals(
            List(12) { MonthStage.PAST },
            annualPlanCategory().categoryMonths(YearTime(YearPhase.ENDED, 0)).map { it.stage },
        )
    }

    @Test fun planGapIgnoresDifferencesBelowOneUnit() {
        assertEquals(PlanGap.ON_PLAN, planGap(money("0.99")))
        assertEquals(PlanGap.ON_PLAN, planGap(money("-0.99")))
        assertEquals(PlanGap.ABOVE, planGap(money("-1")))
    }

    @Test fun theBreakdownAddsUpToWhatIsLeftUntilDecember() {
        // Margin 300, five closed months spent as planned and June still to spend: 300 + 100 free now.
        val plain = annualPlanCategory(freeNow = "400").remainingBreakdown(6)
        assertEquals(money("1200"), plain.budgets)
        assertEquals(money("300"), plain.margin)
        assertEquals(money("500"), plain.spent)
        assertEquals(money("1000"), plain.total)
        assertEquals(money("0"), plain.other)

        val withMoves = annualPlanCategory(freeNow = "350").copy(
            account = AnnualPlanAccount(
                margin = money("300"), keptSurplus = money("0"), overspent = money("0"), leftBudget = money("0"),
                received = money("0"), routedOut = money("0"),
                moves = listOf(AnnualPlanAccountMove(1, 2, money("-50"), 0)),
                thisMonthRemaining = money("100"), freeNow = money("350"),
            ),
        ).remainingBreakdown(6)
        assertEquals(money("-50"), withMoves.moved)
        assertEquals(money("0"), withMoves.other)
    }

    @Test fun theOverviewAddsUpTheYearAndCountsCategoriesBelowAndAbovePlan() {
        val plan = annualPlanDetails(
            categories = listOf(
                annualPlanCategory(id = 1, freeNow = "400", spentYtd = "400", expectedToDate = "500"),
                annualPlanCategory(id = 2, freeNow = "-200", spentYtd = "700", expectedToDate = "500"),
                annualPlanCategory(id = 3, freeNow = "100"),
            ),
        )

        val overview = yearOverview(plan, june)

        assertEquals(money("2100"), overview.total)
        assertEquals(YearOverview(overview.total, categories = 3, below = 1, above = 1), overview)
    }

    @Test fun inDecemberTheServerGivesNoPaceSoNothingIsBelowOrAbovePlan() {
        val december = YearTime(YearPhase.RUNNING, 12)
        val plan = annualPlanDetails(
            currentMonth = 12,
            closedMonths = 11,
            categories = listOf(
                annualPlanCategory(id = 1, closedMonths = 11, spentYtd = "400", expectedToDate = "500", pace = AnnualPlanPace.NONE),
                annualPlanCategory(id = 2, closedMonths = 11, spentYtd = "700", expectedToDate = "500", pace = AnnualPlanPace.NONE),
            ),
        )

        val figures = plan.categories.map { it.figures(december) }
        val overview = yearOverview(plan, december)

        figures.forEach {
            assertNull(it.belowPlan)
            // One month left: no monthly pace that would repeat the amount left.
            assertNull(it.perMonth)
        }
        assertEquals(0, overview.below)
        assertEquals(0, overview.above)
    }

    @Test fun withoutAMarginTheYearPillComparesSpendingWithTheBudgetsSoFar() {
        val december = YearTime(YearPhase.RUNNING, 12)
        val under = yearSummaryCategory(1, "Café", plannedYtd = "120", actualYtd = "95").figures(december)
        assertEquals(money("25"), under.budgetGap)
        val over = yearSummaryCategory(2, "Fun", plannedYtd = "120", actualYtd = "150").figures(december)
        assertEquals(money("-30"), over.budgetGap)
        val nothing = yearSummaryCategory(3, "Pets", plannedYtd = "0", actualYtd = "0").figures(december)
        assertNull(nothing.budgetGap)
        // With a margin the pace says it instead.
        assertNull(annualPlanCategory().figures(december).budgetGap)
        assertEquals(money("25"), under.yearRemaining)
        assertEquals(money("-30"), over.yearRemaining)
        assertNull(nothing.yearRemaining)
        assertEquals(money("-40"), YearSummaryTotals(money("100"), money("140"), money("0"), money("120")).budgetGap)
    }

    @Test fun withoutAMarginTheYearCountsTheBudgetsSoFarUntilDecember() {
        // Budgets so far 60, spent 40; the year's twelve budgets add up to more.
        val category = com.afaneca.myfin.testing.yearSummaryCategory(1, "Café", plannedYtd = "60", actualYtd = "40")
        val june = category.figures(YearTime(YearPhase.RUNNING, 6))
        assertEquals(money("20"), june.yearLeft)
        assertEquals(money("20"), june.yearRemaining)
        assertTrue(june.isSoFar)
        assertFalse(category.figures(YearTime(YearPhase.RUNNING, 12)).isSoFar)
        assertFalse(category.figures(YearTime(YearPhase.ENDED, 0)).isSoFar)
    }

    @Test fun theMonthIsOnTrackWithinFivePointsOfTheDaysGoneAndFastBeyond() {
        fun month(spent: String, planned: String = "100", stage: MonthStage = MonthStage.CURRENT) =
            CategoryMonth(12, stage, hasBudget = true, planned = money(planned), spent = money(spent))
        // Day 10 of 20: half the month gone, so up to 55% spent is on track.
        assertEquals(MonthPace.ON_TRACK, month("55").pace(dayOfMonth = 10, daysInMonth = 20))
        assertEquals(MonthPace.FAST, month("56").pace(dayOfMonth = 10, daysInMonth = 20))
        // The first seven days show no pace; from the eighth it shows.
        assertNull(month("50").pace(dayOfMonth = 1, daysInMonth = 31))
        assertNull(month("50").pace(dayOfMonth = 7, daysInMonth = 31))
        assertEquals(MonthPace.FAST, month("50").pace(dayOfMonth = 8, daysInMonth = 31))
        assertEquals(MonthPace.ON_TRACK, month("30").pace(dayOfMonth = 8, daysInMonth = 31))
        // From 95% spent there is no pace either.
        assertEquals(MonthPace.ON_TRACK, month("94").pace(dayOfMonth = 31, daysInMonth = 31))
        assertNull(month("95").pace(dayOfMonth = 31, daysInMonth = 31))
        // No badge once over budget, without a budget, or outside the current month.
        assertNull(month("101").pace(dayOfMonth = 31, daysInMonth = 31))
        assertNull(month("0", planned = "0").pace(dayOfMonth = 10, daysInMonth = 31))
        assertNull(month("10", stage = MonthStage.PAST).pace(dayOfMonth = 10, daysInMonth = 31))
        assertNull((null as CategoryMonth?).pace(dayOfMonth = 10, daysInMonth = 31))
    }

    @Test fun monthsTheServerEstimatedFromTheLastBudgetAreFlagged() {
        val category = annualPlanCategory()
        assertEquals(false, category.hasEstimatedMonths)
        val estimated = category.copy(months = category.months.map { it.copy(isEstimate = it.month > 6) })
        assertEquals(true, estimated.hasEstimatedMonths)
    }

    @Test fun withoutAMarginTheMonthLeadsAndTheYearIsWhatIsLeftOfItsBudgets() {
        val december = YearTime(YearPhase.RUNNING, 12)
        val category = yearSummaryCategory(1, "Café", plannedYtd = "120", actualYtd = "95").let { summary ->
            summary.copy(months = summary.months.map { if (it.month == 12) it.copy(actual = money("15")) else it })
        }

        val figures = category.figures(december)

        assertEquals(12, figures.month?.month)
        assertEquals(money("-5"), figures.month?.left)
        assertEquals(1f, figures.month!!.spentShare)
        assertNull(figures.untilDecember)
        // Twelve budgets of 10 minus what was spent this year.
        assertEquals(money("25"), figures.yearLeft)
        assertEquals(money("120"), figures.yearBudget)
    }

    @Test fun withoutAMarginOrABudgetThisMonthThereIsNoMonthAndTheYearStillHasAFigure() {
        val december = YearTime(YearPhase.RUNNING, 12)
        val category = yearSummaryCategory(1, "Gifts", plannedYtd = "110", actualYtd = "40").let { summary ->
            summary.copy(months = summary.months.map { if (it.month == 12) it.copy(hasBudget = false, planned = money("0")) else it })
        }

        val figures = category.figures(december)

        assertNull(figures.month)
        assertEquals(money("70"), figures.yearLeft)
    }

    @Test fun aMonthWhoseBudgetPlansNothingForTheCategoryCountsAsWithoutABudget() {
        val category = yearSummaryCategory(1, "Gifts", plannedYtd = "110", actualYtd = "0").let { summary ->
            summary.copy(months = summary.months.map { if (it.month == 12) it.copy(planned = money("0")) else it })
        }

        assertNull(category.figures(YearTime(YearPhase.RUNNING, 12)).month)
    }

    @Test fun aCategoryWithoutAnyBudgetHasNoYearFigure() {
        val category = yearSummaryCategory(1, "Gifts", plannedYtd = "0", actualYtd = "40").let { summary ->
            summary.copy(months = summary.months.map { it.copy(hasBudget = false, planned = money("0")) })
        }

        assertNull(category.figures(YearTime(YearPhase.ENDED, 0)).yearLeft)
    }

    @Test fun withoutMarginsTheOverviewIsTheSpendingAgainstTheBudgets() {
        val summary = yearSummary(
            categories = listOf(
                yearSummaryCategory(1, "Car", plannedYtd = "500", actualYtd = "400"),
                yearSummaryCategory(2, "Café", plannedYtd = "100", actualYtd = "150"),
                yearSummaryCategory(3, "Gifts", plannedYtd = "100", actualYtd = "50", excluded = true),
            ),
        )

        val overview = yearOverview(summary)

        assertEquals(2, overview.categories)
        assertEquals(1, overview.below)
        assertEquals(1, overview.above)
    }

    @Test fun theNoteShowsRulesFirstThenWhereMoneyComesFromThenThePace() {
        val category = annualPlanCategory(id = 1, freeNow = "400")
        val figures = category.figures(june)
        val sending = listOf(AnnualPlanRoute(1, 7, 50))
        val sendingTwice = sending + AnnualPlanRoute(1, 8, 20)
        val receiving = listOf(AnnualPlanRoute(9, 1, 30))

        assertEquals(MarginNote.Sends(50, listOf(7)), category.marginNote(sending, figures))
        assertEquals(MarginNote.Sends(null, listOf(7, 8)), category.marginNote(sendingTwice, figures))
        assertEquals(MarginNote.Receives(listOf(9)), category.marginNote(receiving, figures))
        assertEquals(MarginNote.SurplusLeaves, category.copy(keepsSurplus = false).marginNote(emptyList(), figures))
        assertEquals(MarginNote.PerMonth(money("142.86")), category.marginNote(emptyList(), figures))
    }

    @Test fun theBudgetOfAMonthIsFoundByYearAndMonth() {
        val budgets = listOf(budget(id = 3, month = 5, year = 2026), budget(id = 4, month = 6, year = 2026))

        assertEquals(4, budgets.budgetIdFor(2026, 6))
        assertNull(budgets.budgetIdFor(2026, 7))
        assertNull(budgets.budgetIdFor(2025, 6))
    }

    @Test fun overPlanPercentOnlyCountsWhatIsAboveAPlan() {
        assertEquals(24, overPlanPercent(money("100"), money("124")))
        assertNull(overPlanPercent(money("100"), money("90")))
        assertNull(overPlanPercent(money("0"), money("90")))
    }

    private fun AnnualPlanCategory.withMonth(month: Int, actual: String = "0", hasBudget: Boolean = true) = copy(
        months = months.map { if (it.month == month) it.copy(actual = money(actual), hasBudget = hasBudget) else it },
    )

    private fun budget(id: Int, month: Int, year: Int) = Budget(
        id = id, month = month, year = year, observations = null, isOpen = true,
        balance = money("0"), income = money("0"), expenses = money("0"), savingsRatePercentage = null,
    )
}
