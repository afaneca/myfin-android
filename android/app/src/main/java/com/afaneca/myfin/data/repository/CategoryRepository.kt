package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.model.toDomain
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Category
import com.afaneca.myfin.domain.repository.CategoryGateway
import javax.inject.Inject

class CategoryRepository @Inject constructor(
    private val networkDataSource: NetworkDataSource,
) : CategoryGateway {
    override suspend fun getCategories(): Result<List<Category>, DomainError> =
        when (val result = networkDataSource.getCategories()) {
            is Result.Error -> result
            is Result.Success -> Result.Success(result.data.map { it.toDomain() })
        }

    override suspend fun createCategory(
        name: String,
        description: String?,
        colorGradient: String,
        iconKey: String,
        status: String,
        excludeFromBudgets: Boolean,
    ): Result<Unit, DomainError> = networkDataSource.createCategory(
        name = name,
        description = description,
        colorGradient = colorGradient,
        iconKey = iconKey,
        status = status,
        excludeFromBudgets = excludeFromBudgets,
    )

    override suspend fun updateCategory(
        categoryId: Int,
        name: String,
        description: String?,
        colorGradient: String,
        iconKey: String,
        status: String,
        excludeFromBudgets: Boolean,
    ): Result<Unit, DomainError> = networkDataSource.updateCategory(
        categoryId = categoryId,
        name = name,
        description = description,
        colorGradient = colorGradient,
        iconKey = iconKey,
        status = status,
        excludeFromBudgets = excludeFromBudgets,
    )

    override suspend fun deleteCategory(categoryId: Int): Result<Unit, DomainError> =
        networkDataSource.deleteCategory(categoryId)
}
