package com.yavuztech.vividstudio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.yavuztech.vividstudio.data.preferences.AppTheme

private val LightColorScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF2563EB),
    onPrimary = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFDBEAFE),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF1E3A8A),

    secondary = androidx.compose.ui.graphics.Color(0xFF0F766E),
    onSecondary = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFCCFBF1),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF134E4A),

    background = androidx.compose.ui.graphics.Color(0xFFF8FAFC),
    onBackground = androidx.compose.ui.graphics.Color(0xFF0F172A),

    surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    onSurface = androidx.compose.ui.graphics.Color(0xFF0F172A),

    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFE2E8F0),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF334155),

    outline = androidx.compose.ui.graphics.Color(0xFFCBD5E1),
    error = androidx.compose.ui.graphics.Color(0xFFDC2626),
    onError = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
)

private val DarkColorScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF60A5FA),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF0B1220),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF1E3A8A),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFDBEAFE),

    secondary = androidx.compose.ui.graphics.Color(0xFF2DD4BF),
    onSecondary = androidx.compose.ui.graphics.Color(0xFF0B1220),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF134E4A),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFCCFBF1),

    background = androidx.compose.ui.graphics.Color(0xFF0B1220),
    onBackground = androidx.compose.ui.graphics.Color(0xFFE2E8F0),

    surface = androidx.compose.ui.graphics.Color(0xFF0F172A),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE2E8F0),

    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF1F2937),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFCBD5E1),

    outline = androidx.compose.ui.graphics.Color(0xFF334155),
    error = androidx.compose.ui.graphics.Color(0xFFF87171),
    onError = androidx.compose.ui.graphics.Color(0xFF0B1220),
)

@Composable
fun VividStudioTheme(
    appTheme: AppTheme = AppTheme.System,
    content: @Composable () -> Unit,
) {
    val useDarkTheme = when (appTheme) {
        AppTheme.System -> isSystemInDarkTheme()
        AppTheme.Light -> false
        AppTheme.Dark -> true
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
