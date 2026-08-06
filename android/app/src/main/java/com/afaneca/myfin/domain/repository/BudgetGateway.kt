package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.FilteredResultsByPage

interface BudgetGateway {
    suspend fun getBudgetsListByPage(
        page: Int,
        pageSize: Int,
        query: String? = null,
        status: String? = null,
    ): Result<FilteredResultsByPage<Budget>, DomainError>

    suspend fun getBudgetDetails(
        budgetId: Int,
    ): Result<BudgetDetails, DomainError>
}
