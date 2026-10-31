package com.afaneca.myfin.testing

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.OnboardingGateway

class FakeOnboarding(var completed: Boolean = false) : OnboardingGateway {
    val checked = mutableListOf<String>()
    val saved = mutableListOf<String>()
    var response: Result<Unit, DomainError> = Result.Success(Unit)
    var saveResponse: Result<Unit, DomainError> = Result.Success(Unit)
    var beforeCheck: suspend () -> Unit = {}
    override suspend fun hasCompletedOnboarding() = completed
    override suspend fun checkInstance(url: String): Result<Unit, DomainError> {
        checked += url
        beforeCheck()
        return response
    }
    override suspend fun completeOnboarding(url: String): Result<Unit, DomainError> {
        if (saveResponse is Result.Success) { saved += url; completed = true }
        return saveResponse
    }
}
