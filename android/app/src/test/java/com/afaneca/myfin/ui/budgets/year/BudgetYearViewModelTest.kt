package com.afaneca.myfin.ui.budgets.year

import com.afaneca.myfin.budgets.FakeBudgetGateway
import com.afaneca.myfin.budgets.MainDispatcherRule
import com.afaneca.myfin.budgets.captureEffects
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.model.CategoryAmount
import com.afaneca.myfin.domain.model.LeftBudgetMonth
import com.afaneca.myfin.domain.model.YearActivityType
import com.afaneca.myfin.domain.usecase.CreateBudgetUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanConfigUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanOverviewUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetYearSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetYearViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val summary = yearSummary(
        categories = listOf(
            yearSummaryCategory(1, "Car", plannedYtd = "500", actualYtd = "400"),
            yearSummaryCategory(2, "Café", plannedYtd = "100", actualYtd = "150"),
            yearSummaryCategory(3, "Gifts", plannedYtd = "100", actualYtd = "50", excluded = true),
            yearSummaryCategory(4, "Books", plannedYtd = "100", actualYtd = "90"),
        ),
    )

    private val budgetGateway = FakeBudgetGateway()

    private fun viewModel(gateway: FakeAnnualPlanGateway) = BudgetYearViewModel(
        GetBudgetYearSummaryUseCase(gateway),
        GetAnnualPlanOverviewUseCase(gateway),
        GetFavoriteCategoriesUseCase(gateway),
        GetAnnualPlanConfigUseCase(gateway),
        CreateBudgetUseCase(budgetGateway),
    )

    @Test fun aYearWithoutBudgetsCreatesJanuarysAfterAskingAndOpensIt() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary.copy(year = it, budgetMonths = emptyList())) }
        }
        val vm = viewModel(gateway)
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.Init(2028))
        runCurrent()

        vm.triggerEvent(Event.CreateBudgetClicked)
        runCurrent()
        assertEquals(listOf<BudgetYearContract.Effect>(BudgetYearContract.Effect.ConfirmCreateBudget(2028)), effects)
        assertTrue(budgetGateway.createdBudgets.isEmpty())

        vm.triggerEvent(Event.CreateBudgetConfirmed)
        runCurrent()
        assertEquals(listOf(1 to 2028), budgetGateway.createdBudgets)
        assertEquals(BudgetYearContract.Effect.GoToBudget(99), effects.last())
        assertFalse(vm.mainState.value.isCreatingBudget)
    }

    @Test fun theActivityLogOpensWithTheRulesAndFiltersFromTheFirstPage() = runTest {
        val plan = annualPlanDetails(
            categories = listOf(annualPlanCategory(id = 1, receivedFrom = listOf(CategoryAmount(7, "40".toBigDecimal())))),
            leftBudgetMonths = listOf(LeftBudgetMonth(2, "30".toBigDecimal(), listOf(CategoryAmount(8, "30".toBigDecimal())))),
        )
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) }
            overview = { Result.Success(AnnualPlanOverview(it, true, plan)) }
            config = { Result.Success(AnnualPlanConfig(it, 1, false, null, emptyList(), listOf(AnnualPlanRoute(7, 1, 60)))) }
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        assertFalse(vm.mainState.value.activity.isOpen)

        vm.triggerEvent(Event.ActivityToggled)
        runCurrent()
        vm.triggerEvent(Event.ActivityPageChanged(1))
        vm.triggerEvent(Event.ActivityCategorySelected(8))

        val state = vm.mainState.value
        assertTrue(state.activity.isOpen)
        assertEquals(0, state.activity.page)
        assertEquals(60, state.yearActivity.single { it.type == YearActivityType.RULE }.percent)
        assertEquals(listOf(YearActivityType.LEFT_BUDGET), state.filteredActivity.map { it.type })
    }

    @Test fun withoutAPlanCategoriesGoFromMostOverPlanToLeastAndExcludedLast() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) } }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()

        val state = vm.mainState.value
        assertNull(state.plan)
        assertEquals(listOf(2, 4, 1, 3), state.sections.others.map { it.category.id })
        assertTrue(state.sections.favorites.isEmpty())
    }

    @Test fun searchIgnoresAccentsAndCase() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) } }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        vm.triggerEvent(Event.QueryUpdated("CAFE"))
        assertEquals(listOf(2), vm.mainState.value.sections.others.map { it.category.id })
        vm.triggerEvent(Event.QueryUpdated("nothing"))
        assertFalse(vm.mainState.value.sections.hasMatches)
        assertTrue(vm.mainState.value.sections.hasCategories)
    }

    @Test fun favoritesMoveToTheTopAndReloadWhenComingBack() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) }
            favorites = setOf(4)
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        assertEquals(listOf(4), vm.mainState.value.sections.favorites.map { it.category.id })

        // Starred on the category screen.
        gateway.favorites = setOf(4, 1)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        assertEquals(listOf(4, 1), vm.mainState.value.sections.favorites.map { it.category.id })
    }

    @Test fun tappingACategoryOpensIt() = runTest {
        val vm = viewModel(FakeAnnualPlanGateway())
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.CategoryClicked(4))
        runCurrent()
        assertEquals(listOf(BudgetYearContract.Effect.GoToCategory(2026, 4)), effects)
    }

    @Test fun theRulesLoadWithThePlanForTheRowNotes() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) }
            overview = { Result.Success(AnnualPlanOverview(it, true, annualPlanDetails())) }
            config = { Result.Success(AnnualPlanConfig(it, 1, false, null, emptyList(), listOf(AnnualPlanRoute(1, 2, 50)))) }
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        assertEquals(listOf(AnnualPlanRoute(1, 2, 50)), vm.mainState.value.routes)
    }

    @Test fun plannedCategoriesAreGroupedAndWorstPaceComesFirst() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) }
            overview = {
                Result.Success(
                    AnnualPlanOverview(
                        it, true,
                        annualPlanDetails(
                            categories = listOf(
                                annualPlanCategory(id = 1, name = "Car", pace = AnnualPlanPace.GREEN),
                                annualPlanCategory(id = 4, name = "Books", pace = AnnualPlanPace.RED),
                                annualPlanCategory(id = 9, name = "Holidays", pace = AnnualPlanPace.AMBER),
                            ),
                        ),
                    ),
                )
            }
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()

        val sections = vm.mainState.value.sections
        // Holidays has a margin but nothing planned or spent yet: it still gets a row.
        assertEquals(listOf(4, 9, 1), sections.plannedOthers.map { it.category.id })
        assertEquals(listOf(2, 3), sections.others.map { it.category.id })
    }

    @Test fun failedSummaryShowsARetryAndAnOverviewFailureJustHidesThePlan() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { overview = { Result.Error(DomainError.Network) } }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        assertTrue(vm.mainState.value.hasLoadFailed)

        gateway.summary = { Result.Success(summary) }
        vm.triggerEvent(Event.Retry)
        runCurrent()
        assertFalse(vm.mainState.value.hasLoadFailed)
        assertNotNull(vm.mainState.value.summary)
        assertNull(vm.mainState.value.plan)
    }

    @Test fun changingTheYearLoadsThatYear() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { this.summary = { Result.Success(yearSummary(year = it, categories = emptyList())) } }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        vm.triggerEvent(Event.PreviousYearClicked)
        runCurrent()
        assertEquals(2025, vm.mainState.value.year)
        assertEquals(listOf(2026, 2025), gateway.summaryRequests)
    }

    @Test fun planningTheYearOpensItsScreen() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val vm = viewModel(gateway)
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()
        assertEquals(listOf(BudgetYearContract.Effect.GoToYearPlan(2026)), effects)
    }

    @Test fun comingBackToTheScreenRefreshesTheYear() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) } }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        assertEquals(listOf(2026, 2026), gateway.summaryRequests)
    }
}
