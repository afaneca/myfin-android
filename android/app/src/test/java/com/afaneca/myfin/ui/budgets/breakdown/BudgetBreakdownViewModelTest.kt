package com.afaneca.myfin.ui.budgets.breakdown

import com.afaneca.myfin.R
import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.BudgetBreakdownUpdate
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.Effect
import com.afaneca.myfin.ui.budgets.breakdown.BudgetBreakdownContract.Event
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetBreakdownViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val withItems = budgetDetails(categories = listOf(
        budgetCategory(expenseItems = listOf(budgetItem("Electricity", "62.5"), budgetItem("Water", "37.5"))),
        budgetCategory(id = 2, name = "Transport", expenseItems = listOf(budgetItem("Fuel", "100"))),
    ))

    private fun gateway(budget: BudgetDetails = withItems) = FakeBudgetGateway().apply { storedBudget = budget }

    private fun TestScope.open(gateway: FakeBudgetGateway, showExpenses: Boolean = true): BudgetBreakdownViewModel {
        val vm = gateway.breakdownViewModel()
        vm.triggerEvent(Event.Init(budgetId = 42, categoryId = 1, showExpenses = showExpenses))
        runCurrent()
        return vm
    }

    private val BudgetBreakdownViewModel.state get() = mainState.value
    private val BudgetBreakdownViewModel.labels get() = state.items.map { it.label }
    private fun BudgetBreakdownViewModel.key(index: Int) = state.items[index].key

    @Test fun loadsTheItemsOfTheSelectedDirectionAndHasNothingToSave() = runTest {
        val vm = open(gateway())
        assertEquals(listOf("Electricity", "Water"), vm.labels)
        assertEquals(listOf("62.50", "37.50"), vm.state.items.map { it.amount })
        assertEquals(0, "100".toBigDecimal().compareTo(vm.state.total))
        assertFalse(vm.state.canSave)
    }

    @Test fun splittingASingleAmountKeepsTheTotalAndRequiresAName() = runTest {
        val gateway = gateway()
        val vm = open(gateway, showExpenses = false)
        assertEquals(listOf("" to "200"), vm.state.items.map { it.label to it.amount })
        assertFalse(vm.state.canSave)

        vm.triggerEvent(Event.LabelUpdated(vm.key(0), "  Salary "))
        assertTrue(vm.state.canSave)
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()

        val update = gateway.updates.single()
        assertEquals(BudgetBreakdownUpdate(1, false, listOf(budgetItem("Salary", "200"))), update.breakdown)
        assertEquals("200", update.budget.categories.first().plannedIncome.toPlainString())
    }

    @Test fun savingSendsTheItemsInOrderWithTheirSumAndLeavesOtherCategoriesAlone() = runTest {
        val gateway = gateway()
        val vm = open(gateway)
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.ItemAdded)
        vm.triggerEvent(Event.LabelUpdated(vm.key(2), "Internet"))
        vm.triggerEvent(Event.AmountUpdated(vm.key(2), "34.90"))
        vm.triggerEvent(Event.ItemMovedUp(vm.key(2)))
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()

        val update = gateway.updates.single()
        assertEquals(listOf("Electricity", "Internet", "Water"), update.breakdown?.items?.map { it.label })
        assertEquals("134.90", update.budget.categories.first().plannedExpenses.toPlainString())
        assertEquals("200", update.budget.categories.first().plannedIncome.toPlainString())
        assertEquals(withItems.categories[1], update.budget.categories[1])
        assertEquals("Monthly plan", update.observations)
        assertEquals(listOf(Effect.Saved), effects)
        assertFalse("A closing editor can't be submitted twice", vm.state.canSave)
    }

    @Test fun itemsMoveWithinTheListAndReorderingCountsAsAChange() = runTest {
        val vm = open(gateway())
        vm.triggerEvent(Event.ItemMovedUp(vm.key(0)))
        vm.triggerEvent(Event.ItemMovedDown(vm.key(1)))
        assertEquals(listOf("Electricity", "Water"), vm.labels)
        vm.triggerEvent(Event.ItemMovedDown(vm.key(0)))
        assertEquals(listOf("Water", "Electricity"), vm.labels)
        assertTrue(vm.state.canSave)
    }

    @Test fun theLastItemCannotBeRemoved() = runTest {
        val vm = open(gateway())
        vm.triggerEvent(Event.ItemRemoved(vm.key(0)))
        assertEquals(listOf("Water"), vm.labels)
        assertTrue(vm.state.canSave)
        vm.triggerEvent(Event.ItemRemoved(vm.key(0)))
        assertEquals(listOf("Water"), vm.labels)
    }

    @Test fun everyItemNeedsAValidNameAndAmount() = runTest {
        val gateway = gateway()
        val vm = open(gateway)
        val key = vm.key(0)
        listOf("   ", "x".repeat(256)).forEach {
            vm.triggerEvent(Event.LabelUpdated(key, it))
            assertFalse(vm.state.canSave)
        }
        vm.triggerEvent(Event.LabelUpdated(key, "x".repeat(255)))
        assertTrue(vm.state.canSave)
        listOf("", ".", "-1", "1.234").forEach {
            vm.triggerEvent(Event.AmountUpdated(key, it))
            assertFalse("amount '$it'", vm.state.canSave)
            assertFalse("amount '$it'", vm.state.canUseSingleAmount)
        }
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()
        assertTrue(gateway.updates.isEmpty())
        vm.triggerEvent(Event.AmountUpdated(key, "0"))
        assertTrue(vm.state.canSave)
    }

    @Test fun usingASingleAmountRemovesTheItemsAndKeepsTheirCurrentTotal() = runTest {
        val gateway = gateway()
        val vm = open(gateway)
        vm.triggerEvent(Event.AmountUpdated(vm.key(0), "70"))
        vm.triggerEvent(Event.SingleAmountConfirmed)
        runCurrent()

        val update = gateway.updates.single()
        assertEquals(BudgetBreakdownUpdate(1, true, emptyList()), update.breakdown)
        assertEquals(0, "107.5".toBigDecimal().compareTo(update.budget.categories.first().plannedExpenses))
    }

    @Test fun aFailedSaveKeepsTheEditsAndCanBeRetried() = runTest {
        val gateway = gateway().apply { updateResult = Result.Error(DomainError.Network) }
        val pending = CompletableDeferred<Unit>()
        gateway.beforeUpdate = { pending.await() }
        val vm = open(gateway)
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.LabelUpdated(vm.key(0), "Power"))
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()
        assertFalse(vm.state.isEditable)
        vm.triggerEvent(Event.SaveClicked)
        pending.complete(Unit)
        runCurrent()

        assertEquals(1, gateway.updates.size)
        assertEquals(listOf("Power", "Water"), vm.labels)
        assertEquals(listOf(Effect.ShowGenericError()), effects)
        assertTrue(vm.state.canSave)
    }

    @Test fun aConflictKeepsTheEditsAndRetriesWithTheLatestTotals() = runTest {
        val gateway = gateway().apply { updateResult = Result.Error(DomainError.Conflict) }
        val vm = open(gateway)
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(Event.LabelUpdated(vm.key(0), "Power"))
        val transport = withItems.categories[1].copy(plannedExpenses = "130".toBigDecimal())
        gateway.storedBudget = withItems.copy(categories = listOf(withItems.categories[0], transport))
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()
        assertEquals(listOf(Effect.ShowGenericError(R.string.budget_breakdown_conflict)), effects)
        assertEquals(listOf("Power", "Water"), vm.labels)

        gateway.updateResult = Result.Success(Unit)
        vm.triggerEvent(Event.SaveClicked)
        runCurrent()
        assertEquals("130", gateway.updates.last().budget.categories[1].plannedExpenses.toPlainString())
    }

    @Test fun closedBudgetsAreReadOnly() = runTest {
        val gateway = gateway(withItems.copy(isOpen = false))
        val vm = open(gateway)
        vm.triggerEvent(Event.LabelUpdated(vm.key(0), "Power"))
        vm.triggerEvent(Event.SingleAmountConfirmed)
        runCurrent()
        assertEquals(listOf("Electricity", "Water"), vm.labels)
        assertTrue(gateway.updates.isEmpty())
    }

    @Test fun aFailedLoadCanBeRetried() = runTest {
        val gateway = gateway().apply { detailsResponse = { Result.Error(DomainError.Network) } }
        val vm = open(gateway)
        assertTrue(vm.state.hasLoadFailed)
        gateway.detailsResponse = { Result.Success(gateway.storedBudget) }
        vm.triggerEvent(Event.Retry)
        runCurrent()
        assertFalse(vm.state.hasLoadFailed)
        assertEquals(2, vm.state.items.size)
    }
}
