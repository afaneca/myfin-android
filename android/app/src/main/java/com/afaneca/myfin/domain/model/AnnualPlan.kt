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
    val totalFreeNow: BigDecimal,
    val categoriesToWatch: Int,
    val totalRouted: BigDecimal,
)

data class AnnualPlanMargin(
    val categoryId: Int,
    val margin: BigDecimal,
)

data class AnnualPlanRoute(
    val sourceCategoryId: Int,
    val destinationCategoryId: Int,
    val percent: Int,
)

/** Yearly margins and leftover destinations configured for a year. */
data class AnnualPlanConfig(
    val year: Int,
    val version: Int,
    val isInherited: Boolean,
    val inheritedFromYear: Int?,
    val margins: List<AnnualPlanMargin>,
    val routes: List<AnnualPlanRoute>,
)
