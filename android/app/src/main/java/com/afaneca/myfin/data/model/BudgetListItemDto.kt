package com.afaneca.myfin.data.model

import com.afaneca.myfin.domain.model.Budget
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.math.BigDecimal

@JsonClass(generateAdapter = true)
data class BudgetListItemDto(
    @Json(name = "budget_id") val budgetId: Int,
    @Json(name = "month") val month: Int,
    @Json(name = "year") val year: Int,
    @Json(name = "observations") val observations: String?,
    @Json(name = "is_open") val isOpen: Int?,
    @Json(name = "balance_value") val balanceValue: Double?,
    @Json(name = "credit_amount") val creditAmount: Double?,
    @Json(name = "debit_amount") val debitAmount: Double?,
    @Json(name = "savings_rate_percentage") val savingsRatePercentage: Double?,
)

fun BudgetListItemDto.toDomain(): Budget = Budget(
    id = budgetId,
    month = month,
    year = year,
    observations = observations,
    isOpen = isOpen == 1,
    balance = balanceValue.toBigDecimalOrZero(),
    income = creditAmount.toBigDecimalOrZero(),
    expenses = debitAmount.toBigDecimalOrZero(),
    savingsRatePercentage = savingsRatePercentage?.toBigDecimal(),
)

private fun Double?.toBigDecimalOrZero(): BigDecimal =
    this?.toBigDecimal() ?: BigDecimal.ZERO
