package com.afaneca.myfin.data.model

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetDetailsDtoTest {
    @Test
    fun mapsBudgetDetailsAndCategoryAmountsToDomain() {
        val json = """
            {
              "month": 7,
              "year": 2026,
              "observations": "Summer plans",
              "is_open": false,
              "initial_balance": 1200.5,
              "debit_essential_trx_total": 42.25,
              "categories": [
                {
                  "category_id": 12,
                  "name": "Groceries",
                  "description": "Weekly shopping",
                  "color_gradient": "green-gradient",
                  "icon_key": "groceries",
                  "exclude_from_budgets": 0,
                  "planned_amount_credit": 0,
                  "planned_amount_debit": 600,
                  "current_amount_credit": 0,
                  "current_amount_debit": 532.16
                }
              ]
            }
        """.trimIndent()

        val dto = Moshi.Builder()
            .build()
            .adapter(BudgetDetailsDto::class.java)
            .fromJson(json)

        val details = dto?.toDomain()
        assertTrue(details != null)
        assertEquals(false, details?.isOpen)
        assertEquals("1200.5", details?.initialBalance?.toPlainString())
        assertEquals("532.16", details?.categories?.single()?.currentExpenses?.toPlainString())
        assertEquals(false, details?.categories?.single()?.isExcludedFromBudgets)
        assertEquals("groceries", details?.categories?.single()?.iconKey)
    }
}
