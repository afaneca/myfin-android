package com.afaneca.myfin.domain.model

import java.math.BigDecimal

data class MonthBudgetSummary(
    val month: Int,
    val year: Int,
    val daysLeft: Int,
    val planned: BigDecimal,
    val spent: BigDecimal,
    val budgetId: Int? = null,
    /** The month's categories that count for the budget, with what each planned and spent. */
    val categories: List<MonthBudgetCategory> = emptyList(),
) {
    /** Spending alone does not make a budget: something has to be planned. */
    val hasBudget: Boolean
        get() = planned.signum() > 0

    val isOverBudget: Boolean
        get() = hasBudget && spent > planned

    /** Negative when over budget. */
    val remaining: BigDecimal
        get() = planned - spent

    /** Share of the planned amount already spent, from 0 to 1. */
    val spentFraction: Float
        get() = when {
            isOverBudget -> 1f
            !hasBudget -> 0f
            else -> (spent.toFloat() / planned.toFloat()).coerceIn(0f, 1f)
        }
}

data class MonthBudgetCategory(
    val id: Int,
    val name: String,
    val colorGradient: String?,
    val iconKey: String?,
    val planned: BigDecimal,
    val spent: BigDecimal,
) {
    /** Negative when the category went over its budget. */
    val left: BigDecimal
        get() = planned - spent

    val isOver: Boolean
        get() = left.signum() < 0

    /** Share of the month's budget already spent, from 0 to 1; full when over. */
    val spentShare: Float
        get() = share(spent, planned)

    /** Planned something, or spent without a plan. */
    val hasBudget: Boolean
        get() = planned.signum() > 0 || spent.signum() > 0
}
