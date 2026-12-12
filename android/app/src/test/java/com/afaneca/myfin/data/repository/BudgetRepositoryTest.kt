package com.afaneca.myfin.data.repository

import com.afaneca.myfin.budgets.budgetDetails
import com.afaneca.myfin.data.model.*
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.BudgetDetails
import java.lang.reflect.Proxy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class BudgetRepositoryTest {
    @Test fun detailsRequestMapsAmountsCategoriesAndStatusIntoDomainData() = runTest {
        val network = BudgetNetworkFake()
        val repository = BudgetRepository(network)

        val budget = (repository.getBudgetDetails(42) as Result.Success).data

        assertEquals(listOf(42), network.detailIds)
        assertEquals(10, budget.month)
        assertTrue(budget.isOpen)
        assertEquals("125.25", budget.initialBalance.toPlainString())
        assertEquals("42.5", budget.categories.single().plannedExpenses.toPlainString())
        assertEquals("groceries", budget.categories.single().iconKey)
        assertEquals("Groceries", budget.categories.single().name)
    }

    @Test fun paginatedResultsRetainCountsAndMapEachBudget() = runTest {
        val network = BudgetNetworkFake()
        val repository = BudgetRepository(network)

        val page = (repository.getBudgetsListByPage(2, 5, "October", "open") as Result.Success).data

        assertEquals(listOf<Any?>(2, 5, "October", "open"), network.pageArguments)
        assertEquals(7, page.filteredCount)
        assertEquals(12, page.totalCount)
        assertEquals(42, page.results.single().id)
        assertTrue(page.results.single().isOpen)
        assertEquals("350.5", page.results.single().income.toPlainString())
    }

    @Test fun updatesForwardTheUnmodifiedBudgetAndObservationsAndStatus() = runTest {
        val network = BudgetNetworkFake()
        val repository = BudgetRepository(network)
        val budget = budgetDetails()

        assertEquals(Result.Success(Unit), repository.updateBudget(42, budget, "New notes"))
        assertEquals(Triple(42, budget, "New notes"), network.update)
        assertEquals(Result.Success(Unit), repository.updateBudgetStatus(42, false))
        assertEquals(42 to false, network.statusUpdate)
    }

    @Test fun failuresArePreservedAcrossEveryBudgetOperation() = runTest {
        val network = BudgetNetworkFake().apply { failure = DomainError.Unauthorized }
        val repository = BudgetRepository(network)
        val expected = Result.Error(DomainError.Unauthorized)

        assertEquals(expected, repository.getBudgetDetails(42))
        assertEquals(expected, repository.getBudgetsListByPage(0, 5, null, null))
        assertEquals(expected, repository.updateBudget(42, budgetDetails(), "Notes"))
        assertEquals(expected, repository.updateBudgetStatus(42, false))
    }

    // Fail fast on unrelated endpoints instead of implementing the entire network interface.
    private class BudgetNetworkFake : NetworkDataSource by unusedEndpoints() {
        var failure: DomainError? = null
        val detailIds = mutableListOf<Int>()
        var pageArguments: List<Any?> = emptyList()
        var update: Triple<Int, BudgetDetails, String>? = null
        var statusUpdate: Pair<Int, Boolean>? = null

        override suspend fun getBudgetDetails(budgetId: Int): Result<BudgetDetailsDto, DomainError> {
            detailIds += budgetId
            failure?.let { return Result.Error(it) }
            return Result.Success(BudgetDetailsDto(
                month = 10, year = 2026, observations = "Notes", isOpen = true,
                initialBalance = 125.25, essentialExpenses = 10.5, transactionCount = 3,
                categories = listOf(BudgetCategoryDto(
                    categoryId = 1, name = "Groceries", description = null, colorGradient = null,
                    iconKey = "groceries", excludeFromBudgets = 0, plannedIncome = 200.0,
                    plannedExpenses = 42.5, currentIncome = 150.0, currentExpenses = 12.5,
                )),
            ))
        }
        override suspend fun getBudgetsListByPage(page: Int, pageSize: Int, query: String?, status: String?)
            : Result<FilteredResultsByPageDto<BudgetListItemDto>, DomainError> {
            pageArguments = listOf(page, pageSize, query, status)
            failure?.let { return Result.Error(it) }
            return Result.Success(FilteredResultsByPageDto(listOf(BudgetListItemDto(
                budgetId = 42, month = 10, year = 2026, observations = "Notes", isOpen = 1,
                balanceValue = 100.0, creditAmount = 350.5, debitAmount = 250.5, savingsRatePercentage = 28.5,
            )), 7, 12))
        }
        override suspend fun updateBudget(budgetId: Int, budget: BudgetDetails, observations: String,
            breakdown: BudgetBreakdownUpdate?)
            : Result<Unit, DomainError> {
            update = Triple(budgetId, budget, observations)
            return failure?.let { Result.Error(it) } ?: Result.Success(Unit)
        }
        override suspend fun updateBudgetStatus(budgetId: Int, isOpen: Boolean): Result<Unit, DomainError> {
            statusUpdate = budgetId to isOpen
            return failure?.let { Result.Error(it) } ?: Result.Success(Unit)
        }
    }

    companion object {
        private fun unusedEndpoints(): NetworkDataSource = Proxy.newProxyInstance(
            NetworkDataSource::class.java.classLoader,
            arrayOf(NetworkDataSource::class.java),
        ) { _, method, _ -> error("Unexpected endpoint: ${method.name}") } as NetworkDataSource
    }
}
