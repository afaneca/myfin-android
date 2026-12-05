package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Transaction
import com.afaneca.myfin.domain.model.TransactionType
import com.afaneca.myfin.domain.repository.TransactionGateway
import javax.inject.Inject

class GetCategoryTransactionsUseCase @Inject constructor(
    private val transactionGateway: TransactionGateway,
) {
    data class Params(
        val month: Int,
        val year: Int,
        val categoryId: Int,
        val type: TransactionType,
    )

    suspend operator fun invoke(params: Params): Result<List<Transaction>, DomainError> =
        transactionGateway.getTransactionsForCategoryInMonth(
            month = params.month,
            year = params.year,
            categoryId = params.categoryId,
            type = params.type,
        )
}
