package com.afaneca.myfin.data.model

import com.afaneca.myfin.domain.model.StatsMonthlyCategory
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.math.BigDecimal

@JsonClass(generateAdapter = true)
data class MonthlyPatrimonyProjectionsDto(
    @Json(name = "budgets") val budgets: List<StatsProjectionBudgetDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class StatsProjectionBudgetDto(
    @Json(name = "month") val month: Int?,
    @Json(name = "year") val year: Int?,
    @Json(name = "planned_balance") val plannedBalance: Double?,
    @Json(name = "planned_initial_balance") val plannedInitialBalance: Double?,
    @Json(name = "planned_final_balance") val plannedFinalBalance: Double?,
)

@JsonClass(generateAdapter = true)
data class StatsCountersDto(
    @Json(name = "nr_of_trx") val transactionCount: Int?,
    @Json(name = "nr_of_entities") val entityCount: Int?,
    @Json(name = "nr_of_categories") val categoryCount: Int?,
    @Json(name = "nr_of_accounts") val accountCount: Int?,
    @Json(name = "nr_of_budgets") val budgetCount: Int?,
    @Json(name = "nr_of_rules") val ruleCount: Int?,
    @Json(name = "nr_of_tags") val tagCount: Int?,
    @Json(name = "nr_of_goals") val goalCount: Int?,
)

@JsonClass(generateAdapter = true)
data class StatsEvolutionPointDto(
    @Json(name = "value") val value: Double?,
    @Json(name = "month") val month: Int?,
    @Json(name = "year") val year: Int?,
)

@JsonClass(generateAdapter = true)
data class YearlyIncomeExpenseDistributionDto(
    @Json(name = "year_of_first_trx") val firstTransactionYear: Int?,
    @Json(name = "categories") val categories: List<YearlyCategoryDto> = emptyList(),
    @Json(name = "entities") val entities: List<YearlyEntityDto> = emptyList(),
    @Json(name = "tags") val tags: List<YearlyTagDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class YearlyCategoryDto(
    @Json(name = "category_id") val id: Int?,
    @Json(name = "name") val name: String?,
    @Json(name = "type") val type: String?,
    @Json(name = "category_yearly_income") val income: Double?,
    @Json(name = "category_yearly_expense") val expense: Double?,
)

@JsonClass(generateAdapter = true)
data class YearlyEntityDto(
    @Json(name = "entity_id") val id: Int?,
    @Json(name = "name") val name: String?,
    @Json(name = "entity_yearly_income") val income: Double?,
    @Json(name = "entity_yearly_expense") val expense: Double?,
)

@JsonClass(generateAdapter = true)
data class YearlyTagDto(
    @Json(name = "tag_id") val id: Int?,
    @Json(name = "name") val name: String?,
    @Json(name = "description") val description: String?,
    @Json(name = "tag_yearly_income") val income: Double?,
    @Json(name = "tag_yearly_expense") val expense: Double?,
)

@JsonClass(generateAdapter = true)
data class MonthByMonthStatsDto(
    @Json(name = "month") val month: Int?,
    @Json(name = "year") val year: Int?,
    @Json(name = "balance_value") val balance: Double?,
)

@JsonClass(generateAdapter = true)
data class MonthlyExpensesIncomeDistributionDto(
    @Json(name = "categories") val categories: List<MonthlyCategoryStatsDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class MonthlyCategoryStatsDto(
    @Json(name = "category_id") val id: Int?,
    @Json(name = "name") val name: String?,
    @Json(name = "color_gradient") val colorGradient: String?,
    @Json(name = "icon_key") val iconKey: String?,
    @Json(name = "current_amount_credit") val income: Double?,
    @Json(name = "current_amount_debit") val expense: Double?,
    @Json(name = "planned_amount_debit") val plannedExpense: Double? = null,
    @Json(name = "exclude_from_budgets") val excludeFromBudgets: Int? = null,
)

fun MonthlyCategoryStatsDto.toDomain() = StatsMonthlyCategory(
    id = id ?: 0,
    name = name.orEmpty(),
    colorGradient = colorGradient,
    iconKey = iconKey,
    income = income.toBigDecimalOrZero(),
    expense = expense.toBigDecimalOrZero(),
    plannedExpense = plannedExpense.toBigDecimalOrZero(),
    isExcludedFromBudgets = excludeFromBudgets == 1,
)

private fun Double?.toBigDecimalOrZero(): BigDecimal =
    BigDecimal.valueOf(this ?: 0.0)
