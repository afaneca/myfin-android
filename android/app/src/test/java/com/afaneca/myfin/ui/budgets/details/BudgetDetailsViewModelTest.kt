package com.afaneca.myfin.ui.budgets.details

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetBudgetAnnualRowsUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import com.afaneca.myfin.domain.repository.BudgetGateway
import com.afaneca.myfin.domain.usecase.GetBudgetDetailsUseCase
import com.afaneca.myfin.domain.usecase.UpdateBudgetDescriptionUseCase
import com.afaneca.myfin.domain.usecase.UpdateBudgetStatusUseCase
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetDetailsViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun returningToTheBudgetReloadsChangedPlannedAmountsWhileKeepingExistingContent() = runTest {
        val original = budgetDetails("100", "200")
        val updated = budgetDetails("150", "350")
        val gateway = FakeBudgetGateway { Result.Success(original) }
        val viewModel = viewModel(gateway)
        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()

        val refresh = CompletableDeferred<Result<BudgetDetails, DomainError>>()
        gateway.response = { refresh.await() }
        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()

        assertEquals(listOf(42, 42), gateway.requestedIds)
        assertTrue(viewModel.mainState.value.isLoading)
        assertEquals(original, viewModel.mainState.value.budget)

        refresh.complete(Result.Success(updated))
        runCurrent()

        assertFalse(viewModel.mainState.value.isLoading)
        assertEquals(updated, viewModel.mainState.value.budget)
        assertEquals("150", viewModel.mainState.value.budget?.categories?.single()?.plannedExpenses?.toPlainString())
        assertEquals("350", viewModel.mainState.value.budget?.categories?.single()?.plannedIncome?.toPlainString())
    }

    @Test
    fun repeatedInitEventsDoNotStartDuplicateRequestsWhileLoading() = runTest {
        val pending = CompletableDeferred<Result<BudgetDetails, DomainError>>()
        val gateway = FakeBudgetGateway { pending.await() }
        val viewModel = viewModel(gateway)

        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(42))
        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()

        assertEquals(listOf(42), gateway.requestedIds)
        assertTrue(viewModel.mainState.value.isLoading)
        pending.complete(Result.Success(budgetDetails()))
        runCurrent()
        assertFalse(viewModel.mainState.value.isLoading)
    }

    @Test
    fun failedRefreshKeepsTheLoadedBudgetAndShowsAnError() = runTest {
        val original = budgetDetails()
        val gateway = FakeBudgetGateway { Result.Success(original) }
        val viewModel = viewModel(gateway)
        val effects = mutableListOf<BudgetDetailsContract.Effect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.effect.toList(effects)
        }
        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()

        gateway.response = { Result.Error(DomainError.Network) }
        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()

        assertFalse(viewModel.mainState.value.isLoading)
        assertEquals(original, viewModel.mainState.value.budget)
        assertEquals(listOf(BudgetDetailsContract.Effect.ShowGenericError()), effects)
    }

    @Test
    fun openingADifferentBudgetClearsThePreviousBudgetsContent() = runTest {
        val gateway = FakeBudgetGateway { Result.Success(budgetDetails()) }
        val viewModel = viewModel(gateway)
        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(42))
        runCurrent()

        viewModel.triggerEvent(BudgetDetailsContract.Event.Init(43))

        assertNull(viewModel.mainState.value.budget)
        assertTrue(viewModel.mainState.value.isLoading)
        runCurrent()
        assertEquals(listOf(42, 43), gateway.requestedIds)
    }

    private fun viewModel(gateway: BudgetGateway) = BudgetDetailsViewModel(
        getBudgetDetailsUseCase = GetBudgetDetailsUseCase(gateway),
        updateBudgetDescriptionUseCase = UpdateBudgetDescriptionUseCase(gateway),
        updateBudgetStatusUseCase = UpdateBudgetStatusUseCase(gateway),
        getBudgetAnnualRowsUseCase = GetBudgetAnnualRowsUseCase(FakeAnnualPlanGateway()),
    )

    private class FakeBudgetGateway(
        var response: suspend () -> Result<BudgetDetails, DomainError>,
    ) : BudgetGateway {
        val requestedIds = mutableListOf<Int>()

        override suspend fun getBudgetDetails(budgetId: Int): Result<BudgetDetails, DomainError> {
            requestedIds += budgetId
            return response()
        }

        override suspend fun getBudgetsListByPage(
            page: Int,
            pageSize: Int,
            query: String?,
            status: String?,
        ): Result<FilteredResultsByPage<Budget>, DomainError> = error("Not used")

        override suspend fun updateBudget(
            budgetId: Int,
            budget: BudgetDetails,
            observations: String,
            breakdown: BudgetBreakdownUpdate?,
        ): Result<Unit, DomainError> = error("Not used")

        override suspend fun updateBudgetStatus(
            budgetId: Int,
            isOpen: Boolean,
        ): Result<Unit, DomainError> = error("Not used")

        override suspend fun createBudget(month: Int, year: Int): Result<Int, DomainError> = error("Not used")
    }

    private fun budgetDetails(
        plannedExpenses: String = "100",
        plannedIncome: String = "200",
    ) = BudgetDetails(
        month = 10,
        year = 2026,
        observations = null,
        isOpen = true,
        initialBalance = BigDecimal.ZERO,
        essentialExpenses = BigDecimal.ZERO,
        transactionCount = 0,
        categories = listOf(BudgetCategory(
            id = 1,
            name = "Category",
            description = null,
            colorGradient = null,
            isExcludedFromBudgets = false,
            plannedExpenses = plannedExpenses.toBigDecimal(),
            plannedIncome = plannedIncome.toBigDecimal(),
            currentExpenses = BigDecimal.ZERO,
            currentIncome = BigDecimal.ZERO,
        )),
    )
}
