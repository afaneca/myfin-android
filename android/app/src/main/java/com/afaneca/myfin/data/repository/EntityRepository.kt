package com.afaneca.myfin.data.repository

import com.afaneca.myfin.data.model.toDomain
import com.afaneca.myfin.data.source.NetworkDataSource
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Entity
import com.afaneca.myfin.domain.repository.EntityGateway
import javax.inject.Inject

class EntityRepository @Inject constructor(
    private val networkDataSource: NetworkDataSource,
) : EntityGateway {
    override suspend fun getEntities(): Result<List<Entity>, DomainError> =
        when (val result = networkDataSource.getEntities()) {
            is Result.Error -> result
            is Result.Success -> Result.Success(result.data.map { it.toDomain() })
        }

    override suspend fun createEntity(name: String): Result<Unit, DomainError> =
        networkDataSource.createEntity(name)

    override suspend fun updateEntity(entityId: Int, name: String): Result<Unit, DomainError> =
        networkDataSource.updateEntity(entityId, name)

    override suspend fun deleteEntity(entityId: Int): Result<Unit, DomainError> =
        networkDataSource.deleteEntity(entityId)
}
