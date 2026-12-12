package com.afaneca.myfin.data.model

import com.afaneca.myfin.domain.model.BudgetCategory
import com.afaneca.myfin.domain.model.BudgetDetails
import com.afaneca.myfin.domain.model.BudgetItem
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.math.BigDecimal

@JsonClass(generateAdapter = true)
data class BudgetDetailsDto(
    @Json(name = "month") val month: Int,
    @Json(name = "year") val year: Int,
    @Json(name = "observations") val observations: String?,
    @Json(name = "is_open") val isOpen: Boolean?,
    @Json(name = "initial_balance") val initialBalance: Double?,
    @Json(name = "debit_essential_trx_total") val essentialExpenses: Double?,
    @Json(name = "transaction_count") val transactionCount: Int? = null,
    @Json(name = "categories") val categories: List<BudgetCategoryDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class BudgetCategoryDto(
    @Json(name = "category_id") val categoryId: Int?,
    @Json(name = "name") val name: String?,
    @Json(name = "description") val description: String?,
    @Json(name = "color_gradient") val colorGradient: String?,
    @Json(name = "icon_key") val iconKey: String? = null,
    @Json(name = "exclude_from_budgets") val excludeFromBudgets: Int?,
    @Json(name = "planned_amount_credit") val plannedIncome: Double?,
    @Json(name = "planned_amount_debit") val plannedExpenses: Double?,
    @Json(name = "current_amount_credit") val currentIncome: Double?,
    @Json(name = "current_amount_debit") val currentExpenses: Double?,
    @Json(name = "expense_items") val expenseItems: List<BudgetItemDto>? = null,
    @Json(name = "income_items") val incomeItems: List<BudgetItemDto>? = null,
)

@JsonClass(generateAdapter = true)
data class BudgetItemDto(
    @Json(name = "label") val label: String?,
    @Json(name = "amount") val amount: Double?,
    @Json(name = "sort_order") val sortOrder: Int? = null,
)

fun BudgetDetailsDto.toDomain(): BudgetDetails = BudgetDetails(
    month = month,
    year = year,
    observations = observations,
    isOpen = isOpen == true,
    initialBalance = initialBalance.toBigDecimalOrZero(),
    essentialExpenses = essentialExpenses.toBigDecimalOrZero(),
    transactionCount = transactionCount,
    categories = categories.map { it.toDomain() },
)

private fun BudgetCategoryDto.toDomain(): BudgetCategory = BudgetCategory(
    id = categoryId ?: 0,
    name = name.orEmpty(),
    description = description,
    colorGradient = colorGradient,
    iconKey = iconKey,
    isExcludedFromBudgets = excludeFromBudgets == 1,
    plannedIncome = plannedIncome.toBigDecimalOrZero(),
    plannedExpenses = plannedExpenses.toBigDecimalOrZero(),
    currentIncome = currentIncome.toBigDecimalOrZero(),
    currentExpenses = currentExpenses.toBigDecimalOrZero(),
    expenseItems = expenseItems.toDomainItems(),
    incomeItems = incomeItems.toDomainItems(),
    supportsItems = expenseItems != null || incomeItems != null,
)

private fun List<BudgetItemDto>?.toDomainItems(): List<BudgetItem> = orEmpty()
    .sortedBy { it.sortOrder ?: 0 }
    .map { BudgetItem(label = it.label.orEmpty(), amount = it.amount.toBigDecimalOrZero()) }

private fun Double?.toBigDecimalOrZero(): BigDecimal =
    this?.let(BigDecimal::valueOf) ?: BigDecimal.ZERO
