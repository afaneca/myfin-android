package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.BudgetGateway
import javax.inject.Inject

/** Creates an empty, open budget for a month, to be planned on the budget screen. Gives the new budget's id. */
class CreateBudgetUseCase @Inject constructor(
    private val budgetGateway: BudgetGateway,
) {
    suspend operator fun invoke(params: Params): Result<Int, DomainError> =
        budgetGateway.createBudget(month = params.month, year = params.year)

    data class Params(val month: Int, val year: Int)
}
