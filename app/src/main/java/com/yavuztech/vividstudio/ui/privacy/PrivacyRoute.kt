package com.yavuztech.vividstudio.ui.privacy

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yavuztech.vividstudio.R
import com.yavuztech.vividstudio.analytics.TrackScreen

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun PrivacyRoute(
    onNavigateBack: () -> Unit,
) {
    TrackScreen("Privacy")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.privacy_title)) },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text(stringResource(R.string.common_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(),
            )
        },
    ) { paddingValues ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = stringResource(R.string.privacy_intro))

            Text(text = stringResource(R.string.privacy_analytics_heading))
            Text(text = stringResource(R.string.privacy_analytics_body))

            Text(text = stringResource(R.string.privacy_crashlytics_heading))
            Text(text = stringResource(R.string.privacy_crashlytics_body))

            Text(text = stringResource(R.string.privacy_ads_heading))
            Text(text = stringResource(R.string.privacy_ads_body))

            Text(text = stringResource(R.string.privacy_notifications_heading))
            Text(text = stringResource(R.string.privacy_notifications_body))

            Text(text = stringResource(R.string.privacy_ack))
        }
    }
}
