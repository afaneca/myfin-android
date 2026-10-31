package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.repository.AuthenticationGateway
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSessionInvalidationUseCase @Inject constructor(
    private val authenticationGateway: AuthenticationGateway,
) {
    operator fun invoke(): Flow<Long> = authenticationGateway.observeSessionInvalidation()
}
