package com.yavuztech.vividstudio.analytics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

@Composable
fun TrackScreen(screenName: String) {
    val context = LocalContext.current

    LaunchedEffect(screenName) {
        Analytics.logScreenView(context, screenName)
    }
}
