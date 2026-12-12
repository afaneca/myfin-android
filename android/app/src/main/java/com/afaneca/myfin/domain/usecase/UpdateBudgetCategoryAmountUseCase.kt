package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.repository.BudgetGateway
import java.math.BigDecimal
import javax.inject.Inject

/** Changes the planned amount of a category without items. With items, use [SaveBudgetBreakdownUseCase]. */
class UpdateBudgetCategoryAmountUseCase @Inject constructor(
    private val budgetGateway: BudgetGateway,
) {
    suspend operator fun invoke(params: Params): Result<Unit, DomainError> {
        val updatedBudget = params.budget.copy(
            categories = params.budget.categories.map { category ->
                if (category.id != params.categoryId) {
                    category
                } else if (params.showExpenses) {
                    category.copy(plannedExpenses = params.plannedAmount)
                } else {
                    category.copy(plannedIncome = params.plannedAmount)
                }
            },
        )

        return budgetGateway.updateBudget(
            budgetId = params.budgetId,
            budget = updatedBudget,
            observations = params.budget.observations.orEmpty(),
        )
    }

    data class Params(
        val budgetId: Int,
        val budget: BudgetDetails,
        val categoryId: Int,
        val showExpenses: Boolean,
        val plannedAmount: BigDecimal,
    )
}
