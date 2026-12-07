package com.afaneca.myfin.ui.budgets.year

import com.afaneca.myfin.budgets.MainDispatcherRule
import com.afaneca.myfin.budgets.captureEffects
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanAccount
import com.afaneca.myfin.domain.model.AnnualPlanAccountMove
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanMove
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
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.PlanError
import com.afaneca.myfin.ui.budgets.year.BudgetYearContract.SurplusMode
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

    private fun config(
        version: Int = 2,
        margins: List<AnnualPlanMargin> = emptyList(),
        routes: List<AnnualPlanRoute> = emptyList(),
        moves: List<AnnualPlanMove> = emptyList(),
    ): (Int) -> Result<AnnualPlanConfig, DomainError> =
        { Result.Success(AnnualPlanConfig(it, version, false, null, margins, routes, moves)) }

    private fun threeCategories() =
        FakeCategories().apply { items = listOf(category(1, "Food"), category(2, "Car"), category(3, "Trips")) }

    @Test fun planEditorSavesMarginsAndWhatHappensToEachSurplus() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) }
            config = config(margins = listOf(AnnualPlanMargin(1, money("300"))))
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()
        val editor = vm.mainState.value.planEditor!!
        assertEquals(listOf(1), editor.listed.map { it.id })
        assertEquals(listOf(2), editor.outOfPlan.map { it.id })
        assertEquals(0, editor.pendingChanges)

        vm.triggerEvent(Event.PlanCategoryAdded(2))
        assertEquals(2, vm.mainState.value.planEditor?.selectedId)
        vm.triggerEvent(Event.PlanMarginUpdated(2, "12,5"))
        vm.triggerEvent(Event.PlanBackClicked)
        vm.triggerEvent(Event.PlanSurplusModeSelected(1, SurplusMode.LEAVE))
        assertEquals(2, vm.mainState.value.planEditor?.pendingChanges)
        vm.triggerEvent(Event.PlanSaveClicked)
        runCurrent()

        val saved = gateway.savedConfigs.single()
        assertEquals(
            listOf(AnnualPlanMargin(1, money("300"), keepsSurplus = false), AnnualPlanMargin(2, money("12.50"))),
            saved.margins,
        )
        assertTrue(saved.routes.isEmpty())
        assertNull(vm.mainState.value.planEditor)
    }

    @Test fun anInvalidMarginBlocksSaving() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()
        vm.triggerEvent(Event.PlanCategoryAdded(1))
        vm.triggerEvent(Event.PlanMarginUpdated(1, "1.234"))
        val editor = vm.mainState.value.planEditor!!
        assertEquals(listOf(PlanError.MARGIN), editor.errors(1))
        assertEquals(1, editor.categoriesWithErrors)
        vm.triggerEvent(Event.PlanSaveClicked)
        runCurrent()
        assertEquals(EditorError.INVALID, vm.mainState.value.planEditor?.error)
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
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()
        version = 3
        vm.triggerEvent(Event.PlanCategoryAdded(1))
        vm.triggerEvent(Event.PlanSaveClicked)
        runCurrent()
        val editor = vm.mainState.value.planEditor!!
        assertEquals(EditorError.CONFLICT, editor.error)
        assertEquals(3, editor.config.version)
        assertFalse(editor.isSaving)
        assertTrue(editor.listed.isEmpty())
    }

    @Test fun splittingASurplusValidatesTheDestinationsAndPlansThem() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val vm = viewModel(gateway, threeCategories())
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()
        vm.triggerEvent(Event.PlanCategoryAdded(1))
        vm.triggerEvent(Event.PlanSurplusModeSelected(1, SurplusMode.SPLIT))
        val key = vm.mainState.value.planEditor!!.draft(1).routes.single().key
        assertEquals(listOf(PlanError.DESTINATION), vm.mainState.value.planEditor!!.errors(1))

        vm.triggerEvent(Event.PlanRouteDestinationUpdated(1, key, 2))
        vm.triggerEvent(Event.PlanRoutePercentUpdated(1, key, "120"))
        val editor = vm.mainState.value.planEditor!!
        assertTrue(editor.draft(2).isInPlan)
        assertEquals(listOf(1), editor.incomingSources(2))
        assertEquals(listOf(PlanError.PERCENT, PlanError.TOTAL), editor.errors(1))

        vm.triggerEvent(Event.PlanRoutePercentUpdated(1, key, "60"))
        vm.triggerEvent(Event.PlanRestSelected(1, keeps = false))
        assertEquals(SurplusMode.SPLIT, vm.mainState.value.planEditor!!.draft(1).surplusMode)
        vm.triggerEvent(Event.PlanSaveClicked)
        runCurrent()
        val saved = gateway.savedConfigs.single()
        assertEquals(listOf(AnnualPlanRoute(1, 2, 60)), saved.routes)
        assertEquals(
            setOf(AnnualPlanMargin(1, money("0"), keepsSurplus = false), AnnualPlanMargin(2, money("0"))),
            saved.margins.toSet(),
        )
    }

    @Test fun movesChangeWhatIsAvailableAndAreSaved() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { config = config(margins = listOf(AnnualPlanMargin(1, money("300")))) }
        val vm = viewModel(gateway, threeCategories())
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()

        vm.triggerEvent(Event.PlanMoveAdded(1, null, money("100")))
        vm.triggerEvent(Event.PlanMoveAdded(1, 2, money("50")))
        vm.triggerEvent(Event.PlanMoveAdded(1, 3, money("1000")))
        val editor = vm.mainState.value.planEditor!!
        assertEquals(money("150"), editor.available(1))
        assertEquals(money("50"), editor.available(2))
        assertTrue(editor.draft(2).isInPlan)
        assertFalse(editor.draft(3).isInPlan)
        assertEquals(2, editor.moves.size)

        vm.triggerEvent(Event.PlanMoveUndone(editor.moves.first().key))
        vm.triggerEvent(Event.PlanSaveClicked)
        runCurrent()
        val saved = gateway.savedConfigs.single()
        assertEquals(listOf(AnnualPlanMove(sourceCategoryId = 1, destinationCategoryId = 2, amount = money("50"))), saved.moves)
        assertTrue(AnnualPlanMargin(2, money("0")) in saved.margins)
    }

    @Test fun availableStartsFromTheSavedAccount() = runTest {
        val account = AnnualPlanAccount(
            margin = money("300"),
            keptSurplus = money("150"),
            overspent = money("0"),
            leftBudget = money("0"),
            received = money("0"),
            routedOut = money("0"),
            moves = listOf(AnnualPlanAccountMove(7, null, money("-50"), 1_700_000_000)),
            thisMonthRemaining = money("0"),
            freeNow = money("400"),
        )
        val gateway = FakeAnnualPlanGateway().apply {
            this.summary = { Result.Success(this@BudgetYearViewModelTest.summary) }
            overview = {
                Result.Success(
                    AnnualPlanOverview(it, true, annualPlanDetails(listOf(annualPlanCategory(id = 1).copy(account = account)))),
                )
            }
            config = config(
                margins = listOf(AnnualPlanMargin(1, money("300"))),
                moves = listOf(AnnualPlanMove(7, 1, null, money("50"), 1_700_000_000)),
            )
        }
        val vm = viewModel(gateway)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()
        assertEquals(money("400"), vm.mainState.value.planEditor!!.available(1))

        vm.triggerEvent(Event.PlanMarginUpdated(1, "500"))
        val moveKey = vm.mainState.value.planEditor!!.moves.single().key
        vm.triggerEvent(Event.PlanMoveUndone(moveKey))
        val editor = vm.mainState.value.planEditor!!
        assertEquals(money("650"), editor.available(1))
        assertEquals(2, editor.pendingChanges)
    }

    @Test fun removingACategoryDropsTheSurplusSentToItAndItsMoves() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            config = config(
                margins = listOf(AnnualPlanMargin(1, money("300")), AnnualPlanMargin(2, money("0"))),
                routes = listOf(AnnualPlanRoute(3, 2, 40)),
                moves = listOf(AnnualPlanMove(9, 1, 2, money("20"), 1)),
            )
        }
        val vm = viewModel(gateway, threeCategories())
        vm.triggerEvent(Event.Init(2026))
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()
        assertEquals(listOf(1, 2, 3), vm.mainState.value.planEditor!!.listed.map { it.id }.sorted())
        assertEquals(SurplusMode.SPLIT, vm.mainState.value.planEditor!!.draft(3).surplusMode)

        vm.triggerEvent(Event.PlanCategorySelected(2))
        vm.triggerEvent(Event.PlanCategoryRemoved(2))
        val editor = vm.mainState.value.planEditor!!
        assertNull(editor.selectedId)
        assertTrue(editor.moves.isEmpty())
        assertTrue(editor.draft(3).routes.isEmpty())
        assertEquals(listOf(1), editor.listed.map { it.id })
    }

    @Test fun thePlanShowsAnErrorWhenItCannotLoad() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { config = { Result.Error(DomainError.Network) } }
        val vm = viewModel(gateway)
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.Init(2026))
        runCurrent()
        effects.clear()
        vm.triggerEvent(Event.PlanClicked)
        runCurrent()
        assertNull(vm.mainState.value.planEditor)
        assertEquals(listOf(BudgetYearContract.Effect.ShowGenericError()), effects)
    }
}
