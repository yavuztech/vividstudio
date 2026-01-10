package com.yavuztech.vividstudio.messaging

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.yavuztech.vividstudio.crashlytics.CrashlyticsReporter
import com.yavuztech.vividstudio.notifications.NotificationChannels
import com.yavuztech.vividstudio.notifications.NotificationDispatcher

class VividFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        CrashlyticsReporter.setKey("fcm_token", token)
        CrashlyticsReporter.log("FCM: new token received")
        // TODO: Send token to your backend if needed.
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: "VividStudio"

        val body = message.notification?.body
            ?: message.data["body"]
            ?: return

        NotificationChannels.ensureCreated(this)
        NotificationDispatcher.show(
            context = this,
            title = title,
            body = body,
        )
    }
}
