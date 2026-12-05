package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.EntityGateway
import javax.inject.Inject

class DeleteEntityUseCase @Inject constructor(
    private val entityGateway: EntityGateway,
) : BaseUseCase<DeleteEntityUseCase.Params, Unit, DomainError> {
    override suspend fun invoke(params: Params): Result<Unit, DomainError> =
        entityGateway.deleteEntity(params.entityId)

    data class Params(val entityId: Int)
}
