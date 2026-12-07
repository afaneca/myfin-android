package com.afaneca.myfin.ui.settings

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.usecase.GetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.domain.usecase.SetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.repository.SettingsGateway
import com.afaneca.myfin.domain.usecase.GetSettingsDataUseCase
import com.afaneca.myfin.domain.usecase.SetBaseApiUrlUseCase
import com.afaneca.myfin.domain.usecase.SetUseDynamicThemeUseCase
import com.afaneca.myfin.testing.FakeSettings
import com.afaneca.myfin.testing.MainDispatcherRule
import com.afaneca.myfin.testing.captureFlowEffects
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsSecurityTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun changedOriginReturnsToAFreshLogin() = runTest {
        val settings = Settings()
        val vm = settings.viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(SettingsContract.Event.BaseApiUrlUpdated("second.invalid"))
        runCurrent()
        assertEquals(listOf("https://second.invalid/"), settings.writes)
        assertEquals(listOf(SettingsContract.Effect.GoToLogin), effects)
        assertFalse(vm.mainState.value.isLoading)
    }

    @Test fun sameOriginKeepsTheCurrentScreenAndInvalidInputIsNeverSaved() = runTest {
        val settings = Settings().apply { result = Result.Success(false) }
        val vm = settings.viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(SettingsContract.Event.BaseApiUrlUpdated("https://first.invalid:443"))
        runCurrent()
        assertTrue(effects.isEmpty())
        vm.triggerEvent(SettingsContract.Event.BaseApiUrlUpdated("https://first.invalid/prefix"))
        runCurrent()
        assertEquals(listOf("https://first.invalid/"), settings.writes)
        assertEquals(listOf(SettingsContract.Effect.ShowInvalidUrlError), effects)
    }

    @Test fun saveFailurePreservesTheScreenAndShowsExistingErrorFeedback() = runTest {
        val settings = Settings().apply { result = Result.Error(DomainError.Unknown) }
        val vm = settings.viewModel()
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(SettingsContract.Event.BaseApiUrlUpdated("second.invalid"))
        runCurrent()
        assertEquals(listOf(SettingsContract.Effect.ShowGenericError()), effects)
        assertFalse(vm.mainState.value.isLoading)
    }

    private class Settings : SettingsGateway by FakeSettings() {
        val writes = mutableListOf<String>()
        var result: Result<Boolean, DomainError> = Result.Success(true)
        override suspend fun setBaseApiUrl(url: String): Result<Boolean, DomainError> { writes += url; return result }
        fun viewModel() = SettingsViewModel(
            GetSettingsDataUseCase(this), SetBaseApiUrlUseCase(this), SetUseDynamicThemeUseCase(this),
            GetAnnualPlanningEnabledUseCase(FakeAnnualPlanGateway()), SetAnnualPlanningEnabledUseCase(FakeAnnualPlanGateway()),
        )
    }
}
