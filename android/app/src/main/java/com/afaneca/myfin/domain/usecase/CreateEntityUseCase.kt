package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.EntityGateway
import javax.inject.Inject

class CreateEntityUseCase @Inject constructor(
    private val entityGateway: EntityGateway,
) : BaseUseCase<CreateEntityUseCase.Params, Unit, DomainError> {
    override suspend fun invoke(params: Params): Result<Unit, DomainError> =
        entityGateway.createEntity(params.name)

    data class Params(val name: String)
}
