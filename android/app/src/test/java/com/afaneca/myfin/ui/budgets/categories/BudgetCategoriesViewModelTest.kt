package com.afaneca.myfin.ui.budgets.categories

import com.afaneca.myfin.budgets.*
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetCategoriesViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val init = BudgetCategoriesContract.Event.Init(42, true, BudgetCategoryFilter.OVER_BUDGET)

    @Test fun initializesWithFilterAndReusesTheLoadedBudgetWhenSwitchingTabs() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.categoriesViewModel()
        vm.triggerEvent(init)
        runCurrent()
        assertEquals(listOf("Groceries"), vm.mainState.value.visibleCategories.map { it.name })
        vm.triggerEvent(init.copy(showExpenses = false))
        runCurrent()
        assertEquals(1, gateway.detailRequests.size)
        assertEquals(listOf("Transport"), vm.mainState.value.visibleCategories.map { it.name })
    }

    @Test fun failedLoadShowsErrorAndTheSameBudgetCanBeRetried() = runTest {
        val gateway = FakeBudgetGateway().apply { detailsResponse = { Result.Error(DomainError.Network) } }
        val vm = gateway.categoriesViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(init)
        runCurrent()
        assertFalse(vm.mainState.value.isLoading)
        assertEquals(listOf(BudgetCategoriesContract.Effect.ShowGenericError()), effects)
        gateway.detailsResponse = { Result.Success(gateway.storedBudget) }
        vm.triggerEvent(init)
        runCurrent()
        assertNotNull(vm.mainState.value.budget)
    }

    @Test fun searchAndClearOperateLocallyWithinTheFilter() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.categoriesViewModel()
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.QueryInputUpdated("missing"))
        assertTrue(vm.mainState.value.visibleCategories.isEmpty())
        vm.triggerEvent(BudgetCategoriesContract.Event.ClearQueryClicked)
        assertEquals(listOf("Groceries"), vm.mainState.value.visibleCategories.map { it.name })
        assertEquals(1, gateway.detailRequests.size)
    }

    @Test fun categorySheetUsesTheSelectedIncomePlanAndDismissesWithoutSaving() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.categoriesViewModel()
        vm.triggerEvent(init.copy(showExpenses = false))
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(gateway.storedBudget.categories.first()))
        assertEquals("200", vm.mainState.value.categoryDetails?.plannedAmountInput)
        assertFalse(vm.mainState.value.categoryDetails!!.showExpenses)
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryDetailsDismissed)
        assertNull(vm.mainState.value.categoryDetails)
        assertTrue(gateway.updates.isEmpty())
    }

    @Test fun savingAnExpensePlanPreservesIncomeAndOtherCategoriesAndRefreshesTheFilter() = runTest {
        val gateway = FakeBudgetGateway()
        val original = gateway.storedBudget
        val vm = gateway.categoriesViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(original.categories.first()))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountUpdated("150,50"))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
        runCurrent()
        val update = gateway.updates.single()
        assertEquals(42, update.id)
        assertEquals("Monthly plan", update.observations)
        assertEquals("150.50", update.budget.categories.first().plannedExpenses.toPlainString())
        assertEquals(original.categories.first().plannedIncome, update.budget.categories.first().plannedIncome)
        assertEquals(original.categories.drop(1), update.budget.categories.drop(1))
        assertNull(vm.mainState.value.categoryDetails)
        assertEquals(BudgetCategoryFilter.OVER_BUDGET, vm.mainState.value.filter)
        assertTrue(vm.mainState.value.visibleCategories.isEmpty())
        assertEquals(listOf(42, 42), gateway.detailRequests)
        assertEquals(listOf(BudgetCategoriesContract.Effect.ShowCategoryUpdated), effects)
    }

    @Test fun savingAnIncomePlanPreservesExpenses() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.categoriesViewModel()
        vm.triggerEvent(init.copy(showExpenses = false))
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(gateway.storedBudget.categories.first()))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountUpdated("0"))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
        runCurrent()
        assertEquals("0", gateway.updates.single().budget.categories.first().plannedIncome.toPlainString())
        assertEquals("100", gateway.updates.single().budget.categories.first().plannedExpenses.toPlainString())
    }

    @Test fun invalidPlansDoNotReachTheGateway() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.categoriesViewModel()
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(gateway.storedBudget.categories.first()))
        listOf("", "invalid", "-1").forEach { amount ->
            vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountUpdated(amount))
            vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
            runCurrent()
        }
        assertTrue(gateway.updates.isEmpty())
    }

    @Test fun failedSavePreservesTheEditorAndAllowsRetry() = runTest {
        val gateway = FakeBudgetGateway().apply { updateResult = Result.Error(DomainError.ServerError) }
        val vm = gateway.categoriesViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(gateway.storedBudget.categories.first()))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountUpdated("150"))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
        runCurrent()
        assertEquals("150", vm.mainState.value.categoryDetails?.plannedAmountInput)
        assertFalse(vm.mainState.value.categoryDetails!!.isSaving)
        assertEquals(listOf(BudgetCategoriesContract.Effect.ShowGenericError()), effects)
        gateway.updateResult = Result.Success(Unit)
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
        runCurrent()
        assertEquals(2, gateway.updates.size)
        assertNull(vm.mainState.value.categoryDetails)
    }

    @Test fun duplicateSaveWhilePendingIsIgnored() = runTest {
        val gateway = FakeBudgetGateway()
        val pending = CompletableDeferred<Unit>()
        gateway.beforeUpdate = { pending.await() }
        val vm = gateway.categoriesViewModel()
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(gateway.storedBudget.categories.first()))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountUpdated("150"))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
        runCurrent()
        assertTrue(vm.mainState.value.categoryDetails!!.isSaving)
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
        runCurrent()
        assertEquals(1, gateway.updates.size)
        pending.complete(Unit)
        runCurrent()
    }

    @Test fun aSingleAmountIsNeverSavedForACategoryWithItemsOrInAClosedBudget() = runTest {
        val withItems = budgetCategory(expenseItems = listOf(budgetItem("Market", "100")))
        listOf(
            budgetDetails(categories = listOf(withItems)),
            budgetDetails(isOpen = false),
        ).forEach { budget ->
            val gateway = FakeBudgetGateway().apply { storedBudget = budget }
            val vm = gateway.categoriesViewModel()
            vm.triggerEvent(init)
            runCurrent()
            vm.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(budget.categories.first()))
            vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountUpdated("150"))
            vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
            runCurrent()
            assertTrue(gateway.updates.isEmpty())
        }
    }

    @Test fun aConflictClosesTheOutdatedSheetReloadsAndExplains() = runTest {
        val gateway = FakeBudgetGateway().apply { updateResult = Result.Error(DomainError.Conflict) }
        val vm = gateway.categoriesViewModel()
        val effects = captureEffects(vm.effect)
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryClicked(gateway.storedBudget.categories.first()))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountUpdated("150"))
        vm.triggerEvent(BudgetCategoriesContract.Event.PlannedAmountSaveClicked)
        runCurrent()
        assertNull(vm.mainState.value.categoryDetails)
        assertEquals(2, gateway.detailRequests.size)
        assertEquals(
            listOf(BudgetCategoriesContract.Effect.ShowGenericError(com.afaneca.myfin.R.string.budget_breakdown_conflict)),
            effects,
        )
    }

    @Test fun aSavedBreakdownReloadsTheBudgetAndKeepsTheSelectedTab() = runTest {
        val gateway = FakeBudgetGateway()
        val vm = gateway.categoriesViewModel()
        vm.triggerEvent(init)
        runCurrent()
        vm.triggerEvent(BudgetCategoriesContract.Event.CategoryTypeSelected(false))
        vm.triggerEvent(BudgetCategoriesContract.Event.BreakdownSaved)
        runCurrent()
        assertEquals(2, gateway.detailRequests.size)
        assertFalse(vm.mainState.value.showExpenses)
    }
}
