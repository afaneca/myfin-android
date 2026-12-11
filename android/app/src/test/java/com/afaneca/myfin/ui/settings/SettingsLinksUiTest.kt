package com.afaneca.myfin.ui.settings

import android.content.Intent
import com.afaneca.myfin.domain.usecase.GetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.domain.usecase.SetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.afaneca.myfin.domain.usecase.GetSettingsDataUseCase
import com.afaneca.myfin.domain.usecase.SetBaseApiUrlUseCase
import com.afaneca.myfin.domain.usecase.SetUseDynamicThemeUseCase
import com.afaneca.myfin.testing.ComposeFlowTest
import com.afaneca.myfin.testing.FakeSettings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

class SettingsLinksUiTest : ComposeFlowTest() {
    @Test
    fun privacyPolicyOpensThePublishedUrl() {
        showSettings()

        compose.onNodeWithText("Privacy policy").performScrollTo().performClick()

        compose.runOnIdle {
            val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
            assertEquals(Intent.ACTION_VIEW, intent.action)
            assertEquals("https://blog.afaneca.com/myfin-privacy-policy/", intent.dataString)
        }
    }

    @Test
    fun openSourceLicensesLaunchesTheLicenseMenu() {
        showSettings()

        compose.onNodeWithText("Open source licenses").performScrollTo().performClick()

        compose.runOnIdle {
            val intent = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
            assertEquals(
                OpenSourceLicensesActivity::class.java.name,
                intent.component?.className,
            )
        }
    }

    private fun showSettings() {
        val settings = FakeSettings()
        val viewModel = own(
            SettingsViewModel(
                GetSettingsDataUseCase(settings),
                SetBaseApiUrlUseCase(settings),
                SetUseDynamicThemeUseCase(settings),
                GetAnnualPlanningEnabledUseCase(FakeAnnualPlanGateway()),
                SetAnnualPlanningEnabledUseCase(FakeAnnualPlanGateway()),
            ),
        )
        content { SettingsScreen(viewModel = viewModel, goToLogin = {}) }
    }
}
