package com.afaneca.myfin.testing

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.repository.AnnualPlanGateway

/** Annual planning off by default, as on a server without the feature turned on. */
class FakeAnnualPlanGateway : AnnualPlanGateway {
    var summary: (Int) -> Result<BudgetYearSummary, DomainError> = { Result.Error(DomainError.Unknown) }
    var overview: (Int) -> Result<AnnualPlanOverview, DomainError> = { Result.Success(AnnualPlanOverview(it, false)) }
    var config: (Int) -> Result<AnnualPlanConfig, DomainError> = {
        Result.Success(AnnualPlanConfig(it, 1, false, null, emptyList(), emptyList()))
    }
    var saveResult: (AnnualPlanConfig) -> Result<AnnualPlanConfig, DomainError> = { Result.Success(it) }
    var planningEnabled: Boolean? = null
    var setEnabledResult: (Boolean) -> Result<Boolean, DomainError> = { Result.Success(it) }
    var favorites: Set<Int> = emptySet()
    val savedConfigs = mutableListOf<AnnualPlanConfig>()
    val summaryRequests = mutableListOf<Int>()

    override suspend fun getBudgetYearSummary(year: Int) = summary(year).also { summaryRequests += year }
    override suspend fun getAnnualPlanOverview(year: Int) = overview(year)
    override suspend fun getAnnualPlanConfig(year: Int) = config(year)
    override suspend fun saveAnnualPlanConfig(config: AnnualPlanConfig): Result<AnnualPlanConfig, DomainError> {
        savedConfigs += config
        return saveResult(config)
    }
    override fun getAnnualPlanningEnabled(): Boolean? = planningEnabled
    override suspend fun setAnnualPlanningEnabled(enabled: Boolean) = setEnabledResult(enabled).also {
        if (it is Result.Success) planningEnabled = it.data
    }
    override suspend fun getFavoriteCategoryIds(): Set<Int> = favorites
    override suspend fun setFavoriteCategoryIds(categoryIds: Set<Int>) { favorites = categoryIds }
}
