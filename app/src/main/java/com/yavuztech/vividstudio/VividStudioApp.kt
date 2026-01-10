package com.yavuztech.vividstudio

import android.app.Application
import com.yavuztech.vividstudio.ads.AdsInitializer
import com.yavuztech.vividstudio.appcheck.AppCheckProviderInstaller
import com.yavuztech.vividstudio.crashlytics.CrashlyticsReporter
import com.yavuztech.vividstudio.data.preferences.UserPreferences
import com.yavuztech.vividstudio.locale.AppLocaleManager
import com.yavuztech.vividstudio.notifications.NotificationChannels
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@HiltAndroidApp
class VividStudioApp : Application() {

	@Inject lateinit var userPreferences: UserPreferences

	override fun onCreate() {
		super.onCreate()

		AppCheckProviderInstaller.install(this)
		AdsInitializer.initialize(this)

		NotificationChannels.ensureCreated(this)

		runBlocking {
			val appLanguage = userPreferences.appLanguage.first()
			val appTheme = userPreferences.appTheme.first()

			CrashlyticsReporter.setKey("app_language", appLanguage.storedValue)
			CrashlyticsReporter.setKey("app_theme", appTheme.storedValue)

			AppLocaleManager.apply(appLanguage)
		}
	}
}
