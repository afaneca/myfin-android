package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.repository.OnboardingGateway
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import javax.inject.Inject

class CompleteOnboardingUseCase @Inject constructor(private val gateway: OnboardingGateway) :
    BaseUseCase<String, Unit, CompleteOnboardingUseCase.FeatureError> {
    override suspend fun invoke(params: String): Result<Unit, FeatureError> {
        val url = normalizeUrl(params) ?: return Result.Error(FeatureError.InvalidUrl)
        if (gateway.checkInstance(url) is Result.Error) return Result.Error(FeatureError.Inaccessible)
        return when (gateway.completeOnboarding(url)) {
            is Result.Success -> Result.Success(Unit)
            is Result.Error -> Result.Error(FeatureError.SaveFailed)
        }
    }

    companion object {
        fun normalizeUrl(input: String): String? {
            val trimmed = input.trim()
            if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
            val candidate = if ("://" in trimmed) trimmed else "https://$trimmed"
            val url = candidate.toHttpUrlOrNull() ?: return null
            // The app's existing API routing supports an instance origin, without a path prefix.
            if (url.scheme != "https" || url.username.isNotEmpty() || url.password.isNotEmpty() ||
                url.encodedPath != "/" || url.query != null || url.fragment != null
            ) return null
            return url.toString()
        }
    }

    enum class FeatureError { InvalidUrl, Inaccessible, SaveFailed }
}
