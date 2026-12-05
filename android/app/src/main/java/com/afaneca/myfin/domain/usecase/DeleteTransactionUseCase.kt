package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.TransactionGateway
import javax.inject.Inject

class DeleteTransactionUseCase @Inject constructor(
    private val transactionGateway: TransactionGateway,
) : BaseUseCase<DeleteTransactionUseCase.Params, Unit, DomainError> {
    override suspend operator fun invoke(params: Params): Result<Unit, DomainError> {
        return transactionGateway.deleteTransaction(params.transactionId)
    }

    data class Params(val transactionId: Int)
}
