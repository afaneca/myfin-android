package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.Entity

interface EntityGateway {
    suspend fun getEntities(): Result<List<Entity>, DomainError>

    suspend fun createEntity(name: String): Result<Unit, DomainError>

    suspend fun updateEntity(entityId: Int, name: String): Result<Unit, DomainError>

    suspend fun deleteEntity(entityId: Int): Result<Unit, DomainError>
}
