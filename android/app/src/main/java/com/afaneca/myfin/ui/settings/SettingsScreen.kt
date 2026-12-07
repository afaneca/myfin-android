package com.afaneca.myfin.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFScaffold
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

private const val PRIVACY_POLICY_URL = "https://blog.afaneca.com/myfin-privacy-policy/"

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    goToLogin: () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.mainState.collectAsStateWithLifecycle()
    var language by remember { mutableStateOf(AppLanguage.current()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    fun onBaseApiUrlChange(value: String) {
        viewModel.triggerEvent(SettingsContract.Event.BaseApiUrlUpdated(value))
    }

    fun onDynamicThemeChange(value: Boolean) {
        viewModel.triggerEvent(SettingsContract.Event.UseDynamicThemeUpdated(value))
    }

    suspend fun showGenericError(@StringRes errorMessage: Int? = null) {
        snackbarHostState.showSnackbar(
            message = context.getString(errorMessage ?: R.string.error_generic),
            withDismissAction = true,
        )
    }

    suspend fun showInvalidUrlError() {
        snackbarHostState.showSnackbar(
            message = context.getString(R.string.error_invalid_url_format),
            withDismissAction = true,
        )
    }

    /*BackHandler {
        viewModel.triggerEvent(SettingsContract.Event.BackClicked)
    }*/

    LaunchedEffect(Unit) {
        viewModel.triggerEvent(SettingsContract.Event.Init)
    }

    LaunchedEffect(configuration) { language = AppLanguage.current() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { language = AppLanguage.current() }

    LaunchedEffect(lifecycleOwner) {
        viewModel.effect
            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collect { effect ->
                when (effect) {
                    SettingsContract.Effect.GoToLogin -> goToLogin()
                    SettingsContract.Effect.GoBack -> {
                        dispatcher?.onBackPressed()
                    }
                    is SettingsContract.Effect.ShowGenericError -> showGenericError(effect.errorMessage)
                    SettingsContract.Effect.ShowInvalidUrlError -> showInvalidUrlError()
                    is SettingsContract.Effect.ApplyLanguage -> {
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(effect.language.languageTag),
                        )
                        language = AppLanguage.current()
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    SettingsContract.Effect.OpenPrivacyPolicy -> {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri()))
                        } catch (_: ActivityNotFoundException) {
                            showGenericError(R.string.settings_privacy_policy_open_error)
                        }
                    }
                    SettingsContract.Effect.OpenSourceLicenses -> {
                        context.startActivity(
                            Intent(context, OpenSourceLicensesActivity::class.java)
                                .putExtra(OpenSourceLicensesActivity.EXTRA_DYNAMIC_THEME, uiState.useDynamicTheme),
                        )
                    }
                }
            }
    }

    MFScaffoldWithBackNav(
        title = stringResource(R.string.settings_toolbar_title),
        onNavigationIconClicked = { viewModel.triggerEvent(SettingsContract.Event.BackClicked) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        SettingsContent(
            uiState = uiState,
            language = language,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            onBaseApiUrlChange = ::onBaseApiUrlChange,
            onDynamicThemeChange = ::onDynamicThemeChange,
            onAnnualPlanningChange = { viewModel.triggerEvent(SettingsContract.Event.AnnualPlanningUpdated(it)) },
            onLanguageSelected = { viewModel.triggerEvent(SettingsContract.Event.LanguageSelected(it)) },
            onPrivacyPolicyClick = { viewModel.triggerEvent(SettingsContract.Event.PrivacyPolicyClicked) },
            onOpenSourceLicensesClick = { viewModel.triggerEvent(SettingsContract.Event.OpenSourceLicensesClicked) },
        )
    }
}
