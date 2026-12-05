package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Category
import com.afaneca.myfin.domain.repository.CategoryGateway
import javax.inject.Inject

class GetCategoriesUseCase @Inject constructor(
    private val categoryGateway: CategoryGateway,
) : BaseUseCase<Unit, List<Category>, DomainError> {
    override suspend fun invoke(params: Unit): Result<List<Category>, DomainError> =
        categoryGateway.getCategories()
}
