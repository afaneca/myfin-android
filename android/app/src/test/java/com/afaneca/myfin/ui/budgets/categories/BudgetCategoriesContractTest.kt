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
