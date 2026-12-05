package com.afaneca.myfin.domain.usecase

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.testing.FakeOnboarding
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class CompleteOnboardingUseCaseTest {
    @Test fun normalizesOriginsAndRejectsUnsupportedInputs() {
        assertEquals("https://api.example.com/", CompleteOnboardingUseCase.normalizeUrl(" api.example.com "))
        assertEquals("https://api.example.com:3000/", CompleteOnboardingUseCase.normalizeUrl("https://api.example.com:3000/"))
        listOf("", " ", "https://", "http://api.example.com", "ftp://api.example.com", "https://api.example.com/docs", "https://api.example.com?x=y", "https://api.example.com/#help", "https://user:pass@api.example.com", "hello world").forEach {
            assertNull(it, CompleteOnboardingUseCase.normalizeUrl(it))
        }
    }
    @Test fun networkFailureCannotSaveAnUnverifiedInstance() = runTest {
        val gateway = FakeOnboarding().apply { response = Result.Error(DomainError.Network) }
        assertEquals(Result.Error(CompleteOnboardingUseCase.FeatureError.Inaccessible), CompleteOnboardingUseCase(gateway)("api.example.com"))
        assertTrue(gateway.saved.isEmpty())
        assertFalse(gateway.completed)
    }
}
