package com.yavuztech.vividstudio.update

import android.content.Context
import com.google.firebase.messaging.FirebaseMessaging
import com.yavuztech.vividstudio.crashlytics.CrashlyticsReporter
import com.yavuztech.vividstudio.data.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object UpdateNotificationTopicManager {

    private const val TOPIC_PREFIX_AVAILABLE = "update_available_v"
    private const val TOPIC_PREFIX_REQUIRED = "update_required_v"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun sync(
        context: Context,
        userPreferences: UserPreferences,
        isUpdateEnabled: Boolean,
        installedVersionCode: Long,
        minSupportedVersionCode: Long,
        latestVersionCode: Long,
    ) {
        if (context.applicationContext == null) return

        val desiredTopic = if (!isUpdateEnabled) {
            null
        } else when {
            installedVersionCode < minSupportedVersionCode ->
                "$TOPIC_PREFIX_REQUIRED$minSupportedVersionCode"

            installedVersionCode < latestVersionCode ->
                "$TOPIC_PREFIX_AVAILABLE$latestVersionCode"

            else -> null
        }

        scope.launch {
            val previousTopic = userPreferences.updateNotificationTopic.first()
            if (previousTopic == desiredTopic) return@launch

            if (!previousTopic.isNullOrBlank()) {
                FirebaseMessaging.getInstance().unsubscribeFromTopic(previousTopic)
                CrashlyticsReporter.log("UpdateTopic: unsubscribe $previousTopic")
            }

            if (!desiredTopic.isNullOrBlank()) {
                FirebaseMessaging.getInstance().subscribeToTopic(desiredTopic)
                CrashlyticsReporter.log("UpdateTopic: subscribe $desiredTopic")
            }

            userPreferences.setUpdateNotificationTopic(desiredTopic)
            CrashlyticsReporter.setKey("update_notification_topic", desiredTopic ?: "none")
        }
    }
}
