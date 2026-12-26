package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.model.toDomain
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.common.map
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import com.afaneca.myfin.domain.repository.BudgetGateway
import javax.inject.Inject

class BudgetRepository @Inject constructor(
    private val networkDataSource: NetworkDataSource,
) : BudgetGateway {
    override suspend fun getBudgetsListByPage(
        page: Int,
        pageSize: Int,
        query: String?,
        status: String?,
    ): Result<FilteredResultsByPage<Budget>, DomainError> {
        return networkDataSource.getBudgetsListByPage(
            page = page,
            pageSize = pageSize,
            query = query,
            status = status,
        ).map { response ->
            response.toDomain { it.toDomain() }
        }
    }
    override suspend fun getBudgetDetails(
        budgetId: Int,
    ): Result<BudgetDetails, DomainError> {
        return networkDataSource.getBudgetDetails(budgetId).map { it.toDomain() }
    }

    override suspend fun updateBudget(
        budgetId: Int,
        budget: BudgetDetails,
        observations: String,
        breakdown: BudgetBreakdownUpdate?,
    ): Result<Unit, DomainError> {
        return networkDataSource.updateBudget(
            budgetId = budgetId,
            budget = budget,
            observations = observations,
            breakdown = breakdown,
        )
    }

    override suspend fun createBudget(month: Int, year: Int): Result<Int, DomainError> =
        networkDataSource.createBudget(month = month, year = year)

    override suspend fun updateBudgetStatus(
        budgetId: Int,
        isOpen: Boolean,
    ): Result<Unit, DomainError> {
        return networkDataSource.updateBudgetStatus(
            budgetId = budgetId,
            isOpen = isOpen,
        )
    }
}
