package com.afaneca.myfin.data.model

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountListItemDtoTest {
    @Test
    fun decodesPageWithFilteredCountAndBalance() {
        val json = """{"count":21,"results":[{"account_id":7,"balance":"-12.34","type":"CREAC"}]}"""
        val page = requireNotNull(Moshi.Builder().build().adapter(AccountPageDto::class.java).fromJson(json))
        assertEquals(21, page.count)
        assertEquals("-12.34", page.results.single().toDomain().balance.toPlainString())
    }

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
