package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.CategoryGateway
import javax.inject.Inject

class DeleteCategoryUseCase @Inject constructor(
    private val categoryGateway: CategoryGateway,
) : BaseUseCase<DeleteCategoryUseCase.Params, Unit, DomainError> {
    override suspend fun invoke(params: Params): Result<Unit, DomainError> =
        categoryGateway.deleteCategory(params.categoryId)

    data class Params(val categoryId: Int)
}
