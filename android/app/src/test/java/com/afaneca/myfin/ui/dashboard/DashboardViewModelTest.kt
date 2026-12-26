package com.afaneca.myfin.ui.dashboard

import com.afaneca.myfin.budgets.FakeBudgetGateway
import com.afaneca.myfin.budgets.budget
import com.afaneca.myfin.budgets.budgetTransaction
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import com.afaneca.myfin.domain.model.StatsMonthlyCategory
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.domain.usecase.GetMonthBudgetSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetTransactionListByPageUseCase
import com.afaneca.myfin.domain.usecase.ObserveBalanceDigestUseCase
import com.afaneca.myfin.testing.FakeAccounts
import com.afaneca.myfin.testing.FakeStats
import com.afaneca.myfin.testing.FakeTransactions
import com.afaneca.myfin.testing.MainDispatcherRule
import com.afaneca.myfin.testing.captureFlowEffects
import com.afaneca.myfin.testing.monthlyCategory
import java.util.Calendar
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val accounts = FakeAccounts()
    private val transactions = FakeTransactions()
    private val stats = FakeStats()
    private val budgets = FakeBudgetGateway()
    private val annual = FakeAnnualPlanGateway()

    @Test fun theYearPlanCardShowsThisMonthsFavoritesMostSpentFirst() = runTest {
        annual.planningEnabled = true
        annual.favorites = setOf(1, 2, 4)
        stats.monthResponse = {
            Result.Success(
                listOf(
                    monthlyCategory(planned = "850", spent = "702", id = 1, name = "Groceries"),
                    monthlyCategory(planned = "100", spent = "130", id = 2, name = "Fun"),
                    monthlyCategory(planned = "50", spent = "0", id = 3, name = "Not starred"),
                    // Starred but nothing planned or spent this month: left out.
                    monthlyCategory(planned = "0", spent = "0", id = 4, name = "Gifts"),
                ),
            )
        }
        val vm = viewModel()
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()

        val card = vm.mainState.value.favorites!!
        assertEquals(listOf(2, 1), card.items.map { it.id })
        val fun_ = card.items.first()
        assertTrue(fun_.isOver)
        assertEquals("30", fun_.left.abs().toPlainString())
        assertEquals(1f, fun_.spentShare)
        assertEquals("148", card.items[1].left.toPlainString())
        assertTrue(card.hasFavorites)

        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(DashboardContract.Event.FavoriteClicked(2))
        runCurrent()
        assertEquals(DashboardContract.Effect.GoToYearCategory(card.year, 2), effects.last())
    }

    @Test fun withoutFavoritesTheCardInvitesToPickSome() = runTest {
        annual.planningEnabled = true
        val vm = viewModel()
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()

        val card = vm.mainState.value.favorites!!
        assertTrue(card.items.isEmpty())
        assertFalse(card.hasFavorites)
    }

    @Test fun theYearPlanCardIsHiddenWithThePlannerOffOrWithoutABudgetThisMonth() = runTest {
        annual.favorites = setOf(1)
        val off = viewModel()
        off.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        assertNull(off.mainState.value.favorites)

        annual.planningEnabled = true
        stats.monthResponse = { Result.Success(listOf(monthlyCategory(planned = "0", spent = "20"))) }
        val noBudget = viewModel()
        noBudget.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        assertNull(noBudget.mainState.value.favorites)
    }

    @Test fun loadsTheBudgetOfTheCurrentMonth() = runTest {
        val vm = viewModel()
        vm.triggerEvent(DashboardContract.Event.Init)
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()

        val today = Calendar.getInstance()
        assertEquals(
            listOf(today.get(Calendar.MONTH) + 1 to today.get(Calendar.YEAR)),
            stats.monthRequests,
        )
        val summary = vm.mainState.value.monthBudget!!
        assertEquals("500", summary.planned.toPlainString())
        assertEquals("200", summary.spent.toPlainString())
    }

    @Test fun pendingBudgetDoesNotHoldBackTheRestOfTheDashboard() = runTest {
        val pending = CompletableDeferred<Result<List<StatsMonthlyCategory>, DomainError>>()
        stats.monthResponse = { pending.await() }
        val vm = viewModel()
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()

        assertFalse(vm.mainState.value.isLoading)
        assertEquals(2, vm.mainState.value.accountCount)
        assertNull(vm.mainState.value.monthBudget)
        assertTrue(vm.mainState.value.isFirstMonthBudgetLoad)

        pending.complete(Result.Success(emptyList()))
        runCurrent()
        assertFalse(vm.mainState.value.isFirstMonthBudgetLoad)
        assertFalse(vm.mainState.value.monthBudget!!.hasBudget)
    }

    @Test fun failedFirstLoadHidesTheBudgetWithoutAnError() = runTest {
        stats.monthResponse = { Result.Error(DomainError.Network) }
        val vm = viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()

        assertNull(vm.mainState.value.monthBudget)
        assertFalse(vm.mainState.value.isFirstMonthBudgetLoad)
        assertFalse(vm.mainState.value.isLoading)
        assertEquals(2, vm.mainState.value.recentTransactions.size)
        assertTrue(effects.isEmpty())
    }

    @Test fun refreshKeepsTheBudgetUntilTheNewOneArrives() = runTest {
        val vm = viewModel()
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        val loaded = vm.mainState.value.monthBudget
        val pending = CompletableDeferred<Result<List<StatsMonthlyCategory>, DomainError>>()
        stats.monthResponse = { pending.await() }
        vm.triggerEvent(DashboardContract.Event.Refresh)
        runCurrent()

        assertTrue(vm.mainState.value.isRefreshing)
        assertEquals(loaded, vm.mainState.value.monthBudget)

        pending.complete(Result.Success(listOf(monthlyCategory(planned = "100", spent = "130"))))
        runCurrent()
        assertFalse(vm.mainState.value.isRefreshing)
        assertTrue(vm.mainState.value.monthBudget!!.isOverBudget)
    }

    @Test fun failedRefreshKeepsTheLoadedBudgetAndReportsTheErrorOnce() = runTest {
        val vm = viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        val loaded = vm.mainState.value.monthBudget
        stats.monthResponse = { Result.Error(DomainError.Network) }
        vm.triggerEvent(DashboardContract.Event.Refresh)
        runCurrent()

        assertEquals(loaded, vm.mainState.value.monthBudget)
        assertFalse(vm.mainState.value.isRefreshing)
        assertEquals(listOf(DashboardContract.Effect.ShowGenericError()), effects)
    }

    @Test fun savingATransactionUpdatesEverythingWithoutHidingTheContent() = runTest {
        val vm = viewModel()
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        val before = vm.mainState.value
        val pending = CompletableDeferred<Result<List<StatsMonthlyCategory>, DomainError>>()
        stats.monthResponse = { pending.await() }
        transactions.items = listOf(budgetTransaction(3, "New purchase")) + transactions.items
        accounts.items = accounts.items.take(1)
        vm.triggerEvent(DashboardContract.Event.RefreshSilently)

        assertFalse(vm.mainState.value.isLoading)
        assertFalse(vm.mainState.value.isRefreshing)
        assertEquals(before, vm.mainState.value)

        pending.complete(Result.Success(listOf(monthlyCategory(planned = "500", spent = "260"))))
        runCurrent()
        assertEquals("New purchase", vm.mainState.value.recentTransactions.first().description)
        assertEquals(1, vm.mainState.value.accountCount)
        assertEquals("260", vm.mainState.value.monthBudget!!.spent.toPlainString())
    }

    @Test fun savingDuringALoadDiscardsTheOutdatedResult() = runTest {
        val outdated = CompletableDeferred<Result<List<StatsMonthlyCategory>, DomainError>>()
        stats.monthResponse = { outdated.await() }
        val vm = viewModel()
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        stats.monthResponse = { Result.Success(listOf(monthlyCategory(planned = "500", spent = "260"))) }
        vm.triggerEvent(DashboardContract.Event.RefreshSilently)
        runCurrent()
        outdated.complete(Result.Success(listOf(monthlyCategory(planned = "500", spent = "200"))))
        runCurrent()

        assertEquals("260", vm.mainState.value.monthBudget!!.spent.toPlainString())
        assertFalse(vm.mainState.value.isLoading)
    }

    @Test fun returningToTheDashboardReloadsItWithoutBlocking() = runTest {
        val vm = viewModel()
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        vm.triggerEvent(DashboardContract.Event.Init)

        assertFalse(vm.mainState.value.isLoading)
        runCurrent()
        assertEquals(2, accounts.loads)
        assertEquals(2, stats.monthRequests.size)
    }

    @Test fun tappingTheBudgetOpensItsDetailsWhenTheMonthHasOne() = runTest {
        val today = Calendar.getInstance()
        val current = budget(id = 7, month = today.get(Calendar.MONTH) + 1)
            .copy(year = today.get(Calendar.YEAR))
        budgets.pageResponse = { Result.Success(FilteredResultsByPage(listOf(current), 1, 1)) }
        val vm = viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        vm.triggerEvent(DashboardContract.Event.MonthBudgetClicked)

        assertEquals(listOf(DashboardContract.Effect.GoToBudgetDetails(7)), effects)
    }

    @Test fun tappingTheBudgetOpensTheListWhenItCannotBeIdentified() = runTest {
        budgets.pageResponse = { Result.Error(DomainError.Network) }
        val vm = viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(DashboardContract.Event.Init)
        runCurrent()
        vm.triggerEvent(DashboardContract.Event.MonthBudgetClicked)

        assertEquals(listOf(DashboardContract.Effect.GoToBudgets), effects)
    }

    private fun viewModel() = DashboardViewModel(
        GetAccountsUseCase(accounts),
        GetTransactionListByPageUseCase(transactions),
        GetMonthBudgetSummaryUseCase(stats, budgets),
        GetFavoriteCategoriesUseCase(annual),
        GetAnnualPlanningEnabledUseCase(annual),
        ObserveBalanceDigestUseCase(accounts),
    )
}
