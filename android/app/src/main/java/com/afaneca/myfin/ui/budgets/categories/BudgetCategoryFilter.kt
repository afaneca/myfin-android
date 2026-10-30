package com.afaneca.myfin.ui.budgets.categories

import kotlinx.serialization.Serializable

@Serializable
enum class BudgetCategoryFilter {
    ALL,
    OVER_BUDGET,
    UNDER_BUDGET,
}
