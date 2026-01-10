package com.yavuztech.vividstudio.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.res.stringResource
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.yavuztech.vividstudio.R
import com.yavuztech.vividstudio.analytics.Analytics
import com.yavuztech.vividstudio.analytics.TrackScreen
import com.yavuztech.vividstudio.data.preferences.AppLanguage
import com.yavuztech.vividstudio.data.preferences.AppTheme
import android.content.pm.ApplicationInfo
import androidx.core.app.NotificationManagerCompat
import androidx.core.os.bundleOf

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsRoute(
    onNavigateBack: () -> Unit,
    onOpenPrivacy: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    TrackScreen("Settings")

    val uiState by viewModel.state
    val activity = LocalContext.current as? Activity
    val context = LocalContext.current

    fun openAppNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.fromParts("package", context.packageName, null))
        }
        context.startActivity(intent)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) return@rememberLauncherForActivityResult

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@rememberLauncherForActivityResult

        val hostActivity = activity ?: return@rememberLauncherForActivityResult
        val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
            hostActivity,
            android.Manifest.permission.POST_NOTIFICATIONS,
        )

        if (!shouldShowRationale) {
            openAppNotificationSettings()
        }
    }
    val isDebuggable = remember(activity) {
        val appInfo = activity?.applicationInfo
        appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    val hasInitializedLanguage = remember { mutableStateOf(false) }
    LaunchedEffect(uiState.appLanguage) {
        if (hasInitializedLanguage.value) {
            activity?.recreate()
        } else {
            hasInitializedLanguage.value = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings_title)) },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text(stringResource(R.string.common_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = stringResource(R.string.settings_theme))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                @Composable
                fun ThemeButton(label: String, theme: AppTheme) {
                    val isSelected = uiState.appTheme == theme
                    if (isSelected) {
                        androidx.compose.material3.Button(
                            onClick = {},
                            enabled = false,
                        ) { Text(label) }
                    } else {
                        OutlinedButton(
                            onClick = {
                                Analytics.logEvent(context, "settings_theme_set", bundleOf("theme" to theme.name))
                                viewModel.setAppTheme(theme)
                            },
                        ) { Text(label) }
                    }
                }

                ThemeButton(stringResource(R.string.settings_theme_system), AppTheme.System)
                ThemeButton(stringResource(R.string.settings_theme_light), AppTheme.Light)
                ThemeButton(stringResource(R.string.settings_theme_dark), AppTheme.Dark)
            }

            Text(text = stringResource(R.string.settings_language))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                @Composable
                fun LanguageButton(label: String, language: AppLanguage) {
                    val isSelected = uiState.appLanguage == language
                    if (isSelected) {
                        androidx.compose.material3.Button(
                            onClick = {},
                            enabled = false,
                        ) { Text(label) }
                    } else {
                        OutlinedButton(
                            onClick = {
                                Analytics.logEvent(context, "settings_language_set", bundleOf("language" to language.name))
                                viewModel.setAppLanguage(language)
                            },
                        ) { Text(label) }
                    }
                }

                LanguageButton(stringResource(R.string.settings_language_system), AppLanguage.System)
                LanguageButton(stringResource(R.string.settings_language_turkish), AppLanguage.Turkish)
                LanguageButton(stringResource(R.string.settings_language_english), AppLanguage.English)
            }

            Text(text = stringResource(R.string.settings_export_quality, uiState.exportQuality))
            Slider(
                value = uiState.exportQuality.toFloat(),
                valueRange = 50f..100f,
                onValueChange = { viewModel.setExportQuality(it.toInt()) },
                onValueChangeFinished = {
                    Analytics.logEvent(context, "settings_export_quality_set", bundleOf("value" to uiState.exportQuality))
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            )

            Text(text = stringResource(R.string.settings_default_saturation, uiState.defaultSaturation))
            Slider(
                value = uiState.defaultSaturation,
                valueRange = 0f..2f,
                onValueChange = viewModel::setDefaultSaturation,
                onValueChangeFinished = {
                    Analytics.logEvent(
                        context,
                        "settings_default_saturation_set",
                        bundleOf("value" to uiState.defaultSaturation),
                    )
                },
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            )

            HorizontalDivider()

            val areNotificationsEnabled = NotificationManagerCompat
                .from(context)
                .areNotificationsEnabled()

            val hasPostNotificationsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS,
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        Analytics.logEvent(
                            context,
                            "settings_notifications_click",
                            bundleOf(
                                "enabled" to areNotificationsEnabled,
                                "has_permission" to hasPostNotificationsPermission,
                            ),
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotificationsPermission) {
                            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            return@clickable
                        }

                        openAppNotificationSettings()
                    },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                headlineContent = {
                    Text(text = stringResource(R.string.settings_notifications))
                },
                supportingContent = {
                    Text(
                        text = stringResource(
                            if (areNotificationsEnabled) {
                                R.string.settings_notifications_status_on
                            } else {
                                R.string.settings_notifications_status_off
                            },
                        )
                    )
                },
            )

            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        Analytics.logEvent(context, "settings_privacy_click")
                        onOpenPrivacy?.invoke()
                    },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                headlineContent = {
                    Text(text = stringResource(R.string.settings_privacy))
                },
            )

            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        Analytics.logEvent(context, "settings_rate_app_click")
                        activity?.let { launchInAppReview(it) }
                    },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.StarRate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                headlineContent = {
                    Text(text = stringResource(R.string.settings_rate_app))
                },
            )

            if (isDebuggable) {
                HorizontalDivider()

                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            Analytics.logEvent(context, "settings_crashlytics_test_click")
                            FirebaseCrashlytics.getInstance().recordException(
                                RuntimeException("Crashlytics test exception"),
                            )
                            throw RuntimeException("Crashlytics test crash")
                        },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Outlined.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    headlineContent = {
                        Text(text = stringResource(R.string.settings_crashlytics_test))
                    },
                )
            }
        }
    }
}
