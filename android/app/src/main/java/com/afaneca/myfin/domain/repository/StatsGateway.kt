package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.StatsDashboardData
import com.afaneca.myfin.domain.model.StatsDimension
import com.afaneca.myfin.domain.model.StatsEvolutionPoint

interface StatsGateway {
    suspend fun getDashboardStats(
        month: Int,
        year: Int,
        limit: Int,
    ): Result<StatsDashboardData, DomainError>

    suspend fun getEvolution(
        dimension: StatsDimension,
        id: Int,
    ): Result<List<StatsEvolutionPoint>, DomainError>
}
