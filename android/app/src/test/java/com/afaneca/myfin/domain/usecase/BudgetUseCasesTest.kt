package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class BudgetUseCasesTest {
    @Test fun listForwardsPaginationAndSearchAndMapsNetworkFailureToFeatureError() = runTest {
        val gateway = FakeBudgetGateway()
        val useCase = GetBudgetListByPageUseCase(gateway)
        val params = GetBudgetListByPageUseCase.Params(2, 5, "October")
        assertTrue(useCase(params) is Result.Success)
        assertEquals(FakeBudgetGateway.PageRequest(2, 5, "October", null), gateway.pageRequests.single())
        gateway.pageResponse = { Result.Error(DomainError.Network) }
        assertEquals(Result.Error(GetBudgetListByPageUseCase.FeatureError.GenericError), useCase(params))
    }

    @Test fun getDetailsPropagatesTheBudgetAndErrors() = runTest {
        val gateway = FakeBudgetGateway()
        val useCase = GetBudgetDetailsUseCase(gateway)
        assertEquals(Result.Success(gateway.storedBudget), useCase(42))
        gateway.detailsResponse = { Result.Error(DomainError.Unauthorized) }
        assertEquals(Result.Error(DomainError.Unauthorized), useCase(42))
        assertEquals(listOf(42, 42), gateway.detailRequests)
    }

    @Test fun descriptionUpdateForwardsAllBudgetDataWithoutChangingOtherFields() = runTest {
        val gateway = FakeBudgetGateway()
        val original = gateway.storedBudget
        val result = UpdateBudgetDescriptionUseCase(gateway)(
            UpdateBudgetDescriptionUseCase.Params(42, original, "New description"),
        )
        assertEquals(Result.Success(Unit), result)
        assertEquals(FakeBudgetGateway.Update(42, original, "New description"), gateway.updates.single())
        gateway.updateResult = Result.Error(DomainError.ServerError)
        assertEquals(Result.Error(DomainError.ServerError), UpdateBudgetDescriptionUseCase(gateway)(
            UpdateBudgetDescriptionUseCase.Params(42, original, "Failed draft"),
        ))
    }

    @Test fun statusUpdateForwardsTheRequestedStateAndErrors() = runTest {
        val gateway = FakeBudgetGateway()
        val useCase = UpdateBudgetStatusUseCase(gateway)
        assertEquals(Result.Success(Unit), useCase(UpdateBudgetStatusUseCase.Params(42, false)))
        assertEquals(listOf(42 to false), gateway.statusUpdates)
        gateway.statusResult = Result.Error(DomainError.Network)
        assertEquals(Result.Error(DomainError.Network), useCase(UpdateBudgetStatusUseCase.Params(42, true)))
    }

    @Test fun categoryUpdateCanChangeIncomeWithoutTouchingExpensesAndPreservesFailure() = runTest {
        val gateway = FakeBudgetGateway()
        val original = gateway.storedBudget
        gateway.updateResult = Result.Error(DomainError.Network)
        val result = UpdateBudgetCategoryAmountUseCase(gateway)(
            UpdateBudgetCategoryAmountUseCase.Params(42, original, 1, false, "350.50".toBigDecimal()),
        )
        assertEquals(Result.Error(DomainError.Network), result)
        val updated = gateway.updates.single().budget
        assertEquals("350.50", updated.categories.first().plannedIncome.toPlainString())
        assertEquals(original.categories.first().plannedExpenses, updated.categories.first().plannedExpenses)
        assertEquals(original.categories.drop(1), updated.categories.drop(1))
        assertEquals(original, gateway.storedBudget)
    }

    @Test fun categoryTransactionsForwardTheMonthAndTransactionType() = runTest {
        val gateway = FakeBudgetTransactionGateway()
        val result = GetCategoryTransactionsUseCase(gateway)(
            GetCategoryTransactionsUseCase.Params(12, 2025, 3, com.afaneca.myfin.domain.model.TransactionType.INCOME),
        )
        assertEquals(Result.Success(gateway.transactions), result)
        assertEquals(FakeBudgetTransactionGateway.Request(12, 2025, 3,
            com.afaneca.myfin.domain.model.TransactionType.INCOME), gateway.requests.single())
    }
}
