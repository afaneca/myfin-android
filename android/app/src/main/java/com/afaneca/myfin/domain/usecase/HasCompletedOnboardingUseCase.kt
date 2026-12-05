package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.repository.OnboardingGateway
import javax.inject.Inject

class HasCompletedOnboardingUseCase @Inject constructor(private val gateway: OnboardingGateway) {
    suspend operator fun invoke(): Boolean = gateway.hasCompletedOnboarding()
}
