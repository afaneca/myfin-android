package com.afaneca.myfin.domain.model

data class Category(
    val categoryId: Int,
    val name: String?,
    val description: String?,
    val excludeFromBudgets: Boolean,
    val isActive: Boolean,
    val colorGradient: String? = null,
    val iconKey: String? = null,
    val status: String? = null,
    val type: String? = null,
)
