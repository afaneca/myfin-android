package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.AccountGateway
import javax.inject.Inject

class DeleteAccountUseCase @Inject constructor(
    private val accountGateway: AccountGateway,
) : BaseUseCase<DeleteAccountUseCase.Params, Unit, DomainError> {
    override suspend operator fun invoke(params: Params): Result<Unit, DomainError> {
        return accountGateway.deleteAccount(params.accountId)
    }

    data class Params(val accountId: Int)
}

