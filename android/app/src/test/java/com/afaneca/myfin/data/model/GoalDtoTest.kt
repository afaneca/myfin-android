package com.afaneca.myfin.data.model

import com.afaneca.myfin.data.repository.toOverview
import com.afaneca.myfin.domain.model.GoalFundingInput
import com.afaneca.myfin.domain.model.GoalFundingType
import com.afaneca.myfin.domain.model.GoalInput
import com.squareup.moshi.Moshi
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalDtoTest {
    private val moshi = Moshi.Builder().build()

    private fun overview(json: String, apiVersion: String?) =
        moshi.adapter(GoalsResponseDto::class.java).fromJson(json)!!.toOverview(apiVersion)

    private val oldApiGoal = """{"goals":[{"goal_id":3,"name":"Car","description":"","priority":5,"amount":4500,
        "due_date":null,"is_archived":false,"currently_funded_amount":2150.5,"is_underfunded":true,
        "is_underfunded_by_priority":true,"funding_accounts":[{"account_id":7,"funding_type":"relative",
        "funding_amount":20,"current_funding":2150.5}]}],
        "unallocated_funding":{"total_amount":1240,"accounts":[{"account_id":7,"amount":1240}]}}"""

    @Test fun readsGoalsAndUnallocatedFunding() {
        val result = overview(oldApiGoal, apiVersion = "5.8.0")
        val goal = result.goals.single()
        assertEquals(3, goal.id)
        assertEquals(0, BigDecimal("2150.5").compareTo(goal.currentlyFundedAmount))
        assertEquals(GoalFundingType.RELATIVE, goal.fundingAccounts.single().type)
        assertTrue(goal.isUnderfundedByPriority)
        assertEquals(0, BigDecimal("1240").compareTo(result.unallocatedTotal))
        assertEquals(7, result.unallocatedAccounts.single().accountId)
    }

    @Test fun anOlderApiHasNoAppearanceAndGetsTheDefaults() {
        val result = overview(oldApiGoal, apiVersion = "5.8.0+abc1234")
        assertFalse(result.supportsAppearance)
        val goal = result.goals.single()
        assertNull(goal.iconKey)
        assertEquals("goal", goal.displayIconKey)
        assertEquals("orange-color", goal.displayColorGradient)
    }

    @Test fun anApiThatReturnsIconsSupportsThemWhateverItsVersion() {
        val json = oldApiGoal.replace("\"is_archived\":false", "\"is_archived\":false,\"icon_key\":\"goal\",\"color_gradient\":\"pink-color\"")
        assertTrue(overview(json, apiVersion = null).supportsAppearance)
    }

    @Test fun aNewEnoughApiSupportsAppearanceEvenWithNoGoals() {
        val empty = """{"goals":[],"unallocated_funding":{"total_amount":0,"accounts":[]}}"""
        assertTrue(overview(empty, apiVersion = "99.0.0").supportsAppearance)
        assertFalse(overview(empty, apiVersion = null).supportsAppearance)
    }

    private fun input(iconKey: String? = null, colorGradient: String? = null) = GoalInput(
        name = "Car",
        description = "",
        priority = 5,
        amount = BigDecimal("4500"),
        dueDate = null,
        isArchived = true,
        fundingAccounts = listOf(GoalFundingInput(7, GoalFundingType.ABSOLUTE, BigDecimal("800"))),
        iconKey = iconKey,
        colorGradient = colorGradient,
    )

    @Suppress("UNCHECKED_CAST")
    private fun body(input: GoalInput, includeArchived: Boolean): Map<String, Any?> {
        val json = moshi.adapter(GoalRequestDto::class.java).toJson(input.toRequest(includeArchived))
        return moshi.adapter(Any::class.java).fromJson(json) as Map<String, Any?>
    }

    @Test fun theRequestLeavesOutIconAndColourWhenNotSet() {
        val json = body(input(), includeArchived = true)
        assertFalse(json.containsKey("icon_key"))
        assertFalse(json.containsKey("color_gradient"))
        assertFalse(json.containsKey("due_date"))
        assertEquals(true, json["is_archived"])
        val funding = (json["funding_accounts"] as List<*>).single() as Map<*, *>
        assertEquals("absolute", funding["funding_type"])
        assertEquals(800.0, funding["funding_amount"])
    }

    @Test fun theRequestSendsAChosenIconAndColour() {
        val json = body(input(iconKey = "car", colorGradient = "teal-color"), includeArchived = false)
        assertEquals("car", json["icon_key"])
        assertEquals("teal-color", json["color_gradient"])
        assertFalse(json.containsKey("is_archived"))
    }
}
