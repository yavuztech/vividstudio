package com.yavuztech.vividstudio.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.yavuztech.vividstudio.data.preferences.AppLanguage

object AppLocaleManager {
    fun apply(appLanguage: AppLanguage) {
        val locales = when (appLanguage) {
            AppLanguage.System -> LocaleListCompat.getEmptyLocaleList()
            AppLanguage.Turkish -> LocaleListCompat.forLanguageTags("tr")
            AppLanguage.English -> LocaleListCompat.forLanguageTags("en")
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
