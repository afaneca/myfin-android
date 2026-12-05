package com.afaneca.myfin.domain.repository

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError

interface OnboardingGateway {
    suspend fun hasCompletedOnboarding(): Boolean
    suspend fun checkInstance(url: String): Result<Unit, DomainError>
    suspend fun completeOnboarding(url: String): Result<Unit, DomainError>
}
