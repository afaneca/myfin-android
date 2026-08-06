package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.repository.BudgetGateway
import javax.inject.Inject

class GetBudgetDetailsUseCase @Inject constructor(
    private val budgetGateway: BudgetGateway,
) {
    suspend operator fun invoke(budgetId: Int): Result<BudgetDetails, DomainError> =
        budgetGateway.getBudgetDetails(budgetId)
}
