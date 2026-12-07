package com.afaneca.myfin.ui.budgets.year

import com.afaneca.myfin.budgets.MainDispatcherRule
import com.afaneca.myfin.budgets.captureEffects
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.usecase.GetAnnualPlanConfigUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanOverviewUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetYearSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetCategoriesUseCase
import com.afaneca.myfin.domain.usecase.GetFavoriteCategoriesUseCase
import com.afaneca.myfin.domain.usecase.SaveAnnualPlanConfigUseCase
import com.afaneca.myfin.domain.usecase.ToggleFavoriteCategoryUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.testing.FakeCategories
import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.category
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.EditorError
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.Event
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.RouteError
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

    private fun viewModel(
        gateway: FakeAnnualPlanGateway,
        categories: FakeCategories = FakeCategories(),
    ) = BudgetYearViewModel(
        GetBudgetYearSummaryUseCase(gateway),
        GetAnnualPlanOverviewUseCase(gateway),
        GetAnnualPlanConfigUseCase(gateway),
        SaveAnnualPlanConfigUseCase(gateway),
        GetCategoriesUseCase(categories),
        GetFavoriteCategoriesUseCase(gateway),
        ToggleFavoriteCategoryUseCase(gateway),
    )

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

    @Test fun favoritesMoveToTheTopAndArePersisted() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) }
            favorites = setOf(4)
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        assertEquals(listOf(4), vm.mainState.value.sections.favorites.map { it.category.id })

        vm.triggerEvent(Event.FavoriteToggled(1))
        runCurrent()
        assertEquals(setOf(4, 1), gateway.favorites)
        assertEquals(listOf(4, 1), vm.mainState.value.sections.favorites.map { it.category.id })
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

    @Test fun marginsEditorSavesTheEnabledCategoriesWithTheirMargins() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) }
            config = { Result.Success(AnnualPlanConfig(it, 2, false, null, listOf(AnnualPlanMargin(1, money("300"))), emptyList())) }
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.MarginsClicked)
        runCurrent()
        val editor = vm.mainState.value.marginsEditor!!
        assertEquals(listOf(1, 2), editor.visibleCategories.map { it.id })

        vm.triggerEvent(Event.MarginToggled(2, true))
        vm.triggerEvent(Event.MarginUpdated(2, "12,5"))
        vm.triggerEvent(Event.MarginToggled(1, false))
        vm.triggerEvent(Event.MarginsSaveClicked)
        runCurrent()

        assertEquals(listOf(AnnualPlanMargin(2, money("12.50"))), gateway.savedConfigs.single().margins)
        assertNull(vm.mainState.value.marginsEditor)
    }

    @Test fun invalidMarginsAreNotSaved() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.MarginsClicked)
        runCurrent()
        vm.triggerEvent(Event.MarginToggled(1, true))
        vm.triggerEvent(Event.MarginUpdated(1, "1.234"))
        vm.triggerEvent(Event.MarginsSaveClicked)
        runCurrent()
        assertEquals(EditorError.INVALID, vm.mainState.value.marginsEditor?.error)
        assertTrue(gateway.savedConfigs.isEmpty())
    }

    @Test fun aConflictReloadsTheLatestConfiguration() = runTest {
        var version = 2
        val gateway = FakeAnnualPlanGateway().apply {
            config = { Result.Success(AnnualPlanConfig(it, version, false, null, emptyList(), emptyList())) }
            saveResult = { Result.Error(DomainError.Conflict) }
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.MarginsClicked)
        runCurrent()
        version = 3
        vm.triggerEvent(Event.MarginToggled(1, true))
        vm.triggerEvent(Event.MarginsSaveClicked)
        runCurrent()
        val editor = vm.mainState.value.marginsEditor!!
        assertEquals(EditorError.CONFLICT, editor.error)
        assertEquals(3, editor.config.version)
        assertFalse(editor.isSaving)
    }

    @Test fun routesEditorValidatesAndSavesLeftoverDestinations() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val categories = FakeCategories().apply { items = listOf(category(1, "Food"), category(2, "Car"), category(3, "Trips")) }
        val vm = viewModel(gateway, categories)
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.RoutesClicked)
        runCurrent()

        vm.triggerEvent(Event.RouteAdded(1))
        val key = vm.mainState.value.routesEditor!!.drafts.getValue(1).single().key
        assertEquals(listOf(RouteError.DESTINATION), vm.mainState.value.routesEditor!!.errors(1))
        vm.triggerEvent(Event.RouteDestinationUpdated(1, key, 2))
        vm.triggerEvent(Event.RoutePercentUpdated(1, key, "120"))
        assertEquals(listOf(RouteError.PERCENT, RouteError.TOTAL), vm.mainState.value.routesEditor!!.errors(1))
        vm.triggerEvent(Event.RoutesSaveClicked)
        runCurrent()
        assertTrue(gateway.savedConfigs.isEmpty())

        vm.triggerEvent(Event.RoutePercentUpdated(1, key, "60"))
        vm.triggerEvent(Event.RoutesSaveClicked)
        runCurrent()
        val saved = gateway.savedConfigs.single()
        assertEquals(listOf(AnnualPlanRoute(1, 2, 60)), saved.routes)
        assertEquals(listOf(AnnualPlanMargin(2, java.math.BigDecimal.ZERO)), saved.margins)
        assertNull(vm.mainState.value.routesEditor)
    }

    @Test fun editorsShowAnErrorWhenTheyCannotLoad() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { config = { Result.Error(DomainError.Network) } }
        val vm = viewModel(gateway)
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        effects.clear()
        vm.triggerEvent(Event.MarginsClicked)
        runCurrent()
        assertNull(vm.mainState.value.marginsEditor)
        assertEquals(listOf(BudgetYearContract.Effect.ShowGenericError()), effects)
    }
}
