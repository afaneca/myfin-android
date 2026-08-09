package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.repository.BudgetGateway
import javax.inject.Inject

class UpdateBudgetDescriptionUseCase @Inject constructor(
    private val budgetGateway: BudgetGateway,
) {
    suspend operator fun invoke(params: Params): Result<Unit, DomainError> =
        budgetGateway.updateBudget(
            budgetId = params.budgetId,
            budget = params.budget,
            observations = params.observations,
        )

    data class Params(
        val budgetId: Int,
        val budget: BudgetDetails,
        val observations: String,
    )
}
