package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AccountType
import com.afaneca.myfin.domain.repository.AccountGateway
import javax.inject.Inject

class UpdateAccountUseCase @Inject constructor(
    private val accountGateway: AccountGateway,
) : BaseUseCase<UpdateAccountUseCase.Params, Unit, DomainError> {
    override suspend operator fun invoke(params: Params): Result<Unit, DomainError> {
        return accountGateway.updateAccount(
            accountId = params.accountId,
            name = params.name,
            type = params.type,
            description = params.description,
            status = params.status,
            excludeFromBudgets = params.excludeFromBudgets,
            colorGradient = params.colorGradient,
        )
    }

    data class Params(
        val accountId: Int,
        val name: String,
        val type: AccountType,
        val description: String?,
        val status: String,
        val excludeFromBudgets: Boolean,
        val colorGradient: String?,
    )
}

