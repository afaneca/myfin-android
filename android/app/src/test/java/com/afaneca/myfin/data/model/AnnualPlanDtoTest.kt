package com.afaneca.myfin.data.model

import com.afaneca.myfin.domain.model.AnnualPlanAccountMove
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanMargin
import com.afaneca.myfin.domain.model.AnnualPlanMove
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
    private val moshi = Moshi.Builder().add(SaveAnnualPlanMoveJsonAdapter).build()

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

    @Test fun sendsMarginsKeepChoicesAndMovesAsTwoDecimalStrings() {
        val request = AnnualPlanConfig(
            year = 2026, version = 3, isInherited = true, inheritedFromYear = 2025,
            margins = listOf(AnnualPlanMargin(12, BigDecimal("12.5"), keepsSurplus = false)),
            routes = listOf(AnnualPlanRoute(7, 12, 60)),
            moves = listOf(
                AnnualPlanMove(4, 12, null, BigDecimal("20"), 1_700_000_000),
                AnnualPlanMove(sourceCategoryId = 12, destinationCategoryId = 7, amount = BigDecimal("5.5")),
            ),
        ).toSaveRequest()
        val json = moshi.adapter(SaveAnnualPlanConfigRequestDto::class.java).toJson(request)
        assertEquals(
            """{"version":3,"plans":[{"category_id":12,"margin":"12.50","keep_surplus":false}],""" +
                """"routes":[{"source_category_id":7,"destination_category_id":12,"percent":60}],""" +
                """"moves":[{"source_category_id":12,"destination_category_id":null,"amount":"20.00",""" +
                """"moved_timestamp":1700000000},""" +
                """{"source_category_id":12,"destination_category_id":7,"amount":"5.50"}]}""",
            json,
        )
    }

    @Test fun mapsTheAccountAndTheMovesOfAPlan() {
        val json = """
            {
              "enabled": true, "year": 2026, "current_month": 6, "closed_months": 5,
              "categories": [{
                "category_id": 12, "name": "Car", "margin": 300, "closed_pool": 0, "this_month_remaining": 0,
                "free_now": 250, "envelope": 1500, "spent_ytd": 0, "expected_to_date": 0, "received": 0,
                "routed_out": 0, "pace": "green", "keep_surplus": false,
                "account": {"margin": 300, "kept_surplus": 0, "overspent": 0, "left_budget": 20, "received": 0,
                  "routed_out": 0, "moves": [{"move_id": 4, "category_id": null, "amount": -50,
                  "moved_timestamp": 1700000000}], "this_month_remaining": 0, "free_now": 250}
              }],
              "left_budget": {"total": 70, "moved": 50, "months": []}
            }
        """.trimIndent()
        val plan = moshi.adapter(AnnualPlanOverviewDto::class.java).fromJson(json)!!.toDomain().plan!!
        val category = plan.categories.single()
        assertFalse(category.keepsSurplus)
        assertEquals(
            listOf(AnnualPlanAccountMove(4, null, BigDecimal("-50.00"), 1_700_000_000)),
            category.account?.moves,
        )
        assertEquals(BigDecimal("250.00"), category.account?.freeNow)
        assertEquals(BigDecimal("50.00"), plan.leftBudgetMoved)
    }

    @Test fun readsTheMovesOfAConfiguration() {
        val json = """
            {"year": 2026, "version": 2, "inherited": false,
             "plans": [{"category_id": 12, "margin": 300}],
             "routes": [],
             "moves": [{"move_id": 4, "source_category_id": 12, "destination_category_id": null, "amount": 20,
               "moved_timestamp": 1700000000}]}
        """.trimIndent()
        val config = moshi.adapter(AnnualPlanConfigDto::class.java).fromJson(json)!!.toDomain()
        assertEquals(listOf(AnnualPlanMargin(12, BigDecimal("300.00"))), config.margins)
        assertEquals(listOf(AnnualPlanMove(4, 12, null, BigDecimal("20.00"), 1_700_000_000)), config.moves)
    }
}
