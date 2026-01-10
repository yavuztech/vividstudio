package com.yavuztech.vividstudio.ui.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory

fun launchInAppReview(activity: Activity) {
    val reviewManager = ReviewManagerFactory.create(activity)

    reviewManager.requestReviewFlow().addOnCompleteListener { requestTask ->
        if (!requestTask.isSuccessful) {
            openPlayStoreListing(activity)
            return@addOnCompleteListener
        }

        val reviewInfo = requestTask.result
        reviewManager.launchReviewFlow(activity, reviewInfo).addOnCompleteListener {
            // Google may or may not show the dialog; either way, we’re done.
        }
    }
}

private fun openPlayStoreListing(activity: Activity) {
    val appId = activity.packageName

    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$appId"))
        .addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)

    try {
        activity.startActivity(marketIntent)
    } catch (_: ActivityNotFoundException) {
        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$appId")))
    }
}
