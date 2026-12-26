package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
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

    /**
     * Saves the planned totals of every category. Items stay as they are, except for the category and direction
     * in [breakdown]. Fails with [DomainError.Conflict] when a total no longer matches the items on the server.
     */
    suspend fun updateBudget(
        budgetId: Int,
        budget: BudgetDetails,
        observations: String,
        breakdown: BudgetBreakdownUpdate? = null,
    ): Result<Unit, DomainError>

    /** Creates an empty, open budget for [month]/[year] and gives its id. */
    suspend fun createBudget(month: Int, year: Int): Result<Int, DomainError>

    suspend fun updateBudgetStatus(
        budgetId: Int,
        isOpen: Boolean,
    ): Result<Unit, DomainError>
}
