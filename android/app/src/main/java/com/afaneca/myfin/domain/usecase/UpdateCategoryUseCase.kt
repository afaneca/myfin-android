package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.CategoryGateway
import javax.inject.Inject

class UpdateCategoryUseCase @Inject constructor(
    private val categoryGateway: CategoryGateway,
) : BaseUseCase<UpdateCategoryUseCase.Params, Unit, DomainError> {
    override suspend fun invoke(params: Params): Result<Unit, DomainError> =
        categoryGateway.updateCategory(
            categoryId = params.categoryId,
            name = params.name,
            description = params.description,
            colorGradient = params.colorGradient,
            iconKey = params.iconKey,
            status = params.status,
            excludeFromBudgets = params.excludeFromBudgets,
        )

    data class Params(
        val categoryId: Int,
        val name: String,
        val description: String?,
        val colorGradient: String,
        val iconKey: String,
        val status: String,
        val excludeFromBudgets: Boolean,
    )
}
