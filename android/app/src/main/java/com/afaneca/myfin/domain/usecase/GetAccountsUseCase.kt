package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.UserAccount
import com.afaneca.myfin.domain.repository.AccountGateway
import javax.inject.Inject

class GetAccountsUseCase @Inject constructor(
    private val accountGateway: AccountGateway,
) : BaseUseCase<Unit, List<UserAccount>, DomainError> {
    override suspend operator fun invoke(params: Unit): Result<List<UserAccount>, DomainError> {
        return accountGateway.getAccounts()
    }
}

