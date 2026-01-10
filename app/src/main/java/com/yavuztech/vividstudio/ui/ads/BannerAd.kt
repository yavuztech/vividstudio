package com.yavuztech.vividstudio.ui.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.yavuztech.vividstudio.R

@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val adUnitId = context.getString(R.string.admob_banner_ad_unit_id)

    val adView = remember {
        AdView(context).apply {
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, config.screenWidthDp))
            this.adUnitId = adUnitId
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { adView },
        update = {
            it.loadAd(AdRequest.Builder().build())
        },
    )

    DisposableEffect(Unit) {
        onDispose { adView.destroy() }
    }
}
