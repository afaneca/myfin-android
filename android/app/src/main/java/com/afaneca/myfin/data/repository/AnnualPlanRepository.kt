package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.model.toDomain
import com.afaneca.myfin.data.model.toSaveRequest
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.data.source.PersistentDataSource
import com.afaneca.myfin.data.source.TransientDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.common.map
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.AnnualPlanConfig
import com.afaneca.myfin.domain.model.AnnualPlanOverview
import com.afaneca.myfin.domain.model.BudgetYearSummary
import com.afaneca.myfin.domain.repository.AnnualPlanGateway
import javax.inject.Inject

class AnnualPlanRepository @Inject constructor(
    private val networkDataSource: NetworkDataSource,
    private val transientDataSource: TransientDataSource,
    private val persistentDataSource: PersistentDataSource,
) : AnnualPlanGateway {
    override suspend fun getBudgetYearSummary(year: Int): Result<BudgetYearSummary, DomainError> =
        networkDataSource.getBudgetYearSummary(year).map { it.toDomain() }

    override suspend fun getAnnualPlanOverview(year: Int): Result<AnnualPlanOverview, DomainError> =
        networkDataSource.getAnnualPlanOverview(year).map { it.toDomain() }

    override suspend fun getAnnualPlanConfig(year: Int): Result<AnnualPlanConfig, DomainError> =
        networkDataSource.getAnnualPlanConfig(year).map { it.toDomain() }

    override suspend fun saveAnnualPlanConfig(config: AnnualPlanConfig): Result<AnnualPlanConfig, DomainError> =
        networkDataSource.saveAnnualPlanConfig(config.year, config.toSaveRequest()).map { it.toDomain() }

    override fun getAnnualPlanningEnabled(): Boolean? =
        transientDataSource.getSessionData()?.annualPlanningEnabled

    override suspend fun setAnnualPlanningEnabled(enabled: Boolean): Result<Boolean, DomainError> {
        val version = transientDataSource.sessionVersion
        return networkDataSource.setAnnualPlanning(enabled).map { response ->
            val saved = response.enabled ?: enabled
            transientDataSource.setAnnualPlanningEnabled(saved, version)
            saved
        }
    }

    override suspend fun getFavoriteCategoryIds(): Set<Int> =
        favoritesKey()?.let { persistentDataSource.getFavoriteCategoryIds(it) }.orEmpty()

    override suspend fun setFavoriteCategoryIds(categoryIds: Set<Int>) {
        favoritesKey()?.let { persistentDataSource.setFavoriteCategoryIds(it, categoryIds) }
    }

    private fun favoritesKey(): String? {
        val session = transientDataSource.getSessionData() ?: return null
        return "${session.baseApiUrl.orEmpty()}|${session.username}"
    }
}
