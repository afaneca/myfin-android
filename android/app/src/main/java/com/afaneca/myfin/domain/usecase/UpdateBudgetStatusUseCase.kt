package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.BudgetGateway
import javax.inject.Inject

class UpdateBudgetStatusUseCase @Inject constructor(
    private val budgetGateway: BudgetGateway,
) {
    suspend operator fun invoke(params: Params): Result<Unit, DomainError> =
        budgetGateway.updateBudgetStatus(
            budgetId = params.budgetId,
            isOpen = params.isOpen,
        )

    data class Params(
        val budgetId: Int,
        val isOpen: Boolean,
    )
}
