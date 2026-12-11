package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.model.MonthByMonthStatsDto
import com.afaneca.myfin.data.model.MonthlyCategoryStatsDto
import com.afaneca.myfin.data.model.StatsEvolutionPointDto
import com.afaneca.myfin.data.model.StatsProjectionBudgetDto
import com.afaneca.myfin.data.model.YearlyCategoryDto
import com.afaneca.myfin.data.model.YearlyEntityDto
import com.afaneca.myfin.data.model.YearlyTagDto
import com.afaneca.myfin.data.model.toDomain
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.common.map
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.StatsBalancePoint
import com.afaneca.myfin.domain.model.StatsCounters
import com.afaneca.myfin.domain.model.StatsDashboardData
import com.afaneca.myfin.domain.model.StatsDimension
import com.afaneca.myfin.domain.model.StatsEvolutionPoint
import com.afaneca.myfin.domain.model.StatsMonthlyCategory
import com.afaneca.myfin.domain.model.StatsProjection
import com.afaneca.myfin.domain.model.StatsYearlyDistribution
import com.afaneca.myfin.domain.model.StatsYearlyItem
import com.afaneca.myfin.domain.repository.StatsGateway
import java.math.BigDecimal
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

class StatsRepository @Inject constructor(
    private val networkDataSource: NetworkDataSource,
) : StatsGateway {
    override suspend fun getDashboardStats(
        month: Int,
        year: Int,
        limit: Int,
    ): Result<StatsDashboardData, DomainError> = coroutineScope {
        val projections = async { networkDataSource.getMonthlyPatrimonyProjections() }
        val balanceEvolution = async { networkDataSource.getMonthByMonthStats(limit) }
        val counters = async { networkDataSource.getStatsCounters() }
        val yearlyDistribution = async {
            networkDataSource.getYearlyIncomeExpenseDistribution(year)
        }
        val monthlyDistribution = async {
            networkDataSource.getMonthlyExpensesIncomeDistribution(month, year)
        }

        val projectionsResult = projections.await()
        val balanceResult = balanceEvolution.await()
        val countersResult = counters.await()
        val yearlyResult = yearlyDistribution.await()
        val monthlyResult = monthlyDistribution.await()
        val errorResult = when {
            projectionsResult is Result.Error -> projectionsResult
            balanceResult is Result.Error -> balanceResult
            countersResult is Result.Error -> countersResult
            yearlyResult is Result.Error -> yearlyResult
            monthlyResult is Result.Error -> monthlyResult
            else -> null
        }
        if (errorResult != null) {
            return@coroutineScope Result.Error(errorResult.error, errorResult.exception)
        }

        Result.Success(
            StatsDashboardData(
                projections = (projectionsResult as Result.Success).data.budgets.map { it.toDomain() },
                balanceEvolution = (balanceResult as Result.Success).data
                    .map(MonthByMonthStatsDto::toDomain)
                    .sortedWith(compareBy(StatsBalancePoint::year, StatsBalancePoint::month)),
                counters = (countersResult as Result.Success).data.let {
                    StatsCounters(
                        transactions = it.transactionCount ?: 0,
                        entities = it.entityCount ?: 0,
                        categories = it.categoryCount ?: 0,
                        accounts = it.accountCount ?: 0,
                        budgets = it.budgetCount ?: 0,
                        rules = it.ruleCount ?: 0,
                        tags = it.tagCount ?: 0,
                        goals = it.goalCount ?: 0,
                    )
                },
                yearlyDistribution = (yearlyResult as Result.Success).data.let {
                    StatsYearlyDistribution(
                        firstTransactionYear = it.firstTransactionYear,
                        categories = it.categories.map(YearlyCategoryDto::toDomain),
                        entities = it.entities.map(YearlyEntityDto::toDomain),
                        tags = it.tags.map(YearlyTagDto::toDomain),
                    )
                },
                monthlyDistribution = (monthlyResult as Result.Success).data.categories
                    .map(MonthlyCategoryStatsDto::toDomain),
                year = year,
            ),
        )
    }

    override suspend fun getMonthlyDistribution(
        month: Int,
        year: Int,
    ): Result<List<StatsMonthlyCategory>, DomainError> =
        networkDataSource.getMonthlyExpensesIncomeDistribution(month, year).map { response ->
            response.categories.map(MonthlyCategoryStatsDto::toDomain)
        }

    override suspend fun getEvolution(
        dimension: StatsDimension,
        id: Int,
    ): Result<List<StatsEvolutionPoint>, DomainError> {
        val result = when (dimension) {
            StatsDimension.CATEGORY -> networkDataSource.getCategoryExpensesEvolution(id)
            StatsDimension.ENTITY -> networkDataSource.getEntityExpensesEvolution(id)
            StatsDimension.TAG -> networkDataSource.getTagExpensesEvolution(id)
        }
        return result.map { points ->
            points.map(StatsEvolutionPointDto::toDomain)
                .sortedWith(compareBy(StatsEvolutionPoint::year, StatsEvolutionPoint::month))
        }
    }
}

private fun StatsProjectionBudgetDto.toDomain() = StatsProjection(
    month = month ?: 0,
    year = year ?: 0,
    plannedFinalBalance = plannedFinalBalance.toBigDecimalOrZero(),
)

private fun MonthByMonthStatsDto.toDomain() = StatsBalancePoint(
    month = month ?: 0,
    year = year ?: 0,
    balance = balance.toBigDecimalOrZero(),
)

private fun YearlyCategoryDto.toDomain() = StatsYearlyItem(
    id = id ?: 0,
    name = name.orEmpty(),
    income = income.toBigDecimalOrZero(),
    expense = expense.toBigDecimalOrZero(),
)

private fun YearlyEntityDto.toDomain() = StatsYearlyItem(
    id = id ?: 0,
    name = name.orEmpty(),
    income = income.toBigDecimalOrZero(),
    expense = expense.toBigDecimalOrZero(),
)

private fun YearlyTagDto.toDomain() = StatsYearlyItem(
    id = id ?: 0,
    name = name.orEmpty(),
    income = income.toBigDecimalOrZero(),
    expense = expense.toBigDecimalOrZero(),
)

private fun StatsEvolutionPointDto.toDomain() = StatsEvolutionPoint(
    month = month ?: 0,
    year = year ?: 0,
    value = value.toBigDecimalOrZero(),
)

private fun Double?.toBigDecimalOrZero(): BigDecimal =
    BigDecimal.valueOf(this ?: 0.0)
