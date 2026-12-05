package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.model.BiometricSetupCredentials
import com.afaneca.myfin.domain.repository.BiometricGateway
import javax.inject.Inject

class TakeBiometricSetupCredentialsUseCase @Inject constructor(private val gateway: BiometricGateway) {
    operator fun invoke(): BiometricSetupCredentials? = gateway.takeSetupCredentials()
}
