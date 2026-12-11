package com.afaneca.myfin.data.model

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsDtoTest {
    @Test
    fun mapsPlannedAndSpentAmountsAndBudgetExclusionToDomain() {
        val json = """
            {
              "categories": [
                {
                  "category_id": 12,
                  "name": "Groceries",
                  "exclude_from_budgets": 0,
                  "planned_amount_credit": "0",
                  "planned_amount_debit": "600.5",
                  "current_amount_credit": 0,
                  "current_amount_debit": 532.16
                },
                {
                  "category_id": 13,
                  "name": "Reimbursed",
                  "exclude_from_budgets": 1,
                  "planned_amount_debit": null
                }
              ]
            }
        """.trimIndent()

        val categories = Moshi.Builder().build()
            .adapter(MonthlyExpensesIncomeDistributionDto::class.java)
            .fromJson(json)!!
            .categories
            .map { it.toDomain() }

        assertEquals("600.5", categories[0].plannedExpense.toPlainString())
        assertEquals("532.16", categories[0].expense.toPlainString())
        assertFalse(categories[0].isExcludedFromBudgets)
        assertEquals(0, categories[1].plannedExpense.signum())
        assertEquals(0, categories[1].expense.signum())
        assertTrue(categories[1].isExcludedFromBudgets)
    }
}
