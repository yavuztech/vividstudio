package com.yavuztech.vividstudio.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import com.yavuztech.vividstudio.R
import com.yavuztech.vividstudio.analytics.Analytics
import com.yavuztech.vividstudio.analytics.TrackScreen
import com.yavuztech.vividstudio.ui.ads.BannerAd
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeRoute(
    onImageSelected: (Uri) -> Unit,
    onImagesSelectedForCollage: (List<Uri>) -> Unit,
    onOpenSettings: () -> Unit,
) {
    TrackScreen("Home")

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val minTwoImagesMessage = stringResource(R.string.error_collage_min_two_images)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            if (uri != null) {
                Analytics.logEvent(
                    context = context,
                    name = "home_pick_photo_selected",
                )
                onImageSelected(uri)
            }
        }
    )

    val multiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents(),
        onResult = { uris ->
            when {
                uris.size >= 2 -> {
                    Analytics.logEvent(
                        context = context,
                        name = "home_collage_selected",
                        params = bundleOf("count" to uris.size),
                    )
                    onImagesSelectedForCollage(uris)
                }
                uris.isNotEmpty() -> {
                    Analytics.logEvent(
                        context = context,
                        name = "home_collage_too_few_images",
                        params = bundleOf("count" to uris.size),
                    )
                    coroutineScope.launch { snackbarHostState.showSnackbar(minTwoImagesMessage) }
                }
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.app_name)) },
                actions = {
                    IconButton(
                        onClick = {
                            Analytics.logEvent(
                                context = context,
                                name = "home_open_settings_click",
                            )
                            onOpenSettings()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.home_settings),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(),
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ElevatedCard(
                onClick = {
                    Analytics.logEvent(
                        context = context,
                        name = "home_pick_photo_click",
                    )
                    launcher.launch("image/*")
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                ListItem(
                    headlineContent = { Text(text = stringResource(R.string.home_pick_photo)) },
                    supportingContent = { Text(text = stringResource(R.string.home_pick_photo_desc)) },
                    leadingContent = {
                        Icon(imageVector = Icons.Outlined.Photo, contentDescription = null)
                    },
                )
            }

            ElevatedCard(
                onClick = {
                    Analytics.logEvent(
                        context = context,
                        name = "home_create_collage_click",
                    )
                    multiLauncher.launch("image/*")
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                ListItem(
                    headlineContent = { Text(text = stringResource(R.string.home_create_collage)) },
                    supportingContent = { Text(text = stringResource(R.string.home_create_collage_desc)) },
                    leadingContent = {
                        Icon(imageVector = Icons.Outlined.Collections, contentDescription = null)
                    },
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            BannerAd(modifier = Modifier.fillMaxWidth())
        }
    }
}
