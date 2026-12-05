package com.afaneca.myfin.ui.settings

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import com.afaneca.myfin.R

enum class AppLanguage(val languageTag: String, @StringRes val label: Int) {
    SystemDefault("", R.string.settings_language_system_default),
    English("en", R.string.settings_language_english),
    Portuguese("pt", R.string.settings_language_portuguese);

    companion object {
        fun current(): AppLanguage {
            val language = AppCompatDelegate.getApplicationLocales()[0]?.language.orEmpty()
            return entries.firstOrNull { it.languageTag == language } ?: SystemDefault
        }
    }
}
