package com.afaneca.myfin.domain.model

import java.math.BigDecimal

enum class StatsDimension {
    CATEGORY,
    ENTITY,
    TAG,
}

data class StatsDashboardData(
    val projections: List<StatsProjection>,
    val balanceEvolution: List<StatsBalancePoint>,
    val counters: StatsCounters,
    val yearlyDistribution: StatsYearlyDistribution,
    val monthlyDistribution: List<StatsMonthlyCategory>,
    val year: Int,
)

data class StatsProjection(
    val month: Int,
    val year: Int,
    val plannedFinalBalance: BigDecimal,
)

data class StatsBalancePoint(
    val month: Int,
    val year: Int,
    val balance: BigDecimal,
)

data class StatsCounters(
    val transactions: Int,
    val entities: Int,
    val categories: Int,
    val accounts: Int,
    val budgets: Int,
    val rules: Int,
    val tags: Int,
    val goals: Int,
)

data class StatsYearlyDistribution(
    val firstTransactionYear: Int?,
    val categories: List<StatsYearlyItem>,
    val entities: List<StatsYearlyItem>,
    val tags: List<StatsYearlyItem>,
)

data class StatsYearlyItem(
    val id: Int,
    val name: String,
    val income: BigDecimal,
    val expense: BigDecimal,
)

data class StatsMonthlyCategory(
    val id: Int,
    val name: String,
    val colorGradient: String?,
    val iconKey: String?,
    val income: BigDecimal,
    val expense: BigDecimal,
    val plannedExpense: BigDecimal,
    val isExcludedFromBudgets: Boolean,
)

data class StatsEvolutionPoint(
    val month: Int,
    val year: Int,
    val value: BigDecimal,
)
