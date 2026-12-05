package com.afaneca.myfin.domain.model

import java.math.BigDecimal

data class BudgetDetails(
    val month: Int,
    val year: Int,
    val observations: String?,
    val isOpen: Boolean,
    val initialBalance: BigDecimal,
    val essentialExpenses: BigDecimal,
    val transactionCount: Int?,
    val categories: List<BudgetCategory>,
)

data class BudgetCategory(
    val id: Int,
    val name: String,
    val description: String?,
    val colorGradient: String?,
    val iconKey: String? = null,
    val isExcludedFromBudgets: Boolean,
    val plannedIncome: BigDecimal,
    val plannedExpenses: BigDecimal,
    val currentIncome: BigDecimal,
    val currentExpenses: BigDecimal,
)
