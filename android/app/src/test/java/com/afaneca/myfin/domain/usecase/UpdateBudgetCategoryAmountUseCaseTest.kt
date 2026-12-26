package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import com.afaneca.myfin.domain.repository.BudgetGateway
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateBudgetCategoryAmountUseCaseTest {
    @Test
    fun updatesOnlyTheSelectedExpensePlannedAmount() {
        val budget = budgetDetails(
            categories = listOf(
                category(id = 1, plannedExpenses = "50", plannedIncome = "10"),
                category(id = 2, plannedExpenses = "80", plannedIncome = "20"),
            ),
        )
        val gateway = CapturingBudgetGateway()

        val result = kotlinx.coroutines.runBlocking {
            UpdateBudgetCategoryAmountUseCase(gateway)(
                UpdateBudgetCategoryAmountUseCase.Params(
                    budgetId = 12,
                    budget = budget,
                    categoryId = 1,
                    showExpenses = true,
                    plannedAmount = BigDecimal("125.50"),
                ),
            )
        }

        assertTrue(result is Result.Success)
        assertEquals("125.50", gateway.updatedBudget?.categories?.get(0)?.plannedExpenses?.toPlainString())
        assertEquals("10", gateway.updatedBudget?.categories?.get(0)?.plannedIncome?.toPlainString())
        assertEquals("80", gateway.updatedBudget?.categories?.get(1)?.plannedExpenses?.toPlainString())
        assertEquals("12", gateway.updatedBudgetId?.toString())
    }

    private class CapturingBudgetGateway : BudgetGateway {
        var updatedBudgetId: Int? = null
        var updatedBudget: BudgetDetails? = null

        override suspend fun getBudgetsListByPage(
            page: Int,
            pageSize: Int,
            query: String?,
            status: String?,
        ): Result<FilteredResultsByPage<Budget>, DomainError> = error("Not used")

        override suspend fun getBudgetDetails(
            budgetId: Int,
        ): Result<BudgetDetails, DomainError> = error("Not used")

        override suspend fun updateBudget(
            budgetId: Int,
            budget: BudgetDetails,
            observations: String,
            breakdown: BudgetBreakdownUpdate?,
        ): Result<Unit, DomainError> {
            updatedBudgetId = budgetId
            updatedBudget = budget
            return Result.Success(Unit)
        }

        override suspend fun updateBudgetStatus(
            budgetId: Int,
            isOpen: Boolean,
        ): Result<Unit, DomainError> = error("Not used")

        override suspend fun createBudget(month: Int, year: Int): Result<Int, DomainError> = error("Not used")
    }

    private fun budgetDetails(categories: List<BudgetCategory>) = BudgetDetails(
        month = 8,
        year = 2026,
        observations = "Notes",
        isOpen = true,
        initialBalance = BigDecimal.ZERO,
        essentialExpenses = BigDecimal.ZERO,
        transactionCount = 0,
        categories = categories,
    )

    private fun category(
        id: Int,
        plannedExpenses: String,
        plannedIncome: String,
    ) = BudgetCategory(
        id = id,
        name = "Category $id",
        description = null,
        colorGradient = null,
        isExcludedFromBudgets = false,
        plannedIncome = plannedIncome.toBigDecimal(),
        plannedExpenses = plannedExpenses.toBigDecimal(),
        currentIncome = BigDecimal.ZERO,
        currentExpenses = BigDecimal.ZERO,
    )
}
