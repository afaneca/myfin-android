package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.repository.AccountGateway
import java.math.BigDecimal
import javax.inject.Inject

class CreateAccountUseCase @Inject constructor(
    private val accountGateway: AccountGateway,
) : BaseUseCase<CreateAccountUseCase.Params, Unit, DomainError> {
    override suspend operator fun invoke(params: Params): Result<Unit, DomainError> {
        return accountGateway.createAccount(
            name = params.name,
            type = params.type,
            description = params.description,
            status = params.status,
            excludeFromBudgets = params.excludeFromBudgets,
            currentBalance = params.currentBalance,
            colorGradient = params.colorGradient,
        )
    }

    data class Params(
        val name: String,
        val type: AccountType,
        val description: String?,
        val status: String,
        val excludeFromBudgets: Boolean,
        val currentBalance: BigDecimal,
        val colorGradient: String?,
    )
}

