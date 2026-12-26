package com.afaneca.myfin.ui.goals

import com.afaneca.myfin.domain.model.GoalFundingAccount
import com.afaneca.myfin.domain.model.GoalFundingType
import com.afaneca.myfin.domain.usecase.DeleteGoalUseCase
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetGoalsUseCase
import com.afaneca.myfin.domain.usecase.SaveGoalUseCase
import com.afaneca.myfin.testing.FakeAccounts
import com.afaneca.myfin.testing.FakeGoals
import com.afaneca.myfin.testing.MainDispatcherRule
import com.afaneca.myfin.testing.captureFlowEffects
import com.afaneca.myfin.testing.goal
import com.afaneca.myfin.ui.goals.details.GoalDetailsContract.Effect
import com.afaneca.myfin.ui.goals.details.GoalDetailsContract.Event
import com.afaneca.myfin.ui.goals.details.GoalDetailsViewModel
import java.math.BigDecimal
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
class GoalDetailsViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val goals = FakeGoals()
    private val accounts = FakeAccounts()
    private val vm by lazy {
        GoalDetailsViewModel(
            GetGoalsUseCase(goals),
            GetAccountsUseCase(accounts),
            SaveGoalUseCase(goals),
            DeleteGoalUseCase(goals),
        )
    }

    @Test fun archivingSendsTheGoalBackWithoutIconOrColour() = runTest {
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init(1)); runCurrent()
        vm.triggerEvent(Event.ArchiveToggled); runCurrent()

        val write = goals.writes.single()
        assertEquals(1, write.goalId)
        assertTrue(write.goal.isArchived)
        assertNull(write.goal.iconKey)
        assertNull(write.goal.colorGradient)
        assertEquals(1, write.goal.fundingAccounts.single().accountId)
        assertTrue(effects.contains(Effect.ShowArchiveChanged(isArchived = true)))
    }

    @Test fun anArchivedGoalIsLoadedFromTheFullList() = runTest {
        vm.triggerEvent(Event.Init(2)); runCurrent()
        assertEquals(listOf(false, true), goals.loads)
        assertEquals("Car", vm.mainState.value.goal?.name)
    }

    @Test fun deletingAsksFirstThenReportsIt() = runTest {
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init(1)); runCurrent()
        vm.triggerEvent(Event.DeleteClicked)
        assertTrue(vm.mainState.value.isDeleteConfirmationOpen)
        vm.triggerEvent(Event.DismissDeleteConfirmation)
        assertFalse(vm.mainState.value.isDeleteConfirmationOpen)
        assertTrue(goals.deletions.isEmpty())

        vm.triggerEvent(Event.DeleteClicked)
        vm.triggerEvent(Event.ConfirmDeleteClicked); runCurrent()
        assertEquals(listOf(1), goals.deletions)
        assertEquals(Effect.GoalDeleted, effects.last())
    }

    @Test fun theShortfallComparesWhatEachAccountGivesWithItsShare() = runTest {
        goals.items = listOf(
            goal(
                1,
                amount = "1000",
                funded = "20",
                isUnderfundedByPriority = true,
                fundingAccounts = listOf(
                    // Half of the 100.50 balance would be 50.25.
                    GoalFundingAccount(1, GoalFundingType.RELATIVE, BigDecimal("50"), BigDecimal("20")),
                    GoalFundingAccount(2, GoalFundingType.ABSOLUTE, BigDecimal("10"), BigDecimal("10")),
                ),
            ),
        )
        vm.triggerEvent(Event.Init(1)); runCurrent()
        val shortfall = vm.mainState.value.priorityShortfall!!
        assertEquals(1, shortfall.accountCount)
        assertEquals(0, BigDecimal("20").compareTo(shortfall.gets))
        assertEquals(0, BigDecimal("50.25").compareTo(shortfall.configured))
    }

    @Test fun noShortfallWhenTheServerSaysPriorityTakesNothing() = runTest {
        vm.triggerEvent(Event.Init(1)); runCurrent()
        assertNull(vm.mainState.value.priorityShortfall)
    }
}
