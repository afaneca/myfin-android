package com.afaneca.myfin.ui.settings

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.afaneca.myfin.R
import com.afaneca.myfin.ui.common.MFScaffoldWithBackNav
import com.afaneca.myfin.ui.theme.AppTheme
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries

class OpenSourceLicensesActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dynamicTheme = intent.getBooleanExtra(EXTRA_DYNAMIC_THEME, false)

        setContent {
            AppTheme(dynamicColor = dynamicTheme) {
                MFScaffoldWithBackNav(
                    title = stringResource(R.string.settings_open_source_licenses),
                    onNavigationIconClicked = ::finish,
                ) { padding ->
                    val libraries by produceLibraries(R.raw.aboutlibraries)
                    LibrariesContainer(
                        libraries = libraries,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .consumeWindowInsets(padding),
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_DYNAMIC_THEME = "com.afaneca.myfin.extra.DYNAMIC_THEME"
    }
}
