package com.afaneca.myfin.ui.settings

import android.app.Application
import com.afaneca.myfin.domain.usecase.GetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.domain.usecase.SetAnnualPlanningEnabledUseCase
import com.afaneca.myfin.testing.FakeAnnualPlanGateway
import android.app.LocaleManager
import android.content.res.Configuration
import android.os.LocaleList
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.afaneca.myfin.domain.usecase.GetSettingsDataUseCase
import com.afaneca.myfin.domain.usecase.SetBaseApiUrlUseCase
import com.afaneca.myfin.domain.usecase.SetUseDynamicThemeUseCase
import com.afaneca.myfin.testing.FakeSettings
import com.afaneca.myfin.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "en-rUS")
class SettingsLanguageUiTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun languagePickerWritesTheAndroidPreferenceAndReflectsSystemChanges() {
        Robolectric.buildActivity(OpenSourceLicensesActivity::class.java).setup().use { controller ->
            val activity = controller.get()
            val localeManager = activity.getSystemService(LocaleManager::class.java)
            val settings = FakeSettings()
            val viewModel = SettingsViewModel(
                GetSettingsDataUseCase(settings),
                SetBaseApiUrlUseCase(settings),
                SetUseDynamicThemeUseCase(settings),
                GetAnnualPlanningEnabledUseCase(FakeAnnualPlanGateway()),
                SetAnnualPlanningEnabledUseCase(FakeAnnualPlanGateway()),
            )
            activity.setContent { AppTheme { SettingsScreen(viewModel = viewModel, goToLogin = {}) } }

            compose.onNodeWithText("App language").performScrollTo().performClick()
            languageOption("System default").assertIsSelected()
            languageOption("English").performClick()
            compose.runOnIdle { assertEquals("en", localeManager.applicationLocales.toLanguageTags()) }

            compose.onNodeWithText("App language").performScrollTo().performClick()
            languageOption("English").assertIsSelected()
            languageOption("Português").performClick()
            compose.runOnIdle {
                assertEquals("pt", localeManager.applicationLocales.toLanguageTags())
            }

            val portuguese = Locale.forLanguageTag("pt")
            controller.configurationChange(Configuration(activity.resources.configuration).apply {
                setLocale(portuguese)
            })
            assertSame(activity, controller.get())
            compose.onNodeWithText("Idioma da aplicação").performScrollTo().performClick()
            languageOption("Português").assertIsSelected()
            languageOption("Predefinição do sistema").performClick()
            compose.runOnIdle { assertTrue(localeManager.applicationLocales.isEmpty) }

            // Android can change the override without changing the displayed locale.
            controller.pause()
            localeManager.applicationLocales = LocaleList(portuguese)
            controller.resume()
            compose.onNodeWithText("Idioma da aplicação").performScrollTo().performClick()
            languageOption("Português").assertIsSelected()
        }
    }

    private fun languageOption(label: String) = compose.onNode(hasText(label) and hasAnyAncestor(isDialog()))
}
