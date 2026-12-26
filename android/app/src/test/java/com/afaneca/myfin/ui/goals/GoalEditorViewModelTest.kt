package com.afaneca.myfin.ui.goals

import com.afaneca.myfin.R
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.GoalFundingType
import com.afaneca.myfin.domain.usecase.GetAccountsUseCase
import com.afaneca.myfin.domain.usecase.GetGoalsUseCase
import com.afaneca.myfin.domain.usecase.SaveGoalUseCase
import com.afaneca.myfin.testing.FakeAccounts
import com.afaneca.myfin.testing.FakeGoals
import com.afaneca.myfin.testing.MainDispatcherRule
import com.afaneca.myfin.testing.captureFlowEffects
import com.afaneca.myfin.testing.goal
import com.afaneca.myfin.ui.goals.editor.GoalEditorContract.Effect
import com.afaneca.myfin.ui.goals.editor.GoalEditorContract.Event
import com.afaneca.myfin.ui.goals.editor.GoalEditorViewModel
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
class GoalEditorViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val goals = FakeGoals()
    private val accounts = FakeAccounts()
    private val vm by lazy {
        GoalEditorViewModel(GetGoalsUseCase(goals), GetAccountsUseCase(accounts), SaveGoalUseCase(goals))
    }

    private fun fillNewGoal() {
        vm.triggerEvent(Event.NameUpdated("  Emergency fund  "))
        vm.triggerEvent(Event.AmountUpdated("1000"))
    }

    @Test fun anOlderApiNeverGetsIconOrColour() = runTest {
        goals.supportsAppearance = false
        vm.triggerEvent(Event.Init(null)); runCurrent()
        assertFalse(vm.mainState.value.supportsAppearance)

        vm.triggerEvent(Event.IconSelected("car"))
        vm.triggerEvent(Event.ColorSelected("teal-color"))
        fillNewGoal()
        vm.triggerEvent(Event.SaveClicked); runCurrent()

        val write = goals.writes.single()
        assertNull(write.goalId)
        assertEquals("Emergency fund", write.goal.name)
        assertNull(write.goal.iconKey)
        assertNull(write.goal.colorGradient)
    }

    @Test fun aNewerApiGetsOnlyWhatWasChosenHere() = runTest {
        vm.triggerEvent(Event.Init(1)); runCurrent()
        assertEquals("Holiday", vm.mainState.value.name)
        assertEquals("travel", vm.mainState.value.iconKey)

        vm.triggerEvent(Event.ColorSelected("teal-color"))
        vm.triggerEvent(Event.SaveClicked); runCurrent()

        val write = goals.writes.single()
        assertEquals(1, write.goalId)
        assertNull(write.goal.iconKey)
        assertEquals("teal-color", write.goal.colorGradient)
    }

    @Test fun anArchivedGoalIsFoundInTheFullListAndStaysArchived() = runTest {
        vm.triggerEvent(Event.Init(2)); runCurrent()
        assertEquals(listOf(false, true), goals.loads)
        assertEquals("Car", vm.mainState.value.name)

        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertTrue(goals.writes.single().goal.isArchived)
    }

    @Test fun aNewGoalWithTheSamePriorityGoesAfterTheOlderOne() = runTest {
        vm.triggerEvent(Event.Init(null)); runCurrent()
        vm.triggerEvent(Event.PriorityUpdated("10"))

        val rank = vm.mainState.value.rank
        assertEquals(2, rank.position)
        assertEquals(2, rank.total)
        assertEquals("Holiday", rank.tiedWith?.name)
        assertTrue(rank.tiedGoalGoesFirst(null))

        vm.triggerEvent(Event.PriorityIncreased)
        assertEquals(1, vm.mainState.value.rank.position)
        assertNull(vm.mainState.value.rank.tiedWith)
    }

    @Test fun priorityNeverDropsBelowOne() = runTest {
        vm.triggerEvent(Event.Init(null)); runCurrent()
        vm.triggerEvent(Event.PriorityDecreased)
        assertEquals("1", vm.mainState.value.priority)
        vm.triggerEvent(Event.PriorityUpdated("4a2"))
        assertEquals("42", vm.mainState.value.priority)
    }

    @Test fun coverageAndMonthlyAmountUseThePreviewOfEachAccount() = runTest {
        vm.triggerEvent(Event.Init(null)); runCurrent()
        fillNewGoal()
        vm.triggerEvent(Event.AccountAdded(1))
        vm.triggerEvent(Event.FundingAmountUpdated(1, "50"))

        // Half of the 100.50 balance.
        val state = vm.mainState.value
        assertEquals(0, BigDecimal("50.25").compareTo(state.covered))
        assertEquals(5, state.coveredPercent)

        // A due date already past leaves one month: 949.75 rounded up.
        vm.triggerEvent(Event.DueDateUpdated(System.currentTimeMillis() / 1000 - 86_400))
        assertEquals(BigDecimal("950"), vm.mainState.value.monthlyNeeded)

        vm.triggerEvent(Event.FundingTypeUpdated(1, GoalFundingType.ABSOLUTE))
        vm.triggerEvent(Event.FundingAmountUpdated(1, "1000"))
        assertNull(vm.mainState.value.monthlyNeeded)
    }

    @Test fun invalidFundingIsRejectedLikeOnTheWeb() = runTest {
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init(null)); runCurrent()
        fillNewGoal()
        vm.triggerEvent(Event.AccountAdded(1))
        vm.triggerEvent(Event.AccountAdded(1))
        assertEquals(1, vm.mainState.value.funding.size)

        vm.triggerEvent(Event.FundingAmountUpdated(1, "120"))
        assertEquals(R.string.goals_error_percent, vm.mainState.value.validationError)
        vm.triggerEvent(Event.FundingTypeUpdated(1, GoalFundingType.ABSOLUTE))
        vm.triggerEvent(Event.FundingAmountUpdated(1, "1200"))
        assertEquals(R.string.goals_error_above_target, vm.mainState.value.validationError)

        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertTrue(goals.writes.isEmpty())
        assertEquals(Effect.ShowValidationError(R.string.goals_error_above_target), effects.last())
    }

    @Test fun nameAndAmountAreRequired() = runTest {
        vm.triggerEvent(Event.Init(null)); runCurrent()
        assertEquals(R.string.goals_error_name_required, vm.mainState.value.validationError)
        vm.triggerEvent(Event.NameUpdated("Bike"))
        assertEquals(R.string.goals_error_amount_required, vm.mainState.value.validationError)
        vm.triggerEvent(Event.AmountUpdated("300"))
        assertTrue(vm.mainState.value.isValid)
    }

    @Test fun savingReportsWhetherTheGoalIsNewAndAFailureKeepsTheForm() = runTest {
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init(null)); runCurrent()
        fillNewGoal()

        goals.writeResult = Result.Error(DomainError.Unknown)
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertEquals(Effect.ShowGenericError(), effects.last())
        assertEquals("  Emergency fund  ", vm.mainState.value.name)
        assertFalse(vm.mainState.value.isSaving)

        goals.writeResult = Result.Success(Unit)
        vm.triggerEvent(Event.SaveClicked); runCurrent()
        assertEquals(Effect.GoalSaved(isNew = true), effects.last())
    }

    @Test fun aGoalThatNoLongerExistsGoesBack() = runTest {
        goals.items = listOf(goal(1))
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(Event.Init(42)); runCurrent()
        assertEquals(Effect.GoBack, effects.last())
    }
}
