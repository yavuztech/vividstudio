package com.yavuztech.vividstudio.ui.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.yavuztech.vividstudio.R

object RewardedAdHelper {

    private var rewardedAd: RewardedAd? = null
    private var isLoading: Boolean = false

    fun preload(context: Context) {
        if (rewardedAd != null || isLoading) return
        load(context, onLoaded = {})
    }

    fun show(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onDismissed: () -> Unit,
        onNotAvailable: () -> Unit,
    ) {
        val existing = rewardedAd
        if (existing != null) {
            showInternal(activity, existing, onRewardEarned, onDismissed)
            return
        }

        if (isLoading) {
            onNotAvailable()
            return
        }

        load(activity, onLoaded = { ad ->
            showInternal(activity, ad, onRewardEarned, onDismissed)
        }, onFailed = {
            onNotAvailable()
        })
    }

    private fun load(
        context: Context,
        onLoaded: (RewardedAd) -> Unit,
        onFailed: (() -> Unit)? = null,
    ) {
        isLoading = true
        val adUnitId = context.getString(R.string.admob_rewarded_ad_unit_id)
        RewardedAd.load(
            context,
            adUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoading = false
                    rewardedAd = ad
                    onLoaded(ad)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    rewardedAd = null
                    onFailed?.invoke()
                }
            },
        )
    }

    private fun showInternal(
        activity: Activity,
        ad: RewardedAd,
        onRewardEarned: () -> Unit,
        onDismissed: () -> Unit,
    ) {
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                preload(activity)
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(p0: com.google.android.gms.ads.AdError) {
                rewardedAd = null
                preload(activity)
                onDismissed()
            }
        }

        ad.show(activity) {
            onRewardEarned()
        }
    }
}
