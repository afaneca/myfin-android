package com.afaneca.myfin.testing

import com.afaneca.myfin.domain.model.AnnualPlanCategory
import com.afaneca.myfin.domain.model.AnnualPlanDetails
import com.afaneca.myfin.domain.model.AnnualPlanMonth
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.model.CategoryAmount
import com.afaneca.myfin.domain.model.LeftBudgetMonth
import com.afaneca.myfin.domain.model.YearSummaryCategory
import com.afaneca.myfin.domain.model.YearSummaryMonth
import com.afaneca.myfin.domain.model.YearSummaryTotals
import java.math.BigDecimal

fun money(value: String): BigDecimal = BigDecimal(value).setScale(2)

/** Twelve months of 100 planned each; months up to [closedMonths] are closed with [spentPerMonth] spent. */
fun annualPlanCategory(
    id: Int = 1,
    name: String = "Car",
    margin: String = "300",
    closedMonths: Int = 5,
    spentPerMonth: String = "100",
    pace: AnnualPlanPace = AnnualPlanPace.GREEN,
    freeNow: String = "300",
    spentYtd: String = "500",
    expectedToDate: String = "500",
    envelope: String = "1500",
    receivedFrom: List<CategoryAmount> = emptyList(),
) = AnnualPlanCategory(
    id = id,
    name = name,
    colorGradient = null,
    iconKey = null,
    margin = money(margin),
    closedPool = money(freeNow),
    thisMonthRemaining = money("0"),
    freeNow = money(freeNow),
    envelope = money(envelope),
    spentYtd = money(spentYtd),
    expectedToDate = money(expectedToDate),
    received = receivedFrom.fold(money("0")) { acc, item -> acc + item.amount },
    routedOut = money("0"),
    pace = pace,
    receivedFrom = receivedFrom,
    routedTo = emptyList(),
    months = (1..12).map { month ->
        val isClosed = month <= closedMonths
        AnnualPlanMonth(
            month = month,
            hasBudget = true,
            isEstimate = false,
            isClosed = isClosed,
            planned = money("100"),
            actual = if (isClosed) money(spentPerMonth) else money("0"),
            routedOut = money("0"),
            received = money("0"),
            routedTo = emptyList(),
            receivedFrom = if (month == 1) receivedFrom else emptyList(),
        )
    },
)

fun annualPlanDetails(
    categories: List<AnnualPlanCategory> = listOf(annualPlanCategory()),
    currentMonth: Int = 6,
    closedMonths: Int = 5,
    leftBudgetMonths: List<LeftBudgetMonth> = emptyList(),
) = AnnualPlanDetails(
    currentMonth = currentMonth,
    closedMonths = closedMonths,
    isInherited = false,
    categories = categories,
    leftBudgetTotal = leftBudgetMonths.fold(money("0")) { acc, item -> acc + item.amount },
    leftBudgetMonths = leftBudgetMonths,
    totalFreeNow = money("0"),
    categoriesToWatch = 0,
    totalRouted = money("0"),
)

fun yearSummaryCategory(
    id: Int,
    name: String,
    plannedYtd: String,
    actualYtd: String,
    excluded: Boolean = false,
) = YearSummaryCategory(
    id = id,
    name = name,
    colorGradient = null,
    iconKey = null,
    isExcludedFromBudgets = excluded,
    months = (1..12).map { YearSummaryMonth(it, hasBudget = true, planned = money("10"), actual = money("0")) },
    plannedYtd = money(plannedYtd),
    actualYtd = money(actualYtd),
    unbudgetedActualYtd = money("0"),
    plannedYear = money("120"),
)

fun yearSummary(year: Int = 2026, categories: List<YearSummaryCategory>, lastMonthToDate: Int = 6) = BudgetYearSummary(
    year = year,
    lastMonthToDate = lastMonthToDate,
    budgetMonths = (1..12).toList(),
    categories = categories,
    totals = YearSummaryTotals(money("0"), money("0"), money("0"), money("0")),
)
