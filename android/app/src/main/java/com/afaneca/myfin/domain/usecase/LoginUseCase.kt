package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.model.LoginResult
import com.afaneca.myfin.domain.repository.AuthGateway
import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.repository.AccountGateway
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

class LoginUseCase @Inject constructor(
    private val authGateway: AuthGateway,
    private val accountGateway: AccountGateway,
) : BaseUseCase<LoginUseCase.LoginParams, LoginResult, LoginUseCase.FeatureError> {

    data class LoginParams(val username: String, val password: String, val expectedBaseApiUrl: String? = null)

    override suspend operator fun invoke(params: LoginParams): Result<LoginResult, FeatureError> {
        return when (val result = authGateway.login(params.username, params.password, params.expectedBaseApiUrl)) {
            is Result.Success -> {
                if (!accountGateway.refreshBalanceDigest(result.data.accounts, result.data.sessionVersion)) {
                    throw CancellationException("Session changed before login balance publication")
                }
                Result.Success(result.data)
            }

            is Result.Error -> {
                val loginError = when (result.error) {
                    DomainError.Unauthorized -> FeatureError.InvalidCredentials
                    DomainError.SecureConnection -> FeatureError.SecureConnection
                    else -> FeatureError.GenericError
                }
                Result.Error(loginError)
            }
        }
    }

    sealed interface FeatureError {
        data object SecureConnection : FeatureError
        data object InvalidCredentials : FeatureError
        data object GenericError : FeatureError
    }
}
