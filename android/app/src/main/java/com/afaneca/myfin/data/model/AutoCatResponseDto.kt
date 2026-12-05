package com.afaneca.myfin.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AutoCatResponseDto(
    @Json(name = "selectedCategoryID") val categoryId: Int?,
    @Json(name = "selectedEntityID") val entityId: Int?,
)

