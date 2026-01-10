package com.yavuztech.vividstudio.ui.ads

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.yavuztech.vividstudio.R
import java.time.LocalDate

object InterstitialAdHelper {

    private const val PREFS_NAME = "ads_prefs"
    private const val KEY_DAY = "interstitial_day"
    private const val KEY_COUNT = "interstitial_count"

    private var interstitialAd: InterstitialAd? = null
    private var isLoading: Boolean = false

    fun preload(context: Context) {
        if (interstitialAd != null || isLoading) return
        load(context, onLoaded = {})
    }

    fun maybeShowAfterExport(
        activity: Activity,
        maxPerDay: Int = 2,
    ) {
        if (!canShowToday(activity, maxPerDay)) return

        val existing = interstitialAd
        if (existing != null) {
            showInternal(activity, existing)
            return
        }

        if (isLoading) return

        load(activity, onLoaded = { ad ->
            showInternal(activity, ad)
        })
    }

    private fun load(
        context: Context,
        onLoaded: (InterstitialAd) -> Unit,
    ) {
        isLoading = true
        val adUnitId = context.getString(R.string.admob_interstitial_ad_unit_id)
        InterstitialAd.load(
            context,
            adUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoading = false
                    interstitialAd = ad
                    onLoaded(ad)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    interstitialAd = null
                }
            },
        )
    }

    private fun showInternal(activity: Activity, ad: InterstitialAd) {
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                preload(activity)
            }

            override fun onAdFailedToShowFullScreenContent(p0: com.google.android.gms.ads.AdError) {
                interstitialAd = null
                preload(activity)
            }
        }

        incrementShown(activity)
        ad.show(activity)
        interstitialAd = null
    }

    private fun prefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun todayKey(): String {
        val today = LocalDate.now()
        return String.format("%04d%02d%02d", today.year, today.monthValue, today.dayOfMonth)
    }

    private fun canShowToday(context: Context, maxPerDay: Int): Boolean {
        val prefs = prefs(context)
        val today = todayKey()
        val storedDay = prefs.getString(KEY_DAY, null)
        val count = prefs.getInt(KEY_COUNT, 0)

        if (storedDay != today) {
            return true
        }

        return count < maxPerDay
    }

    private fun incrementShown(context: Context) {
        val prefs = prefs(context)
        val today = todayKey()
        val storedDay = prefs.getString(KEY_DAY, null)

        prefs.edit().apply {
            if (storedDay != today) {
                putString(KEY_DAY, today)
                putInt(KEY_COUNT, 1)
            } else {
                putInt(KEY_COUNT, prefs.getInt(KEY_COUNT, 0) + 1)
            }
        }.apply()
    }
}
