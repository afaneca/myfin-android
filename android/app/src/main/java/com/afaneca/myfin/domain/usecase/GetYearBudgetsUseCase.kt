package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.repository.BudgetGateway
import javax.inject.Inject

/**
 * Every budget of one year, from the budgets list. The list searches the year as text, so it can also return budgets
 * of other years whose description mentions it: those are left out.
 */
class GetYearBudgetsUseCase @Inject constructor(
    private val budgetGateway: BudgetGateway,
) : BaseUseCase<Int, List<Budget>, GetYearBudgetsUseCase.FeatureError> {

    override suspend operator fun invoke(params: Int): Result<List<Budget>, FeatureError> {
        val year = params
        val budgets = mutableListOf<Budget>()
        var page = 0
        while (true) {
            val result = budgetGateway.getBudgetsListByPage(page = page, pageSize = PAGE_SIZE, query = year.toString())
            val data = (result as? Result.Success)?.data ?: return Result.Error(FeatureError.GenericError)
            budgets += data.results.filter { it.year == year }
            // The list comes newest first, so an older year means there is nothing more to find.
            val isPastTheYear = data.results.any { it.year < year }
            if (isPastTheYear || data.results.size < PAGE_SIZE || (page + 1) * PAGE_SIZE >= data.filteredCount) {
                return Result.Success(budgets)
            }
            page++
        }
    }

    sealed interface FeatureError {
        data object GenericError : FeatureError
    }

    private companion object {
        const val PAGE_SIZE = 50
    }
}
