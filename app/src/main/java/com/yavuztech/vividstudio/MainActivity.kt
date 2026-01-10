package com.yavuztech.vividstudio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.yavuztech.vividstudio.ui.AppRoot
import com.yavuztech.vividstudio.update.InAppUpdateCoordinator
import com.yavuztech.vividstudio.data.preferences.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var userPreferences: UserPreferences

    private val inAppUpdateCoordinator by lazy { InAppUpdateCoordinator(this, userPreferences) }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationsPermissionOnFirstLaunchIfNeeded()

        setContent {
            AppRoot()
        }
    }

    private fun requestNotificationsPermissionOnFirstLaunchIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        lifecycleScope.launch {
            val askedOnce = userPreferences.notificationsPermissionAskedOnce.first()
            if (askedOnce) return@launch

            userPreferences.setNotificationsPermissionAskedOnce(true)

            val hasPermission =
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        inAppUpdateCoordinator.onResume(this)
    }

    override fun onDestroy() {
        inAppUpdateCoordinator.onDestroy()
        super.onDestroy()
    }
}
