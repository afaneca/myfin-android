package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Category

interface CategoryGateway {
    suspend fun getCategories(): Result<List<Category>, DomainError>

    suspend fun createCategory(
        name: String,
        description: String?,
        colorGradient: String,
        iconKey: String,
        status: String,
        excludeFromBudgets: Boolean,
    ): Result<Unit, DomainError>

    suspend fun updateCategory(
        categoryId: Int,
        name: String,
        description: String?,
        colorGradient: String,
        iconKey: String,
        status: String,
        excludeFromBudgets: Boolean,
    ): Result<Unit, DomainError>

    suspend fun deleteCategory(categoryId: Int): Result<Unit, DomainError>
}
