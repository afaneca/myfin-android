package com.afaneca.myfin.ui.budgets

import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun initializesOnceAndLoadsTheFirstPage() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.listViewModel()
        vm.triggerEvent(BudgetsContract.Event.Init)
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        assertEquals(1, gateway.pageRequests.size)
        assertEquals(0, gateway.pageRequests.single().page)
        assertEquals(BudgetsContract.DEFAULT_PAGE_SIZE, gateway.pageRequests.single().pageSize)
        assertEquals(listOf(budget()), vm.mainState.value.items)
        assertFalse(vm.mainState.value.canRequestMoreItems)
    }

    @Test fun failedInitialLoadShowsAnErrorAndCanBeRetried() = runTest {
        val gateway = FakeBudgetGateway().apply { pageResponse = { Result.Error(DomainError.Network) } }
        val vm = gateway.listViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        assertFalse(vm.mainState.value.isLoading)
        assertNull(vm.mainState.value.items)
        assertEquals(listOf(BudgetsContract.Effect.ShowGenericError()), effects)
        gateway.pageResponse = { Result.Success(FilteredResultsByPage(listOf(budget()), 1, 1)) }
        vm.triggerEvent(BudgetsContract.Event.Refresh)
        runCurrent()
        assertEquals(1, vm.mainState.value.items?.size)
    }

    @Test fun paginationAppendsResultsAndStopsWhenAllResultsAreLoaded() = runTest {
        val gateway = FakeBudgetGateway().apply {
            pageResponse = { Result.Success(FilteredResultsByPage(listOf(budget(it.page + 1)), 2, 2)) }
        }
        val vm = gateway.listViewModel()
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        assertTrue(vm.mainState.value.canRequestMoreItems)
        vm.triggerEvent(BudgetsContract.Event.EndOfListReached)
        runCurrent()
        vm.triggerEvent(BudgetsContract.Event.EndOfListReached)
        runCurrent()
        assertEquals(listOf(1, 2), vm.mainState.value.items?.map { it.id })
        assertEquals(listOf(0, 1), gateway.pageRequests.map { it.page })
        assertFalse(vm.mainState.value.canRequestMoreItems)
    }

    @Test fun duplicatePaginationWhileARequestIsPendingDoesNotLoadTwice() = runTest {
        val gateway = FakeBudgetGateway().apply {
            pageResponse = { Result.Success(FilteredResultsByPage(listOf(budget()), 2, 2)) }
        }
        val vm = gateway.listViewModel()
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        val pending = CompletableDeferred<Result<FilteredResultsByPage<Budget>, DomainError>>()
        gateway.pageResponse = { pending.await() }
        vm.triggerEvent(BudgetsContract.Event.EndOfListReached)
        runCurrent()
        vm.triggerEvent(BudgetsContract.Event.EndOfListReached)
        runCurrent()
        assertEquals(2, gateway.pageRequests.size)
        pending.complete(Result.Success(FilteredResultsByPage(listOf(budget(43)), 2, 2)))
        runCurrent()
    }

    @Test fun failedPaginationPreservesTheLoadedPageAndAllowsRetry() = runTest {
        val gateway = FakeBudgetGateway().apply {
            pageResponse = { Result.Success(FilteredResultsByPage(listOf(budget()), 2, 2)) }
        }
        val vm = gateway.listViewModel()
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        gateway.pageResponse = { Result.Error(DomainError.ServerError) }
        vm.triggerEvent(BudgetsContract.Event.EndOfListReached)
        runCurrent()
        assertEquals(listOf(budget()), vm.mainState.value.items)
        assertEquals(0, vm.mainState.value.page)
        assertFalse(vm.mainState.value.isLoadingAdditionalPage)
        assertTrue(vm.mainState.value.canRequestMoreItems)
    }

    @Test fun refreshPreservesContentUntilTheReplacementPageArrives() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.listViewModel()
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        val pending = CompletableDeferred<Result<FilteredResultsByPage<Budget>, DomainError>>()
        gateway.pageResponse = { pending.await() }
        vm.triggerEvent(BudgetsContract.Event.Refresh)
        runCurrent()
        assertTrue(vm.mainState.value.isRefreshing)
        assertEquals(listOf(budget()), vm.mainState.value.items)
        pending.complete(Result.Success(FilteredResultsByPage(listOf(budget(99)), 1, 1)))
        runCurrent()
        assertEquals(listOf(99), vm.mainState.value.items?.map { it.id })
        assertFalse(vm.mainState.value.isRefreshing)
    }

    @Test fun searchDebouncesAndClearingSearchReloadsTheFirstPage() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.listViewModel()
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        vm.triggerEvent(BudgetsContract.Event.QueryInputUpdated("Sept"))
        advanceTimeBy(200)
        vm.triggerEvent(BudgetsContract.Event.QueryInputUpdated("October"))
        advanceTimeBy(349)
        assertEquals(1, gateway.pageRequests.size)
        advanceTimeBy(1)
        runCurrent()
        assertEquals("October", gateway.pageRequests.last().query)
        assertEquals(0, gateway.pageRequests.last().page)
        vm.triggerEvent(BudgetsContract.Event.ClearQueryClicked)
        advanceTimeBy(350)
        runCurrent()
        assertEquals("", gateway.pageRequests.last().query)
    }

    @Test fun toolbarActionsEmitNavigationEffects() = runTest {
        val vm = FakeBudgetGateway().listViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(BudgetsContract.Event.NavigationIconClicked)
        vm.triggerEvent(BudgetsContract.Event.ToolbarSettingsClicked)
        assertEquals(listOf(BudgetsContract.Effect.OpenNavigationDrawer, BudgetsContract.Effect.GoToSettings), effects)
    }

    @Test fun yearlyCardStaysHiddenOnServersWithoutAnnualPlanning() = runTest {
        val annual = com.afaneca.myfin.testing.FakeAnnualPlanGateway()
        val vm = FakeBudgetGateway().listViewModel(annual)
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        assertFalse(vm.mainState.value.isYearToDateAvailable)
        assertNull(vm.mainState.value.annualPlan)
        assertTrue(annual.summaryRequests.isEmpty())
    }

    @Test fun yearToDateFollowsTheAnnualPlanningSwitch() = runTest {
        val annual = com.afaneca.myfin.testing.FakeAnnualPlanGateway().apply {
            planningEnabled = false
            overview = { Result.Success(AnnualPlanOverview(it, true, com.afaneca.myfin.testing.annualPlanDetails())) }
        }
        val vm = FakeBudgetGateway().listViewModel(annual)
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        assertFalse(vm.mainState.value.isYearToDateAvailable)
        assertNull(vm.mainState.value.annualPlan)

        // Switched on in settings, then back to the list
        annual.planningEnabled = true
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        assertTrue(vm.mainState.value.isYearToDateAvailable)
        assertNotNull(vm.mainState.value.annualPlan)

        annual.planningEnabled = false
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        assertFalse(vm.mainState.value.isYearToDateAvailable)
        assertNull(vm.mainState.value.annualPlan)
    }

    @Test fun yearlyCardLoadsThePlanAndSwitchesYears() = runTest {
        val annual = com.afaneca.myfin.testing.FakeAnnualPlanGateway().apply {
            planningEnabled = true
            overview = { Result.Success(AnnualPlanOverview(it, true, com.afaneca.myfin.testing.annualPlanDetails())) }
        }
        val vm = FakeBudgetGateway().listViewModel(annual)
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(BudgetsContract.Event.Init)
        runCurrent()
        val year = vm.mainState.value.annualYear
        assertTrue(vm.mainState.value.isYearToDateAvailable)
        assertEquals("Car", vm.mainState.value.annualCategoryNames[1])

        vm.triggerEvent(BudgetsContract.Event.AnnualPreviousYearClicked)
        runCurrent()
        vm.triggerEvent(BudgetsContract.Event.AnnualOpenYearClicked)
        runCurrent()
        assertEquals(year - 1, vm.mainState.value.annualYear)
        assertEquals(listOf(BudgetsContract.Effect.GoToBudgetYear(year - 1)), effects)
    }
}
