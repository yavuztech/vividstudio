package com.yavuztech.vividstudio.update

import android.app.Activity
import android.content.Context
import androidx.appcompat.app.AlertDialog
import androidx.core.content.pm.PackageInfoCompat
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.yavuztech.vividstudio.crashlytics.CrashlyticsReporter
import com.yavuztech.vividstudio.data.preferences.UserPreferences
import com.yavuztech.vividstudio.R

class InAppUpdateCoordinator(
    private val context: Context,
    private val userPreferences: UserPreferences,
) {
    companion object {
        const val REQUEST_CODE_UPDATE = 9101

        private const val KEY_UPDATE_ENABLED = "update_enabled"
        private const val KEY_MIN_SUPPORTED_VERSION_CODE = "min_supported_version_code"
        private const val KEY_LATEST_VERSION_CODE = "latest_version_code"
        private const val KEY_UPDATE_TYPE = "update_type" // immediate | flexible
    }

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context)

    private var lastRequestedUpdateType: Int? = null
    private var hasShownFlexibleReadyDialog: Boolean = false
    private var activeDialog: AlertDialog? = null

    private val installStateListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            if (lastRequestedUpdateType == AppUpdateType.FLEXIBLE) {
                showFlexibleUpdateReadyDialogIfNeeded()
            }
        }
    }

    fun onResume(activity: Activity) {
        if (!isFirebaseAvailable()) return

        val remoteConfig = FirebaseRemoteConfig.getInstance().apply {
            setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(60)
                    .build(),
            )
            setDefaultsAsync(R.xml.remote_config_defaults)
        }

        remoteConfig.fetchAndActivate().addOnCompleteListener {
            CrashlyticsReporter.log("InAppUpdate: fetchAndActivate complete (success=${it.isSuccessful})")
            val isUpdateEnabled = remoteConfig.getBoolean(KEY_UPDATE_ENABLED)

            val installedVersionCode = getInstalledVersionCode(activity)
            val minSupported = remoteConfig.getLong(KEY_MIN_SUPPORTED_VERSION_CODE)
            val latest = remoteConfig.getLong(KEY_LATEST_VERSION_CODE)
            val configuredType = remoteConfig.getString(KEY_UPDATE_TYPE)

            UpdateNotificationTopicManager.sync(
                context = activity.applicationContext,
                userPreferences = userPreferences,
                isUpdateEnabled = isUpdateEnabled,
                installedVersionCode = installedVersionCode,
                minSupportedVersionCode = minSupported,
                latestVersionCode = latest,
            )

            if (!isUpdateEnabled) return@addOnCompleteListener

            CrashlyticsReporter.setKey("update_installed_version_code", installedVersionCode)
            CrashlyticsReporter.setKey("update_min_supported_version_code", minSupported)
            CrashlyticsReporter.setKey("update_latest_version_code", latest)
            CrashlyticsReporter.setKey("update_configured_type", configuredType)

            val desiredType = when {
                installedVersionCode < minSupported -> AppUpdateType.IMMEDIATE
                installedVersionCode < latest -> if (configuredType.equals("immediate", ignoreCase = true)) {
                    AppUpdateType.IMMEDIATE
                } else {
                    AppUpdateType.FLEXIBLE
                }
                else -> null
            }

            if (desiredType == null) return@addOnCompleteListener

            appUpdateManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    // If a flexible update was downloaded previously, prompt the user to restart.
                    if (info.installStatus() == InstallStatus.DOWNLOADED) {
                        lastRequestedUpdateType = AppUpdateType.FLEXIBLE
                        showFlexibleUpdateReadyDialogIfNeeded()
                        return@addOnSuccessListener
                    }
                    startIfAvailable(activity, info, desiredType)
                }
                .addOnFailureListener {
                    CrashlyticsReporter.log("InAppUpdate: appUpdateInfo failed")
                    CrashlyticsReporter.recordException(it)
                    // Not installed from Play / update API not available; ignore.
                }
        }

        // If a flexible update is in progress, keep listening.
        appUpdateManager.registerListener(installStateListener)
    }

    fun onDestroy() {
        activeDialog?.dismiss()
        activeDialog = null
        appUpdateManager.unregisterListener(installStateListener)
    }

    private fun startIfAvailable(activity: Activity, info: AppUpdateInfo, updateType: Int) {
        val isAvailable = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
        val isAllowed = info.isUpdateTypeAllowed(updateType)

        if (!isAvailable || !isAllowed) return

        lastRequestedUpdateType = updateType

        val options = AppUpdateOptions.newBuilder(updateType).build()
        appUpdateManager.startUpdateFlowForResult(info, activity, options, REQUEST_CODE_UPDATE)
    }

    private fun showFlexibleUpdateReadyDialogIfNeeded() {
        if (hasShownFlexibleReadyDialog) return
        if (activeDialog?.isShowing == true) return

        val activity = context as? Activity ?: return

        hasShownFlexibleReadyDialog = true
        activeDialog = AlertDialog.Builder(activity)
            .setTitle(R.string.update_ready_title)
            .setMessage(R.string.update_ready_message)
            .setPositiveButton(R.string.update_ready_restart) { _, _ ->
                appUpdateManager.completeUpdate()
            }
            .setNegativeButton(R.string.update_ready_later, null)
            .setCancelable(true)
            .show()
    }

    private fun getInstalledVersionCode(activity: Activity): Long {
        val packageInfo = activity.packageManager.getPackageInfo(activity.packageName, 0)
        return PackageInfoCompat.getLongVersionCode(packageInfo)
    }

    private fun isFirebaseAvailable(): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }
}
