package com.afaneca.myfin.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BudgetUpdateRequestDto(
    @Json(name = "budget_id") val budgetId: Int,
    @Json(name = "month") val month: Int,
    @Json(name = "year") val year: Int,
    @Json(name = "observations") val observations: String,
    @Json(name = "cat_values_arr") val categoryValues: String,
)
