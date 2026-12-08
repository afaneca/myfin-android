package com.afaneca.myfin.domain.model

import java.math.BigDecimal

/** Year-to-date budget summary: planned versus spent per expense category since January. */
data class BudgetYearSummary(
    val year: Int,
    /** Last month of [year] that already started (0 when the year has not started, 12 when it ended). */
    val lastMonthToDate: Int,
    val budgetMonths: List<Int>,
    val categories: List<YearSummaryCategory>,
    val totals: YearSummaryTotals,
)

data class YearSummaryTotals(
    val plannedYtd: BigDecimal,
    val actualYtd: BigDecimal,
    val unbudgetedActualYtd: BigDecimal,
    val plannedYear: BigDecimal,
    /** Income totals; null when the server does not send them. */
    val plannedIncomeYtd: BigDecimal? = null,
    val actualIncomeYtd: BigDecimal? = null,
    val plannedIncomeYear: BigDecimal? = null,
)

data class YearSummaryCategory(
    val id: Int,
    val name: String,
    val colorGradient: String?,
    val iconKey: String?,
    val isExcludedFromBudgets: Boolean,
    val months: List<YearSummaryMonth>,
    val plannedYtd: BigDecimal,
    val actualYtd: BigDecimal,
    val unbudgetedActualYtd: BigDecimal,
    val plannedYear: BigDecimal,
)

data class YearSummaryMonth(
    val month: Int,
    val hasBudget: Boolean,
    val planned: BigDecimal,
    val actual: BigDecimal,
)

enum class AnnualPlanPace { GREEN, AMBER, RED, NONE }

data class CategoryAmount(
    val categoryId: Int,
    val amount: BigDecimal,
)

data class AnnualPlanMonth(
    val month: Int,
    val hasBudget: Boolean,
    val isEstimate: Boolean,
    val isClosed: Boolean,
    val planned: BigDecimal,
    val actual: BigDecimal,
    val routedOut: BigDecimal,
    val received: BigDecimal,
    val routedTo: List<CategoryAmount>,
    val receivedFrom: List<CategoryAmount>,
)

/** A category with a yearly margin, as computed by the server for one year. */
data class AnnualPlanCategory(
    val id: Int,
    val name: String,
    val colorGradient: String?,
    val iconKey: String?,
    val margin: BigDecimal,
    val closedPool: BigDecimal,
    val thisMonthRemaining: BigDecimal,
    val freeNow: BigDecimal,
    val envelope: BigDecimal,
    val spentYtd: BigDecimal,
    val expectedToDate: BigDecimal,
    val received: BigDecimal,
    val routedOut: BigDecimal,
    val pace: AnnualPlanPace,
    val receivedFrom: List<CategoryAmount>,
    val routedTo: List<CategoryAmount>,
    val months: List<AnnualPlanMonth>,
    /** When false, the part of a surplus that is not sent elsewhere leaves the budget. */
    val keepsSurplus: Boolean = true,
    val account: AnnualPlanAccount? = null,
)

/**
 * How the money free in a category adds up:
 * freeNow = margin + keptSurplus - overspent + received + moves + thisMonthRemaining.
 */
data class AnnualPlanAccount(
    val margin: BigDecimal,
    val keptSurplus: BigDecimal,
    val overspent: BigDecimal,
    val leftBudget: BigDecimal,
    val received: BigDecimal,
    val routedOut: BigDecimal,
    val moves: List<AnnualPlanAccountMove>,
    val thisMonthRemaining: BigDecimal,
    val freeNow: BigDecimal,
)

/** A manual move seen from one category: positive when money came in, negative when it went out. */
data class AnnualPlanAccountMove(
    val id: Long,
    /** The other category, or null when the money left the budget. */
    val categoryId: Int?,
    val amount: BigDecimal,
    val movedTimestamp: Long,
)

/** Money that left the budget in a closed month, per category without a yearly margin. */
data class LeftBudgetMonth(
    val month: Int,
    val amount: BigDecimal,
    val categories: List<CategoryAmount>,
)

/**
 * Annual planning overview for a year. When the user has annual planning switched off,
 * [isEnabled] is false and [plan] is null.
 */
data class AnnualPlanOverview(
    val year: Int,
    val isEnabled: Boolean,
    val plan: AnnualPlanDetails? = null,
)

data class AnnualPlanDetails(
    /** Month in progress (1-12), or 0 when the year is not the current one. */
    val currentMonth: Int,
    val closedMonths: Int,
    val isInherited: Boolean,
    val categories: List<AnnualPlanCategory>,
    val leftBudgetTotal: BigDecimal,
    val leftBudgetMonths: List<LeftBudgetMonth>,
    /** Part of [leftBudgetTotal] that was moved out of the budget by hand. */
    val leftBudgetMoved: BigDecimal = BigDecimal.ZERO,
    val totalFreeNow: BigDecimal,
    val categoriesToWatch: Int,
    val totalRouted: BigDecimal,
)

data class AnnualPlanMargin(
    val categoryId: Int,
    val margin: BigDecimal,
    /** When false, the part of a surplus that is not sent elsewhere leaves the budget. */
    val keepsSurplus: Boolean = true,
)

/** Balance moved by hand from one category to another, or out of the budget when [destinationCategoryId] is null. */
data class AnnualPlanMove(
    val id: Long? = null,
    val sourceCategoryId: Int,
    val destinationCategoryId: Int?,
    val amount: BigDecimal,
    val movedTimestamp: Long? = null,
)

data class AnnualPlanRoute(
    val sourceCategoryId: Int,
    val destinationCategoryId: Int,
    val percent: Int,
)

/** Yearly margins, surplus destinations and manual moves configured for a year. */
data class AnnualPlanConfig(
    val year: Int,
    val version: Int,
    val isInherited: Boolean,
    val inheritedFromYear: Int?,
    val margins: List<AnnualPlanMargin>,
    val routes: List<AnnualPlanRoute>,
    val moves: List<AnnualPlanMove> = emptyList(),
)
