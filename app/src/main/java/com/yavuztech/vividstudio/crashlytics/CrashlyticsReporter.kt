package com.yavuztech.vividstudio.crashlytics

import com.google.firebase.crashlytics.FirebaseCrashlytics

object CrashlyticsReporter {
    fun setKey(key: String, value: String) {
        runCatching { FirebaseCrashlytics.getInstance().setCustomKey(key, value) }
    }

    fun setKey(key: String, value: Long) {
        runCatching { FirebaseCrashlytics.getInstance().setCustomKey(key, value) }
    }

    fun log(message: String) {
        runCatching { FirebaseCrashlytics.getInstance().log(message) }
    }

    fun recordException(throwable: Throwable) {
        runCatching { FirebaseCrashlytics.getInstance().recordException(throwable) }
    }
}
