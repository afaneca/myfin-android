package com.afaneca.myfin.data.model

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionDtoTest {
    private val adapter = Moshi.Builder()
        .build()
        .adapter(TransactionDto::class.java)

    @Test
    fun decodesCategoryIconKeyAndMapsItToDomain() {
        val dto = adapter.fromJson(transactionJson(categoryIconKey = "groceries"))

        assertEquals("groceries", dto?.categoryIconKey)
        assertEquals("groceries", dto?.toDomain()?.categoryIconKey)
    }

    @Test
    fun treatsMissingCategoryIconKeyAsNull() {
        val dto = adapter.fromJson(transactionJson(categoryIconKey = null))

        assertNull(dto?.categoryIconKey)
        assertNull(dto?.toDomain()?.categoryIconKey)
    }

    @Test
    fun mapsNullDescriptionToEmptyText() {
        val json = transactionJson(categoryIconKey = null)
            .replace("\"description\": \"Market\"", "\"description\": null")

        val dto = requireNotNull(adapter.fromJson(json))

        assertNull(dto.description)
        assertEquals("", dto.toDomain().description)
    }

    private fun transactionJson(categoryIconKey: String?): String {
        val iconField = categoryIconKey?.let { "\"category_icon_key\":\"$it\",\n" } ?: ""
        return """
            {
              "account_from_name": null,
              "account_to_name": null,
              "accounts_account_from_id": null,
              "accounts_account_to_id": null,
              "amount": "12.50",
              "categories_category_id": "1",
              "category_name": "Groceries",
              $iconField
              "date_timestamp": 1,
              "description": "Market",
              "entity_id": null,
              "entity_name": null,
              "transaction_id": 1,
              "type": "E",
              "is_essential": 0
            }
        """.trimIndent()
    }
}
