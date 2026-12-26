package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.common.map
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.MonthBudgetCategory
import com.afaneca.myfin.domain.model.MonthBudgetSummary
import com.afaneca.myfin.domain.repository.BudgetGateway
import com.afaneca.myfin.domain.repository.StatsGateway
import java.util.Calendar
import java.util.GregorianCalendar
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class GetMonthBudgetSummaryUseCase @Inject constructor(
    private val statsGateway: StatsGateway,
    private val budgetGateway: BudgetGateway,
) : BaseUseCase<GetMonthBudgetSummaryUseCase.Params, MonthBudgetSummary, DomainError> {
    /** [month] is 1-based. */
    data class Params(val day: Int, val month: Int, val year: Int)

    override suspend operator fun invoke(
        params: Params,
    ): Result<MonthBudgetSummary, DomainError> = coroutineScope {
        val distribution = async { statsGateway.getMonthlyDistribution(params.month, params.year) }
        val budgetId = async { findBudgetId(params.month, params.year) }

        distribution.await().map { categories ->
            val budgeted = categories.filterNot { it.isExcludedFromBudgets }
            MonthBudgetSummary(
                month = params.month,
                year = params.year,
                daysLeft = daysInMonth(params.month, params.year) - params.day,
                planned = budgeted.sumOf { it.plannedExpense },
                spent = budgeted.sumOf { it.expense },
                budgetId = budgetId.await(),
                categories = budgeted.map {
                    MonthBudgetCategory(
                        id = it.id,
                        name = it.name,
                        colorGradient = it.colorGradient,
                        iconKey = it.iconKey,
                        planned = it.plannedExpense,
                        spent = it.expense,
                    )
                },
            )
        }
    }

    /** The totals are still useful without the id, so a failed lookup only yields null. */
    private suspend fun findBudgetId(month: Int, year: Int): Int? =
        when (
            val result = budgetGateway.getBudgetsListByPage(
                page = 0,
                pageSize = MONTHS_IN_YEAR,
                query = year.toString(),
            )
        ) {
            is Result.Success -> result.data.results
                .firstOrNull { it.month == month && it.year == year }
                ?.id
            is Result.Error -> null
        }

    private fun daysInMonth(month: Int, year: Int): Int =
        GregorianCalendar(year, month - 1, 1).getActualMaximum(Calendar.DAY_OF_MONTH)

    private companion object {
        const val MONTHS_IN_YEAR = 12
    }
}
