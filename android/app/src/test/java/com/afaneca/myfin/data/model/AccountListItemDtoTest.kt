package com.afaneca.myfin.data.model

import com.squareup.moshi.Moshi
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountListItemDtoTest {
    @Test
    fun decodesNumericBudgetExclusionFlag() {
        val json = """{"account_id":729,"name":"HQ Mutual","type":"CREAC","status":"Ativa","exclude_from_budgets":1,"balance":"-299465.4"}"""
        val dto = Moshi.Builder()
            .build()
            .adapter(AccountListItemDto::class.java)
            .fromJson(json)

        assertTrue(dto?.toDomain()?.isToExcludeFromBudgets == true)
    }
}
