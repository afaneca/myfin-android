package com.afaneca.myfin.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CreateBudgetResponseDto(
    @Json(name = "budget_id") val budgetId: Int,
)
