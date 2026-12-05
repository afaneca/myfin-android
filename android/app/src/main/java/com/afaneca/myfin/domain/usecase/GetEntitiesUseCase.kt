package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Entity
import com.afaneca.myfin.domain.repository.EntityGateway
import javax.inject.Inject

class GetEntitiesUseCase @Inject constructor(
    private val entityGateway: EntityGateway,
) : BaseUseCase<Unit, List<Entity>, DomainError> {
    override suspend fun invoke(params: Unit): Result<List<Entity>, DomainError> =
        entityGateway.getEntities()
}
