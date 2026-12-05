package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.model.Budget
import com.afaneca.myfin.domain.model.FilteredResultsByPage
import com.afaneca.myfin.domain.repository.BudgetGateway
import javax.inject.Inject

class GetBudgetListByPageUseCase @Inject constructor(
    private val budgetGateway: BudgetGateway,
) : BaseUseCase<GetBudgetListByPageUseCase.Params, FilteredResultsByPage<Budget>, GetBudgetListByPageUseCase.FeatureError> {
    data class Params(
        val page: Int,
        val pageSize: Int,
        val query: String? = null,
    )

    override suspend operator fun invoke(params: Params): Result<FilteredResultsByPage<Budget>, FeatureError> {
        return when (val result = budgetGateway.getBudgetsListByPage(
            page = params.page,
            pageSize = params.pageSize,
            query = params.query,
        )) {
            is Result.Success -> Result.Success(result.data)
            is Result.Error -> Result.Error(FeatureError.GenericError)
        }
    }

    sealed interface FeatureError {
        data object GenericError : FeatureError
    }
}
