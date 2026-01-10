package com.yavuztech.vividstudio.analytics

import android.content.Context
import android.os.Bundle
import androidx.core.os.bundleOf
import com.google.firebase.analytics.FirebaseAnalytics

object Analytics {

    fun logEvent(
        context: Context,
        name: String,
        params: Bundle? = null,
    ) {
        FirebaseAnalytics.getInstance(context).logEvent(name, params)
    }

    fun logScreenView(
        context: Context,
        screenName: String,
        screenClass: String = "MainActivity",
    ) {
        FirebaseAnalytics.getInstance(context).logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            bundleOf(
                FirebaseAnalytics.Param.SCREEN_NAME to screenName,
                FirebaseAnalytics.Param.SCREEN_CLASS to screenClass,
            ),
        )
    }
}
