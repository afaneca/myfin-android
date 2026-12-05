package com.afaneca.myfin.ui.budgets.categories

import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.model.BudgetDetails
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetCategoriesContractTest {
    @Test
    fun closedBudgetSortsVisibleExpensesByCurrentAmount() {
        val state = BudgetCategoriesContract.MainState(
            budget = budgetDetails(
                isOpen = false,
                categories = listOf(
                    category(name = "Lower current", currentExpenses = "10", plannedExpenses = "90"),
                    category(name = "Higher current", currentExpenses = "80", plannedExpenses = "20"),
                    category(
                        name = "Excluded",
                        currentExpenses = "1000",
                        plannedExpenses = "1000",
                        isExcludedFromBudgets = true,
                    ),
                ),
            ),
        )

        assertEquals(
            listOf("Higher current", "Lower current"),
            state.visibleCategories.map { it.name },
        )
    }

    @Test
    fun openBudgetSortsSelectedIncomeByPlannedAmount() {
        val state = BudgetCategoriesContract.MainState(
            showExpenses = false,
            budget = budgetDetails(
                isOpen = true,
                categories = listOf(
                    category(name = "Lower planned", currentIncome = "900", plannedIncome = "10"),
                    category(name = "Higher planned", currentIncome = "10", plannedIncome = "80"),
                ),
            ),
        )

        assertEquals(
            listOf("Higher planned", "Lower planned"),
            state.visibleCategories.map { it.name },
        )
    }

    @Test
    fun overBudgetIncludesOnlyOverspentCategoriesForOpenAndClosedBudgets() {
        listOf(true, false).forEach { isOpen ->
            val state = BudgetCategoriesContract.MainState(
                filter = BudgetCategoryFilter.OVER_BUDGET,
                budget = budgetDetails(isOpen, listOf(
                    category("Over", currentExpenses = "120", plannedExpenses = "100"),
                    category("Unplanned spending", currentExpenses = "10"),
                    category("Under", currentExpenses = "80", plannedExpenses = "100"),
                    category("Exactly on budget", currentExpenses = "100.00", plannedExpenses = "100"),
                    category("Excluded", currentExpenses = "200", plannedExpenses = "100",
                        isExcludedFromBudgets = true),
                )),
            )

            assertEquals(listOf("Over", "Unplanned spending"), state.visibleCategories.map { it.name })
        }
    }

    @Test
    fun underBudgetIncludesUnspentAndPartiallySpentCategories() {
        val state = BudgetCategoriesContract.MainState(
            filter = BudgetCategoryFilter.UNDER_BUDGET,
            budget = budgetDetails(true, listOf(
                category("Partially spent", currentExpenses = "20", plannedExpenses = "100"),
                category("Unspent", plannedExpenses = "50"),
                category("Over", currentExpenses = "120", plannedExpenses = "100"),
                category("Exactly on budget", currentExpenses = "100", plannedExpenses = "100.00"),
                category("No budget or spending"),
                category("Excluded", plannedExpenses = "200", isExcludedFromBudgets = true),
            )),
        )

        assertEquals(listOf("Partially spent", "Unspent"), state.visibleCategories.map { it.name })
    }

    @Test
    fun searchNarrowsTheFilteredCategoriesAndClearingItPreservesTheFilter() {
        val state = BudgetCategoriesContract.MainState(
            filter = BudgetCategoryFilter.UNDER_BUDGET,
            query = "  FOOD  ",
            budget = budgetDetails(true, listOf(
                category("Food shopping", currentExpenses = "50", plannedExpenses = "100"),
                category("Food delivery", currentExpenses = "100", plannedExpenses = "50"),
                category("Transport", plannedExpenses = "30"),
            )),
        )

        assertEquals(listOf("Food shopping"), state.visibleCategories.map { it.name })
        assertEquals(listOf("Food shopping", "Transport"),
            state.copy(query = "").visibleCategories.map { it.name })
    }

    @Test
    fun incomeTabFiltersByIncomeInsteadOfExpenses() {
        val state = BudgetCategoriesContract.MainState(
            filter = BudgetCategoryFilter.OVER_BUDGET,
            showExpenses = false,
            budget = budgetDetails(true, listOf(
                category("Overspent", currentExpenses = "120", plannedExpenses = "100",
                    currentIncome = "10", plannedIncome = "50"),
                category("Income above plan", currentExpenses = "20", plannedExpenses = "100",
                    currentIncome = "100", plannedIncome = "50"),
            )),
        )

        assertEquals(listOf("Income above plan"), state.visibleCategories.map { it.name })
        assertEquals(listOf("Overspent"), state.copy(filter = BudgetCategoryFilter.UNDER_BUDGET)
            .visibleCategories.map { it.name })
        assertEquals(listOf("Overspent"), state.copy(showExpenses = true)
            .visibleCategories.map { it.name })
    }

    @Test
    fun incomeFiltersExcludeExactlyOnBudgetAndExcludedCategories() {
        listOf(true, false).forEach { isOpen ->
            val state = BudgetCategoriesContract.MainState(
                showExpenses = false,
                budget = budgetDetails(isOpen, listOf(
                    category("Above income plan", currentIncome = "120", plannedIncome = "100"),
                    category("Below income plan", currentIncome = "20", plannedIncome = "100"),
                    category("Exactly on income plan", currentIncome = "100.00", plannedIncome = "100"),
                    category("Excluded", currentIncome = "150", plannedIncome = "100",
                        isExcludedFromBudgets = true),
                )),
            )

            assertEquals(listOf("Above income plan"), state.copy(filter = BudgetCategoryFilter.OVER_BUDGET)
                .visibleCategories.map { it.name })
            assertEquals(listOf("Below income plan"), state.copy(filter = BudgetCategoryFilter.UNDER_BUDGET)
                .visibleCategories.map { it.name })
        }
    }

    @Test
    fun changingPlannedAmountsRecomputesWhichCategoriesMatchTheFilter() {
        val category = category("Groceries", currentExpenses = "120", plannedExpenses = "100")
        val budget = budgetDetails(true, listOf(category))
        val state = BudgetCategoriesContract.MainState(
            filter = BudgetCategoryFilter.OVER_BUDGET,
            budget = budget,
        )

        assertEquals(1, state.visibleCategories.size)
        val updated = state.copy(budget = budget.copy(
            categories = listOf(category.copy(plannedExpenses = "150".toBigDecimal())),
        ))
        assertEquals(emptyList<BudgetCategory>(), updated.visibleCategories)
        assertEquals(listOf("Groceries"), updated.copy(filter = BudgetCategoryFilter.UNDER_BUDGET)
            .visibleCategories.map { it.name })
    }

    @Test
    fun amountValidationAcceptsZeroAndCommaDecimalsButRejectsInvalidPlans() {
        val state = BudgetCategoriesContract.CategoryDetailsState(
            category = category("Test", plannedExpenses = "100"), showExpenses = true,
            plannedAmountInput = "100",
        )
        listOf("0", "150,50", "200.75").forEach { input ->
            org.junit.Assert.assertTrue(state.copy(plannedAmountInput = input).canSave)
        }
        listOf("", "invalid", "-1", "100", "100.00").forEach { input ->
            org.junit.Assert.assertFalse(state.copy(plannedAmountInput = input).canSave)
        }
        org.junit.Assert.assertFalse(state.copy(plannedAmountInput = "150", isSaving = true).canSave)
    }

    private fun budgetDetails(
        isOpen: Boolean,
        categories: List<BudgetCategory>,
    ) = BudgetDetails(
        month = 8,
        year = 2026,
        observations = null,
        isOpen = isOpen,
        initialBalance = BigDecimal.ZERO,
        essentialExpenses = BigDecimal.ZERO,
        transactionCount = null,
        categories = categories,
    )

    private fun category(
        name: String,
        currentExpenses: String = "0",
        plannedExpenses: String = "0",
        currentIncome: String = "0",
        plannedIncome: String = "0",
        isExcludedFromBudgets: Boolean = false,
    ) = BudgetCategory(
        id = name.hashCode(),
        name = name,
        description = null,
        colorGradient = null,
        isExcludedFromBudgets = isExcludedFromBudgets,
        plannedIncome = plannedIncome.toBigDecimal(),
        plannedExpenses = plannedExpenses.toBigDecimal(),
        currentIncome = currentIncome.toBigDecimal(),
        currentExpenses = currentExpenses.toBigDecimal(),
    )
}
