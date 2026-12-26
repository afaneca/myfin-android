package com.afaneca.myfin.ui.goals

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetGoalsUseCase
import com.afaneca.myfin.testing.FakeAccounts
import com.afaneca.myfin.testing.FakeGoals
import com.afaneca.myfin.testing.MainDispatcherRule
import com.afaneca.myfin.testing.captureFlowEffects
import com.afaneca.myfin.testing.goal
import com.afaneca.myfin.ui.goals.list.GoalsContract.Effect
import com.afaneca.myfin.ui.goals.list.GoalsContract.Event
import com.afaneca.myfin.ui.goals.list.GoalsViewModel
import java.math.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalsViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val goals = FakeGoals().apply {
        items = listOf(goal(1, funded = "400"), goal(3, name = "Bike", funded = "250"), goal(2, isArchived = true))
    }
    private val accounts = FakeAccounts()
    private val vm by lazy { GoalsViewModel(GetGoalsUseCase(goals), GetAccountsUseCase(accounts)) }

    @Test fun loadsActiveGoalsOnceInTheApiOrder() = runTest {
        vm.triggerEvent(Event.Init); vm.triggerEvent(Event.Init); vm.triggerEvent(Event.Resumed)
        runCurrent()
        assertEquals(listOf(false), goals.loads)
        val state = vm.mainState.value
        assertEquals(listOf(1, 3), state.goals.map { it.id })
        assertEquals(0, BigDecimal("650").compareTo(state.savedTotal))
        assertEquals("Everyday account", state.accounts[1]?.name)
        assertFalse(state.isLoading)
    }

    @Test fun returningToTheScreenReloads() = runTest {
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.Resumed); runCurrent()
        assertEquals(listOf(false, false), goals.loads)
    }

    @Test fun archivedGoalsAreLoadedOnlyWhenShown() = runTest {
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.ShowArchivedToggled); runCurrent()
        assertEquals(listOf(false, true), goals.loads)
        assertEquals(listOf(2), vm.mainState.value.goals.map { it.id })
    }

    @Test fun searchFiltersByName() = runTest {
        vm.triggerEvent(Event.Init); runCurrent()
        vm.triggerEvent(Event.SearchClicked)
        vm.triggerEvent(Event.QueryUpdated("bik"))
        assertEquals(listOf(3), vm.mainState.value.visibleGoals.map { it.id })
        vm.triggerEvent(Event.SearchClicked)
        assertEquals("", vm.mainState.value.query)
    }

    @Test fun aFailedRefreshKeepsTheGoalsAndShowsAnError() = runTest {
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init); runCurrent()
        goals.loadResponse = { Result.Error(DomainError.Network) }
        vm.triggerEvent(Event.Refresh); runCurrent()
        assertEquals(2, vm.mainState.value.goals.size)
        assertEquals(Effect.ShowGenericError(), effects.last())
    }

    @Test fun tilesAndTheFabOpenTheirScreens() = runTest {
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.GoalClicked(goal(3)))
        vm.triggerEvent(Event.AddGoalClicked)
        assertEquals(listOf(Effect.GoToGoal(3), Effect.GoToNewGoal), effects)
    }
}
