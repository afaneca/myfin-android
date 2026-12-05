package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.EntityGateway
import javax.inject.Inject

class UpdateEntityUseCase @Inject constructor(
    private val entityGateway: EntityGateway,
) : BaseUseCase<UpdateEntityUseCase.Params, Unit, DomainError> {
    override suspend fun invoke(params: Params): Result<Unit, DomainError> =
        entityGateway.updateEntity(params.entityId, params.name)

    data class Params(
        val entityId: Int,
        val name: String,
    )
}
