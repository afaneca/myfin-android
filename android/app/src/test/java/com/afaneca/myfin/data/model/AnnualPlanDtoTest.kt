package com.afaneca.myfin.data.model

import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanPace
import com.afaneca.myfin.domain.model.AnnualPlanRoute
import com.afaneca.myfin.domain.model.CategoryAmount
import com.squareup.moshi.Moshi
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class AnnualPlanDtoTest {
    private val moshi = Moshi.Builder().build()

    @Test fun disabledOverviewHasNoPlan() {
        val overview = moshi.adapter(AnnualPlanOverviewDto::class.java)
            .fromJson("""{"enabled": false, "year": 2026}""")!!
            .toDomain()
        assertFalse(overview.isEnabled)
        assertNull(overview.plan)
    }

    @Test fun mapsTheOverviewAmountsToCents() {
        val json = """
            {
              "enabled": true, "year": 2026, "current_month": 6, "closed_months": 5, "inherited": false,
              "categories": [{
                "category_id": 12, "name": "Car", "margin": 300, "closed_pool": 120.5, "this_month_remaining": 40,
                "free_now": 160.5, "envelope": 1500, "spent_ytd": 700.333, "expected_to_date": 650,
                "received": 40, "routed_out": 0, "pace": "amber",
                "received_from": [{"category_id": 7, "amount": 40}], "routed_to": [],
                "months": [{"month": 1, "has_budget": true, "is_estimate": false, "is_closed": true, "planned": 100,
                  "actual": 80, "routed_out": 0, "received": 40, "routed_to": [],
                  "received_from": [{"category_id": 7, "amount": 40}]}]
              }],
              "left_budget": {"total": 25, "months": [{"month": 1, "amount": 25,
                "categories": [{"category_id": 7, "amount": 25}]}]},
              "totals": {"free_now": 160.5, "categories_to_watch": 1, "routed": 40}
            }
        """.trimIndent()
        val plan = moshi.adapter(AnnualPlanOverviewDto::class.java).fromJson(json)!!.toDomain().plan!!
        val category = plan.categories.single()
        assertEquals(6, plan.currentMonth)
        assertEquals(AnnualPlanPace.AMBER, category.pace)
        assertEquals(BigDecimal("700.33"), category.spentYtd)
        assertEquals(listOf(CategoryAmount(7, BigDecimal("40.00"))), category.months.single().receivedFrom)
        assertEquals(BigDecimal("25.00"), plan.leftBudgetTotal)
    }

    @Test fun sendsMarginsAsTwoDecimalStrings() {
        val request = AnnualPlanConfig(
            year = 2026, version = 3, isInherited = true, inheritedFromYear = 2025,
            margins = listOf(AnnualPlanMargin(12, BigDecimal("12.5"))),
            routes = listOf(AnnualPlanRoute(7, 12, 60)),
        ).toSaveRequest()
        val json = moshi.adapter(SaveAnnualPlanConfigRequestDto::class.java).toJson(request)
        assertEquals(
            """{"version":3,"plans":[{"category_id":12,"margin":"12.50"}],""" +
                """"routes":[{"source_category_id":7,"destination_category_id":12,"percent":60}]}""",
            json,
        )
    }
}
