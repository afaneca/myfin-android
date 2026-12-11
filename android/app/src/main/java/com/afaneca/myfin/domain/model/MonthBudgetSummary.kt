package com.afaneca.myfin.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

data class MonthBudgetSummary(
    val month: Int,
    val year: Int,
    val daysLeft: Int,
    val planned: BigDecimal,
    val spent: BigDecimal,
    val budgetId: Int? = null,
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

    /** Null without a budget, when over budget or on the last day of the month. */
    val availablePerDay: BigDecimal?
        get() = if (!hasBudget || isOverBudget || daysLeft <= 0) {
            null
        } else {
            remaining.divide(daysLeft.toBigDecimal(), 2, RoundingMode.DOWN)
        }
}
