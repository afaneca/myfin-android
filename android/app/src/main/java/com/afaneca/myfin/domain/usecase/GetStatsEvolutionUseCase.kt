package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.StatsDimension
import com.afaneca.myfin.domain.model.StatsEvolutionPoint
import com.afaneca.myfin.domain.repository.StatsGateway
import javax.inject.Inject

class GetStatsEvolutionUseCase @Inject constructor(
    private val statsGateway: StatsGateway,
) {
    suspend operator fun invoke(
        dimension: StatsDimension,
        id: Int,
    ): Result<List<StatsEvolutionPoint>, DomainError> = statsGateway.getEvolution(dimension, id)
}
