package com.afaneca.myfin.data.model

import com.squareup.moshi.Moshi
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserAccountDtoTest {
    @Test
    fun decodesBooleanBudgetExclusionFlag() {
        val json = """{"account_id":729,"name":"HQ Mutual","type":"CREAC","status":"Ativa","exclude_from_budgets":true,"balance":"-299465.4"}"""
        val dto = Moshi.Builder()
            .build()
            .adapter(UserAccountDto::class.java)
            .fromJson(json)

        assertTrue(dto?.toDomain()?.isToExcludeFromBudgets == true)
    }

    @Test
    fun decodesFalseBooleanBudgetExclusionFlag() {
        val json = """{"account_id":725,"name":"BBank - Current","type":"CHEAC","status":"Ativa","exclude_from_budgets":false,"balance":"8261.76"}"""
        val dto = Moshi.Builder()
            .build()
            .adapter(UserAccountDto::class.java)
            .fromJson(json)

        assertFalse(dto?.toDomain()?.isToExcludeFromBudgets == true)
    }
}

