package com.yavuztech.vividstudio.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class UserPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val exportQualityKey = intPreferencesKey("export_quality")
    private val defaultSaturationKey = floatPreferencesKey("default_saturation")
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val appThemeKey = stringPreferencesKey("app_theme")
    private val notificationsPermissionAskedOnceKey =
        androidx.datastore.preferences.core.booleanPreferencesKey("notifications_permission_asked_once")
    private val updateNotificationTopicKey = stringPreferencesKey("update_notification_topic")

    val exportQuality: Flow<Int> = dataStore.data.map { it[exportQualityKey] ?: 92 }
    val defaultSaturation: Flow<Float> = dataStore.data.map { it[defaultSaturationKey] ?: 1f }
    val appLanguage: Flow<AppLanguage> = dataStore.data.map { prefs ->
        AppLanguage.fromStoredValue(prefs[appLanguageKey])
    }
    val appTheme: Flow<AppTheme> = dataStore.data.map { prefs ->
        AppTheme.fromStoredValue(prefs[appThemeKey])
    }

    val notificationsPermissionAskedOnce: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[notificationsPermissionAskedOnceKey] ?: false
    }

    val updateNotificationTopic: Flow<String?> = dataStore.data.map { prefs ->
        prefs[updateNotificationTopicKey]
    }

    suspend fun setExportQuality(value: Int) {
        dataStore.edit { prefs ->
            prefs[exportQualityKey] = value.coerceIn(1, 100)
        }
    }

    suspend fun setDefaultSaturation(value: Float) {
        dataStore.edit { prefs ->
            prefs[defaultSaturationKey] = value.coerceIn(0f, 2f)
        }
    }

    suspend fun setAppLanguage(value: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[appLanguageKey] = value.storedValue
        }
    }

    suspend fun setAppTheme(value: AppTheme) {
        dataStore.edit { prefs ->
            prefs[appThemeKey] = value.storedValue
        }
    }

    suspend fun setNotificationsPermissionAskedOnce(value: Boolean) {
        dataStore.edit { prefs ->
            prefs[notificationsPermissionAskedOnceKey] = value
        }
    }

    suspend fun setUpdateNotificationTopic(value: String?) {
        dataStore.edit { prefs ->
            if (value.isNullOrBlank()) {
                prefs.remove(updateNotificationTopicKey)
            } else {
                prefs[updateNotificationTopicKey] = value
            }
        }
    }
}
