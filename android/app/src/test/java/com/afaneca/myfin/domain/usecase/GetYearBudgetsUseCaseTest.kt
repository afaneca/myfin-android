package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.budgets.FakeBudgetGateway
import com.afaneca.myfin.budgets.budget
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetYearBudgetsUseCaseTest {
    private val gateway = FakeBudgetGateway()
    private val useCase = GetYearBudgetsUseCase(gateway)

    @Test fun keepsOnlyTheYearsBudgetsAcrossPages() = runTest {
        // A 2028 budget whose description mentions 2027 comes first, since the list is newest first.
        val pages = listOf(
            listOf(budget(id = 99, month = 1).copy(year = 2028)) +
                (12 downTo 1).map { budget(id = it, month = it).copy(year = 2027) } +
                (1..37).map { budget(id = 100 + it, month = 1).copy(year = 2027) },
            listOf(budget(id = 200, month = 12).copy(year = 2026)),
        )
        gateway.pageResponse = { request -> Result.Success(FilteredResultsByPage(pages[request.page], 51, 200)) }

        val result = useCase(2027)

        val budgets = (result as Result.Success).data
        assertEquals(49, budgets.size)
        assertTrue(budgets.all { it.year == 2027 })
        assertEquals(listOf(0, 1), gateway.pageRequests.map { it.page })
        assertTrue(gateway.pageRequests.all { it.query == "2027" })
    }

    @Test fun stopsAtTheFirstOlderYear() = runTest {
        gateway.pageResponse = {
            Result.Success(
                FilteredResultsByPage(
                    (1..49).map { budget(id = it, month = 1).copy(year = 2027) } +
                        budget(id = 50, month = 12).copy(year = 2026),
                    filteredCount = 120,
                    totalCount = 200,
                ),
            )
        }

        useCase(2027)

        assertEquals(1, gateway.pageRequests.size)
    }

    @Test fun failsWhenAPageFails() = runTest {
        gateway.pageResponse = { Result.Error(DomainError.ServerError) }

        assertEquals(Result.Error(GetYearBudgetsUseCase.FeatureError.GenericError), useCase(2027))
    }
}
