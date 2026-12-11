package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.BudgetYearSummary

interface AnnualPlanGateway {
    suspend fun getBudgetYearSummary(year: Int): Result<BudgetYearSummary, DomainError>

    suspend fun getAnnualPlanOverview(year: Int): Result<AnnualPlanOverview, DomainError>

    suspend fun getAnnualPlanConfig(year: Int): Result<AnnualPlanConfig, DomainError>

    suspend fun saveAnnualPlanConfig(config: AnnualPlanConfig): Result<AnnualPlanConfig, DomainError>

    /** Whether the signed-in user has annual planning on; null when the instance does not support it. */
    fun getAnnualPlanningEnabled(): Boolean?

    suspend fun setAnnualPlanningEnabled(enabled: Boolean): Result<Boolean, DomainError>

    /** Favorite categories of the signed-in user on this device. */
    suspend fun getFavoriteCategoryIds(): Set<Int>

    suspend fun setFavoriteCategoryIds(categoryIds: Set<Int>)
}
