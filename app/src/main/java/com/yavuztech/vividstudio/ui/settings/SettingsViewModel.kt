package com.yavuztech.vividstudio.ui.settings

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yavuztech.vividstudio.data.preferences.AppLanguage
import com.yavuztech.vividstudio.data.preferences.AppTheme
import com.yavuztech.vividstudio.data.preferences.UserPreferences
import com.yavuztech.vividstudio.di.IoDispatcher
import com.yavuztech.vividstudio.locale.AppLocaleManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _state: MutableState<SettingsUiState> = mutableStateOf(SettingsUiState())
    val state: State<SettingsUiState> = _state

    init {
        viewModelScope.launch {
            userPreferences.exportQuality.collectLatest { q ->
                _state.value = _state.value.copy(exportQuality = q)
            }
        }
        viewModelScope.launch {
            userPreferences.defaultSaturation.collectLatest { s ->
                _state.value = _state.value.copy(defaultSaturation = s)
            }
        }

        viewModelScope.launch {
            userPreferences.appLanguage.collectLatest { lang ->
                _state.value = _state.value.copy(appLanguage = lang)
            }
        }

        viewModelScope.launch {
            userPreferences.appTheme.collectLatest { theme ->
                _state.value = _state.value.copy(appTheme = theme)
            }
        }
    }

    fun setExportQuality(value: Int) {
        viewModelScope.launch(ioDispatcher) { userPreferences.setExportQuality(value) }
    }

    fun setDefaultSaturation(value: Float) {
        viewModelScope.launch(ioDispatcher) { userPreferences.setDefaultSaturation(value) }
    }

    fun setAppLanguage(value: AppLanguage) {
        viewModelScope.launch {
            withContext(ioDispatcher) {
                userPreferences.setAppLanguage(value)
            }
            AppLocaleManager.apply(value)
            _state.value = _state.value.copy(appLanguage = value)
        }
    }

    fun setAppTheme(value: AppTheme) {
        viewModelScope.launch(ioDispatcher) {
            userPreferences.setAppTheme(value)
        }
        _state.value = _state.value.copy(appTheme = value)
    }
}
