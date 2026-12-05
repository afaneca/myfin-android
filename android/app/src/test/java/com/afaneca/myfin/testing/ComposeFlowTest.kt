package com.afaneca.myfin.testing

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import com.afaneca.myfin.ui.common.MFLoadingOverlay
import com.afaneca.myfin.ui.main.MainContract
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.afaneca.myfin.ui.theme.AppTheme
import org.junit.After
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, sdk = [35], qualifiers = "en-rUS")
abstract class ComposeFlowTest {
    @get:Rule val compose = createComposeRule()
    private val store = ViewModelStore()
    private var nextKey = 0

    fun <T : ViewModel> own(viewModel: T): T = viewModel.also { store.put("vm-${nextKey++}", it) }
    fun content(body: @Composable () -> Unit) {
        compose.setContent {
            AppTheme(dynamicColor = false) {
                var loading by remember { mutableStateOf(false) }
                CompositionLocalProvider(MainContract.LocalLoadingState provides
                    MainContract.LoadingState(loading) { loading = it }) {
                    Box {
                        body()
                        MFLoadingOverlay(loading)
                    }
                }
            }
        }
    }
    @After fun clearViewModels() {
        compose.runOnIdle { store.clear() }
    }
}
