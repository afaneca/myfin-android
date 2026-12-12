package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.BudgetItem
import com.afaneca.myfin.domain.repository.BudgetGateway
import java.math.BigDecimal
import javax.inject.Inject

/** Saves the items of one category and direction, whose planned amount becomes their sum. */
class SaveBudgetBreakdownUseCase @Inject constructor(
    private val budgetGateway: BudgetGateway,
) {
    suspend operator fun invoke(params: Params): Result<Unit, DomainError> {
        val (items, plannedAmount) = when (val plan = params.plan) {
            is Plan.Items -> plan.items to plan.items.fold(BigDecimal.ZERO) { total, item -> total + item.amount }
            is Plan.SingleAmount -> emptyList<BudgetItem>() to plan.amount
        }
        val updatedBudget = params.budget.copy(
            categories = params.budget.categories.map { category ->
                when {
                    category.id != params.categoryId -> category
                    params.showExpenses -> category.copy(plannedExpenses = plannedAmount, expenseItems = items)
                    else -> category.copy(plannedIncome = plannedAmount, incomeItems = items)
                }
            },
        )

        return budgetGateway.updateBudget(
            budgetId = params.budgetId,
            budget = updatedBudget,
            observations = params.budget.observations.orEmpty(),
            breakdown = BudgetBreakdownUpdate(
                categoryId = params.categoryId,
                isExpenses = params.showExpenses,
                items = items,
            ),
        )
    }

    sealed interface Plan {
        data class Items(val items: List<BudgetItem>) : Plan

        /** Removes the items and plans [amount] for the whole category. */
        data class SingleAmount(val amount: BigDecimal) : Plan
    }

    data class Params(
        val budgetId: Int,
        val budget: BudgetDetails,
        val categoryId: Int,
        val showExpenses: Boolean,
        val plan: Plan,
    )
}
