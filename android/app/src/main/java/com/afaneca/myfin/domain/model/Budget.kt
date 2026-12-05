package com.afaneca.myfin.domain.model

import java.math.BigDecimal

data class Budget(
    val id: Int,
    val month: Int,
    val year: Int,
    val observations: String?,
    val isOpen: Boolean,
    val balance: BigDecimal,
    val income: BigDecimal,
    val expenses: BigDecimal,
    val savingsRatePercentage: BigDecimal?,
)
