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
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.usecase.GetAnnualPlanConfigUseCase
import com.afaneca.myfin.domain.usecase.GetAnnualPlanOverviewUseCase
import com.afaneca.myfin.domain.usecase.GetBudgetYearSummaryUseCase
import com.afaneca.myfin.domain.usecase.GetCategoriesUseCase
import com.afaneca.myfin.domain.usecase.SaveAnnualPlanConfigUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.testing.FakeCategories
import com.afaneca.myfin.testing.annualPlanCategory
import com.afaneca.myfin.testing.annualPlanDetails
import com.afaneca.myfin.testing.category
import com.afaneca.myfin.testing.money
import com.afaneca.myfin.testing.yearSummary
import com.afaneca.myfin.testing.yearSummaryCategory
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.EditorError
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.Effect
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.Event
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.PlanError
import com.afaneca.myfin.ui.budgets.year.YearPlanContract.SurplusMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class YearPlanViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private fun viewModel(gateway: FakeAnnualPlanGateway, categories: FakeCategories = FakeCategories()) =
        YearPlanViewModel(
            GetAnnualPlanConfigUseCase(gateway),
            SaveAnnualPlanConfigUseCase(gateway),
            GetCategoriesUseCase(categories),
            GetAnnualPlanOverviewUseCase(gateway),
            GetBudgetYearSummaryUseCase(gateway),
        )

    private fun config(
        version: Int = 2,
        margins: List<AnnualPlanMargin> = emptyList(),
        routes: List<AnnualPlanRoute> = emptyList(),
        moves: List<AnnualPlanMove> = emptyList(),
    ): (Int) -> Result<AnnualPlanConfig, DomainError> =
        { Result.Success(AnnualPlanConfig(it, version, false, null, margins, routes, moves)) }

    private fun threeCategories() =
        FakeCategories().apply { items = listOf(category(1, "Food"), category(2, "Car"), category(3, "Trips")) }

    private fun TestScope.opened(gateway: FakeAnnualPlanGateway, categories: FakeCategories = FakeCategories()) =
        viewModel(gateway, categories).also {
            it.triggerEvent(Event.Init(2026))
            runCurrent()
        }

    private val YearPlanViewModel.editor get() = mainState.value.editor!!

    @Test fun openedFromACategoryStartsOnItsDetail() = runTest {
        val gateway = FakeAnnualPlanGateway().apply { config = config(margins = listOf(AnnualPlanMargin(3, money("300")))) }
        val vm = viewModel(gateway, threeCategories())
        vm.triggerEvent(Event.Init(2026, categoryId = 3))
        runCurrent()

        assertEquals(3, vm.editor.selectedId)
    }

    @Test fun savesMarginsAndWhatHappensToEachSurplusThenCloses() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            summary = { Result.Success(yearSummary(categories = listOf(yearSummaryCategory(1, "Food", plannedYtd = "500", actualYtd = "400")))) }
            config = config(margins = listOf(AnnualPlanMargin(1, money("300"))))
        }
        val vm = opened(gateway)
        val effects = captureEffects(vm.effect)
        assertEquals(listOf(1), vm.editor.listed.map { it.id })
        assertEquals(listOf(2), vm.editor.outOfPlan.map { it.id })
        assertEquals(0, vm.editor.pendingChanges)
        assertTrue(vm.editor.yearBudgets.containsKey(1))

        vm.triggerEvent(Event.CategoryAdded(2))
        assertEquals(2, vm.editor.selectedId)
        vm.triggerEvent(Event.MarginUpdated(2, "12,5"))
        vm.triggerEvent(Event.BackClicked)
        assertNull(vm.editor.selectedId)
        vm.triggerEvent(Event.SurplusModeSelected(1, SurplusMode.LEAVE))
        assertEquals(2, vm.editor.pendingChanges)
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()

        val saved = gateway.savedConfigs.single()
        assertEquals(
            listOf(AnnualPlanMargin(1, money("300"), keepsSurplus = false), AnnualPlanMargin(2, money("12.50"))),
            saved.margins,
        )
        assertTrue(saved.routes.isEmpty())
        assertEquals(listOf(Effect.Close), effects)
    }

    @Test fun backFromTheListLeavesTheScreen() = runTest {
        val vm = opened(FakeAnnualPlanGateway())
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.CategorySelected(1))
        vm.triggerEvent(Event.BackClicked)
        assertTrue(effects.isEmpty())
        vm.triggerEvent(Event.BackClicked)
        runCurrent()
        assertEquals(listOf(Effect.Close), effects)
    }

    @Test fun anInvalidMarginBlocksSaving() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val vm = opened(gateway)
        vm.triggerEvent(Event.CategoryAdded(1))
        vm.triggerEvent(Event.MarginUpdated(1, "1.234"))
        assertEquals(listOf(PlanError.MARGIN), vm.editor.errors(1))
        assertEquals(1, vm.editor.categoriesWithErrors)
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()
        assertEquals(EditorError.INVALID, vm.editor.error)
        assertTrue(gateway.savedConfigs.isEmpty())
    }

    @Test fun aConflictReloadsTheLatestConfiguration() = runTest {
        var version = 2
        val gateway = FakeAnnualPlanGateway().apply {
            config = { Result.Success(AnnualPlanConfig(it, version, false, null, emptyList(), emptyList())) }
            saveResult = { Result.Error(DomainError.Conflict) }
        }
        val vm = opened(gateway)
        version = 3
        vm.triggerEvent(Event.CategoryAdded(1))
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()
        assertEquals(EditorError.CONFLICT, vm.editor.error)
        assertEquals(3, vm.editor.config.version)
        assertFalse(vm.editor.isSaving)
        assertTrue(vm.editor.listed.isEmpty())
    }

    @Test fun splittingASurplusValidatesTheDestinationsAndPlansThem() = runTest {
        val gateway = FakeAnnualPlanGateway()
        val vm = opened(gateway, threeCategories())
        vm.triggerEvent(Event.CategoryAdded(1))
        vm.triggerEvent(Event.SurplusModeSelected(1, SurplusMode.SPLIT))
        val key = vm.editor.draft(1).routes.single().key
        assertEquals(listOf(PlanError.DESTINATION), vm.editor.errors(1))

        vm.triggerEvent(Event.RouteDestinationUpdated(1, key, 2))
        vm.triggerEvent(Event.RoutePercentUpdated(1, key, "120"))
        assertTrue(vm.editor.draft(2).isInPlan)
        assertEquals(listOf(1), vm.editor.incomingSources(2))
        assertEquals(listOf(PlanError.PERCENT, PlanError.TOTAL), vm.editor.errors(1))

        vm.triggerEvent(Event.RoutePercentUpdated(1, key, "60"))
        vm.triggerEvent(Event.RestSelected(1, keeps = false))
        assertEquals(SurplusMode.SPLIT, vm.editor.draft(1).surplusMode)
        vm.triggerEvent(Event.SaveClicked)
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
        val vm = opened(gateway, threeCategories())

        vm.triggerEvent(Event.MoveAdded(1, null, money("100")))
        vm.triggerEvent(Event.MoveAdded(1, 2, money("50")))
        vm.triggerEvent(Event.MoveAdded(1, 3, money("1000")))
        assertEquals(money("150"), vm.editor.available(1))
        assertEquals(money("50"), vm.editor.available(2))
        assertTrue(vm.editor.draft(2).isInPlan)
        assertFalse(vm.editor.draft(3).isInPlan)
        assertEquals(2, vm.editor.moves.size)

        vm.triggerEvent(Event.MoveUndone(vm.editor.moves.first().key))
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()
        val saved = gateway.savedConfigs.single()
        assertEquals(listOf(AnnualPlanMove(sourceCategoryId = 1, destinationCategoryId = 2, amount = money("50"))), saved.moves)
        assertTrue(AnnualPlanMargin(2, money("0")) in saved.margins)
    }

    @Test fun availableStartsFromTheSavedAccountAndCanBeNegative() = runTest {
        val account = AnnualPlanAccount(
            margin = money("300"),
            keptSurplus = money("150"),
            overspent = money("0"),
            leftBudget = money("0"),
            received = money("0"),
            routedOut = money("0"),
            moves = listOf(AnnualPlanAccountMove(7, null, money("-50"), 1_700_000_000)),
            thisMonthRemaining = money("0"),
            freeNow = money("100"),
        )
        val gateway = FakeAnnualPlanGateway().apply {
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
        val vm = opened(gateway)
        assertEquals(money("100"), vm.editor.available(1))

        vm.triggerEvent(Event.MarginUpdated(1, "500"))
        vm.triggerEvent(Event.MoveUndone(vm.editor.moves.single().key))
        assertEquals(money("350"), vm.editor.available(1))
        assertEquals(2, vm.editor.pendingChanges)

        vm.triggerEvent(Event.MarginUpdated(1, "0"))
        assertEquals(money("-150"), vm.editor.available(1))
    }

    @Test fun removingACategoryDropsTheSurplusSentToItAndItsMoves() = runTest {
        val gateway = FakeAnnualPlanGateway().apply {
            config = config(
                margins = listOf(AnnualPlanMargin(1, money("300")), AnnualPlanMargin(2, money("0"))),
                routes = listOf(AnnualPlanRoute(3, 2, 40)),
                moves = listOf(AnnualPlanMove(9, 1, 2, money("20"), 1)),
            )
        }
        val vm = opened(gateway, threeCategories())
        assertEquals(listOf(1, 2, 3), vm.editor.listed.map { it.id }.sorted())
        assertEquals(SurplusMode.SPLIT, vm.editor.draft(3).surplusMode)

        vm.triggerEvent(Event.CategorySelected(2))
        vm.triggerEvent(Event.CategoryRemoved(2))
        assertNull(vm.editor.selectedId)
        assertTrue(vm.editor.moves.isEmpty())
        assertTrue(vm.editor.draft(3).routes.isEmpty())
        assertEquals(listOf(1), vm.editor.listed.map { it.id })
    }

    @Test fun aFailedLoadCanBeRetried() = runTest {
        var fails = true
        val gateway = FakeAnnualPlanGateway().apply {
            config = { if (fails) Result.Error(DomainError.Network) else Result.Success(AnnualPlanConfig(it, 1, false, null, emptyList(), emptyList())) }
        }
        val vm = opened(gateway)
        assertTrue(vm.mainState.value.hasLoadFailed)
        assertNull(vm.mainState.value.editor)

        fails = false
        vm.triggerEvent(Event.Retry)
        runCurrent()
        assertFalse(vm.mainState.value.hasLoadFailed)
        assertEquals(1, vm.editor.config.version)
    }
}
