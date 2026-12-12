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
    /** Named items the planned amount is split into, in display order. Empty when it is a single amount. */
    val expenseItems: List<BudgetItem> = emptyList(),
    val incomeItems: List<BudgetItem> = emptyList(),
    /** False when the instance is too old to store items. */
    val supportsItems: Boolean = true,
) {
    fun plannedAmount(isExpenses: Boolean): BigDecimal = if (isExpenses) plannedExpenses else plannedIncome

    fun items(isExpenses: Boolean): List<BudgetItem> = if (isExpenses) expenseItems else incomeItems
}

data class BudgetItem(
    val label: String,
    val amount: BigDecimal,
)

/** Replaces the items of one category and direction. An empty list turns the planned amount into a single amount. */
data class BudgetBreakdownUpdate(
    val categoryId: Int,
    val isExpenses: Boolean,
    val items: List<BudgetItem>,
)
