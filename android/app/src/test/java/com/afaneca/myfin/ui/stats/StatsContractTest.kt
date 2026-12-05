package com.afaneca.myfin.ui.stats

import com.afaneca.myfin.domain.model.StatsCounters
import com.afaneca.myfin.domain.model.StatsDashboardData
import com.afaneca.myfin.domain.model.StatsDimension
import com.afaneca.myfin.domain.model.StatsYearlyDistribution
import com.afaneca.myfin.domain.model.StatsYearlyItem
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsContractTest {
    @Test
    fun selectedItemsUseTheChosenDimensionAndSortBySpending() {
        val dashboard = StatsDashboardData(
            projections = emptyList(),
            balanceEvolution = emptyList(),
            counters = StatsCounters(0, 0, 0, 0, 0, 0, 0, 0),
            yearlyDistribution = StatsYearlyDistribution(
                firstTransactionYear = 2024,
                categories = listOf(item(1, "Small", "10"), item(2, "Largest", "80")),
                entities = listOf(item(3, "Shop", "25")),
                tags = listOf(item(4, "Essential", "5")),
            ),
            monthlyDistribution = emptyList(),
            year = 2026,
        )

        val state = StatsContract.MainState(
            dashboard = dashboard,
            selectedDimension = StatsDimension.CATEGORY,
        )

        assertEquals(listOf("Largest", "Small"), state.selectedItems.map { it.name })
    }

    private fun item(id: Int, name: String, expense: String) = StatsYearlyItem(
        id = id,
        name = name,
        income = BigDecimal.ZERO,
        expense = expense.toBigDecimal(),
    )
}
