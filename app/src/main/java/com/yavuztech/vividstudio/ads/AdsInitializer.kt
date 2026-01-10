package com.yavuztech.vividstudio.ads

import android.app.Application
import com.google.android.gms.ads.MobileAds

object AdsInitializer {
    fun initialize(application: Application) {
        MobileAds.initialize(application)
    }
}
