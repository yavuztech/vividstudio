package com.yavuztech.vividstudio.ui.settings

import com.yavuztech.vividstudio.data.preferences.AppLanguage
import com.yavuztech.vividstudio.data.preferences.AppTheme

data class SettingsUiState(
    val exportQuality: Int = 92,
    val defaultSaturation: Float = 1f,
    val appLanguage: AppLanguage = AppLanguage.System,
    val appTheme: AppTheme = AppTheme.System,
)
