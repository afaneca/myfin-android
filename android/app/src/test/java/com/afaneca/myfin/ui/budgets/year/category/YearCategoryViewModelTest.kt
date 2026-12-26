package com.afaneca.myfin.ui.budgets.year.category

import com.afaneca.myfin.budgets.FakeBudgetGateway
import com.afaneca.myfin.budgets.MainDispatcherRule
import com.afaneca.myfin.budgets.budget
import com.afaneca.myfin.budgets.captureEffects
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import com.afaneca.myfin.domain.usecase.CreateBudgetUseCase
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetCategoryTransactionsUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanOverviewUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetYearSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase
import com.afaneca.myfin.domain.usecase.GetYearBudgetsUseCase
import com.afaneca.myfin.domain.usecase.ToggleFavoriteCategoryUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.Effect
import com.afaneca.myfin.ui.budgets.year.category.YearCategoryContract.Event
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class YearCategoryViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val annualGateway = FakeAnnualPlanGateway().apply {
        summary = {
            Result.Success(
                yearSummary(
                    year = it,
                    categories = listOf(
                        yearSummaryCategory(1, "Holidays", plannedYtd = "500", actualYtd = "400"),
                        yearSummaryCategory(2, "Café", plannedYtd = "100", actualYtd = "150"),
                    ),
                ),
            )
        }
        overview = {
            Result.Success(
                AnnualPlanOverview(it, true, annualPlanDetails(categories = listOf(annualPlanCategory(id = 1, freeNow = "400")))),
            )
        }
    }

    private val budgetGateway = FakeBudgetGateway().apply {
        pageResponse = {
            Result.Success(FilteredResultsByPage(listOf(budget(id = 5, month = 5), budget(id = 6, month = 6)), 2, 2))
        }
    }

    private val transactions = com.afaneca.myfin.budgets.FakeBudgetTransactionGateway()

    private fun viewModel() = YearCategoryViewModel(
        GetBudgetYearSummaryUseCase(annualGateway),
        GetAnnualPlanOverviewUseCase(annualGateway),
        GetFavoriteCategoriesUseCase(annualGateway),
        ToggleFavoriteCategoryUseCase(annualGateway),
        GetYearBudgetsUseCase(budgetGateway),
        CreateBudgetUseCase(budgetGateway),
        GetCategoryTransactionsUseCase(transactions),
        GetAccountsUseCase(com.afaneca.myfin.testing.FakeAccounts()),
    )

    private fun YearCategoryViewModel.opened(categoryId: Int = 1) = apply {
        triggerEvent(Event.Init(2026, categoryId))
    }

    @Test fun aCategoryWithAMarginShowsItsYearMonthByMonthAndHowItAddsUp() = runTest {
        val vm = viewModel().opened()
        runCurrent()

        val state = vm.mainState.value.copy(thisYear = 2026, thisMonth = 6)
        assertEquals("Holidays", state.item?.category?.name)
        assertNotNull(state.item?.plan)
        assertEquals(money("1000"), state.figures?.untilDecember)
        assertEquals(12, state.months.size)
        assertEquals(money("1000"), state.breakdown?.total)
    }

    @Test fun theWeekLoadsOnItsOwnAndIsLeftOutWhenItFails() = runTest {
        val vm = viewModel()
        vm.triggerEvent(Event.Init(vm.mainState.value.thisYear, 1))
        runCurrent()
        assertNotNull(vm.mainState.value.weekSpentByDay)
        assertEquals(1, transactions.requests.size)

        transactions.response = { Result.Error(DomainError.Unauthorized) }
        val failed = viewModel()
        failed.triggerEvent(Event.Init(failed.mainState.value.thisYear, 1))
        runCurrent()
        assertNull(failed.mainState.value.weekSpentByDay)
        assertNotNull(failed.mainState.value.summary)
    }

    @Test fun aCategoryWithoutAMarginHasNoBreakdown() = runTest {
        val vm = viewModel().opened(categoryId = 2)
        runCurrent()

        val state = vm.mainState.value
        assertNull(state.item?.plan)
        assertNull(state.breakdown)
        assertNull(state.figures?.untilDecember)
    }

    @Test fun anUnknownCategorySaysSo() = runTest {
        val vm = viewModel().opened(categoryId = 99)
        runCurrent()

        assertTrue(vm.mainState.value.isNotFound)
    }

    @Test fun theStarIsSavedForTheYearScreen() = runTest {
        val vm = viewModel().opened()
        runCurrent()
        vm.triggerEvent(Event.FavoriteToggled)
        runCurrent()

        assertEquals(setOf(1), annualGateway.favorites)
        assertTrue(vm.mainState.value.item!!.isFavorite)
    }

    @Test fun aMonthWithABudgetOpensIt() = runTest {
        val vm = viewModel().opened()
        val effects = captureEffects(vm.effect)
        runCurrent()
        vm.triggerEvent(Event.MonthClicked(6))
        runCurrent()

        assertEquals(listOf(Effect.GoToBudget(6)), effects)
    }

    @Test fun aMonthWithoutABudgetAsksBeforeCreatingOneAndThenOpensIt() = runTest {
        val vm = viewModel().opened()
        val effects = captureEffects(vm.effect)
        runCurrent()
        vm.triggerEvent(Event.MonthClicked(7))
        runCurrent()
        assertEquals(listOf<Effect>(Effect.ConfirmCreateBudget(2026, 7)), effects)
        assertTrue(budgetGateway.createdBudgets.isEmpty())

        vm.triggerEvent(Event.CreateBudgetConfirmed(7))
        runCurrent()
        assertEquals(listOf(7 to 2026), budgetGateway.createdBudgets)
        assertEquals(Effect.GoToBudget(99), effects.last())
    }

    @Test fun aFailedCreationShowsAnError() = runTest {
        budgetGateway.createResult = Result.Error(DomainError.Network)
        val vm = viewModel().opened()
        val effects = captureEffects(vm.effect)
        runCurrent()
        vm.triggerEvent(Event.CreateBudgetConfirmed(7))
        runCurrent()

        assertEquals(listOf<Effect>(Effect.ShowGenericError()), effects)
        assertNull(vm.mainState.value.busyMonth)
    }

    @Test fun whenTheBudgetsDidNotLoadAMonthLoadsThemFirst() = runTest {
        val working = budgetGateway.pageResponse
        budgetGateway.pageResponse = { Result.Error(DomainError.Network) }
        val vm = viewModel().opened()
        val effects = captureEffects(vm.effect)
        runCurrent()
        assertNull(vm.mainState.value.budgets)

        budgetGateway.pageResponse = working
        vm.triggerEvent(Event.MonthClicked(5))
        runCurrent()
        assertEquals(listOf<Effect>(Effect.GoToBudget(5)), effects)
    }

    @Test fun planningOpensTheYearPlannerOnTheCategoryWhenItHasAMargin() = runTest {
        val vm = viewModel().opened()
        val effects = captureEffects(vm.effect)
        runCurrent()
        vm.triggerEvent(Event.PlanClicked)

        val other = viewModel().opened(categoryId = 2)
        val otherEffects = captureEffects(other.effect)
        runCurrent()
        other.triggerEvent(Event.PlanClicked)
        runCurrent()

        assertEquals(listOf<Effect>(Effect.GoToYearPlan(2026, 1)), effects)
        assertEquals(listOf<Effect>(Effect.GoToYearPlan(2026, null)), otherEffects)
    }
}
