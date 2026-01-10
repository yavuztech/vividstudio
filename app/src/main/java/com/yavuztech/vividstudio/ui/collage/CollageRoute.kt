package com.yavuztech.vividstudio.ui.collage

import android.Manifest
import android.os.Build
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.core.os.bundleOf
import com.yavuztech.vividstudio.R
import com.yavuztech.vividstudio.analytics.Analytics
import com.yavuztech.vividstudio.analytics.TrackScreen
import com.yavuztech.vividstudio.ui.ads.InterstitialAdHelper

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CollageRoute(
    imageUris: List<Uri>,
    onNavigateBack: () -> Unit,
    viewModel: CollageViewModel = hiltViewModel(),
) {
    TrackScreen("Collage")

    val context = LocalContext.current
    val activity = context as? android.app.Activity

    val state by viewModel.state

    val savedSnackbarText = stringResource(R.string.common_saved)

    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(onBack = onNavigateBack)

    val requestWriteStoragePermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                viewModel.exportToGallery()
            } else {
                viewModel.setErrorMessage(R.string.permission_storage_required)
            }
        },
    )

    LaunchedEffect(imageUris) {
        Analytics.logEvent(context, "collage_open", bundleOf("count" to imageUris.size))
        viewModel.loadImages(imageUris)
    }

    LaunchedEffect(state.exportedImageUri) {
        if (state.exportedImageUri != null) {
            Analytics.logEvent(context, "collage_export_success")
            snackbarHostState.showSnackbar(message = savedSnackbarText)

            activity?.let { InterstitialAdHelper.maybeShowAfterExport(it) }
        }
    }

    val selectedCount = state.sourceUris.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.collage_title)) },
                navigationIcon = {
                    TextButton(
                        onClick = {
                            Analytics.logEvent(context, "collage_back_click")
                            onNavigateBack()
                        },
                    ) {
                        Text(stringResource(R.string.common_back))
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
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 260.dp, max = 420.dp)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val preview = state.previewBitmap
                    if (preview != null) {
                        Image(
                            bitmap = preview.asImageBitmap(),
                            contentDescription = stringResource(R.string.common_preview_content_description),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp, max = 380.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text(text = stringResource(R.string.collage_preview_none))
                    }

                    if (state.isProcessing) {
                        CircularProgressIndicator()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                @Composable
                fun LayoutButton(label: String, layout: CollageLayout) {
                    val isSelected = state.layout == layout
                    val enabled = !state.isProcessing
                    if (isSelected) {
                        Button(
                            onClick = {
                                Analytics.logEvent(
                                    context,
                                    "collage_layout_select",
                                    bundleOf("layout" to layout.name, "count" to selectedCount),
                                )
                                viewModel.setLayout(layout)
                            },
                            enabled = enabled,
                        ) { Text(label) }
                    } else {
                        OutlinedButton(
                            onClick = {
                                Analytics.logEvent(
                                    context,
                                    "collage_layout_select",
                                    bundleOf("layout" to layout.name, "count" to selectedCount),
                                )
                                viewModel.setLayout(layout)
                            },
                            enabled = enabled,
                        ) { Text(label) }
                    }
                }

                when (selectedCount) {
                    2 -> {
                        LayoutButton("1x2", CollageLayout.Row1x2)
                        LayoutButton("2x1", CollageLayout.Column2x1)
                    }
                    3 -> {
                        LayoutButton("2x2", CollageLayout.Grid2x2)
                        LayoutButton("1x3", CollageLayout.Row1x3)
                        LayoutButton("3x1", CollageLayout.Column3x1)
                    }
                    5 -> {
                        LayoutButton("2x2+1", CollageLayout.Grid2x2Center)
                    }
                    else -> {
                        LayoutButton("2x2", CollageLayout.Grid2x2)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            state.errorMessageResId?.let { messageResId ->
                val message = stringResource(messageResId)
                Text(text = stringResource(R.string.common_error_with_message, message))
            }

            Button(
                onClick = {
                    Analytics.logEvent(context, "collage_export_click", bundleOf("count" to selectedCount))
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        requestWriteStoragePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        viewModel.exportToGallery()
                    }
                },
                enabled = state.previewBitmap != null && !state.isProcessing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.common_save))
            }
        }
    }
}
