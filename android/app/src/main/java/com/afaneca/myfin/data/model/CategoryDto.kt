package com.afaneca.myfin.data.model

import com.afaneca.myfin.domain.model.Category
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CategoryDto(
    @Json(name = "category_id") val categoryId: Int?,
    @Json(name = "name") val name: String?,
    @Json(name = "description") val description: String?,
    @Json(name = "exclude_from_budgets") val excludeFromBudgets: Int?,
    @Json(name = "is_active") val isActive: Int?,
    @Json(name = "color_gradient") val colorGradient: String? = null,
    @Json(name = "icon_key") val iconKey: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "type") val type: String? = null,
)

fun CategoryDto.toDomain(): Category {
    val activeStatus = status ?: if (isActive == 0) "Inativa" else "Ativa"
    return Category(
        categoryId = categoryId ?: 0,
        name = name,
        description = description,
        excludeFromBudgets = excludeFromBudgets == 1,
        isActive = status?.equals("Ativa", ignoreCase = true) ?: (isActive != 0),
        colorGradient = colorGradient,
        iconKey = iconKey,
        status = activeStatus,
        type = type,
    )
}

