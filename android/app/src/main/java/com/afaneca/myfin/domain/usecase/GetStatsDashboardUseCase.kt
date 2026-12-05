package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.StatsDashboardData
import com.afaneca.myfin.domain.repository.StatsGateway
import javax.inject.Inject

class GetStatsDashboardUseCase @Inject constructor(
    private val statsGateway: StatsGateway,
) {
    data class Params(val month: Int, val year: Int, val limit: Int)

    suspend operator fun invoke(params: Params): Result<StatsDashboardData, DomainError> =
        statsGateway.getDashboardStats(params.month, params.year, params.limit)
}
