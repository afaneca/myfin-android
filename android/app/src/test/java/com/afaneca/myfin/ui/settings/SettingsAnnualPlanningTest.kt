package com.afaneca.myfin.ui.settings

import com.afaneca.myfin.domain.common.Result
import com.afaneca.myfin.domain.error.DomainError
import com.afaneca.myfin.domain.usecase.GetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.domain.usecase.GetSettingsDataUseCase
import com.afaneca.myfin.domain.usecase.SetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.domain.usecase.SetBaseApiUrlUseCase
import com.afaneca.myfin.domain.usecase.SetUseDynamicThemeUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import com.afaneca.myfin.testing.FakeSettings
import com.afaneca.myfin.testing.MainDispatcherRule
import com.afaneca.myfin.testing.captureFlowEffects
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsAnnualPlanningTest {
    @get:Rule val main = MainDispatcherRule()

    private fun viewModel(annual: FakeAnnualPlanGateway): SettingsViewModel {
        val settings = FakeSettings()
        return SettingsViewModel(
            GetSettingsDataUseCase(settings), SetBaseApiUrlUseCase(settings), SetUseDynamicThemeUseCase(settings),
            GetAnnualPlanningEnabledUseCase(annual), SetAnnualPlanningEnabledUseCase(annual),
        )
    }

    @Test fun theToggleIsHiddenWhenSignedOutOrUnsupported() = runTest {
        val vm = viewModel(FakeAnnualPlanGateway())
        vm.triggerEvent(SettingsContract.Event.Init)
        runCurrent()
        assertNull(vm.mainState.value.annualPlanningEnabled)
        vm.triggerEvent(SettingsContract.Event.AnnualPlanningUpdated(true))
        runCurrent()
        assertNull(vm.mainState.value.annualPlanningEnabled)
    }

    @Test fun turningItOnSavesTheServerValue() = runTest {
        val annual = FakeAnnualPlanGateway().apply { planningEnabled = false }
        val vm = viewModel(annual)
        vm.triggerEvent(SettingsContract.Event.Init)
        runCurrent()
        assertEquals(false, vm.mainState.value.annualPlanningEnabled)
        vm.triggerEvent(SettingsContract.Event.AnnualPlanningUpdated(true))
        runCurrent()
        assertEquals(true, vm.mainState.value.annualPlanningEnabled)
        assertEquals(true, annual.planningEnabled)
        assertFalse(vm.mainState.value.isSavingAnnualPlanning)
    }

    @Test fun aFailedSaveRestoresTheSwitch() = runTest {
        val annual = FakeAnnualPlanGateway().apply {
            planningEnabled = true
            setEnabledResult = { Result.Error(DomainError.Network) }
        }
        val vm = viewModel(annual)
        val effects = captureFlowEffects(vm.effect)
        vm.triggerEvent(SettingsContract.Event.Init)
        runCurrent()
        vm.triggerEvent(SettingsContract.Event.AnnualPlanningUpdated(false))
        runCurrent()
        assertEquals(true, vm.mainState.value.annualPlanningEnabled)
        assertEquals(listOf(SettingsContract.Effect.ShowGenericError()), effects)
    }
}
