package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.repository.BiometricGateway
import javax.inject.Inject

class PrepareBiometricSetupUseCase @Inject constructor(private val gateway: BiometricGateway) {
    operator fun invoke(username: String, password: String, sessionVersion: Long): Boolean =
        gateway.prepareSetup(username, password, sessionVersion)
}
