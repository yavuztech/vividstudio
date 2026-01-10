package com.yavuztech.vividstudio.ui.editor

import android.Manifest
import android.os.Build
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.core.os.bundleOf
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.yavuztech.vividstudio.R
import com.yavuztech.vividstudio.analytics.Analytics
import com.yavuztech.vividstudio.analytics.TrackScreen
import com.yavuztech.vividstudio.ui.ads.InterstitialAdHelper
import com.yavuztech.vividstudio.ui.ads.RewardedAdHelper

@Composable
fun EditorRoute(
    imageUri: Uri,
    onNavigateBack: () -> Unit,
    viewModel: EditorViewModel = hiltViewModel(),
) {
    TrackScreen("Editor")

    val context = LocalContext.current
    val activity = context as? android.app.Activity

    val state by viewModel.state
    val presets by viewModel.presets.collectAsStateWithLifecycle(initialValue = emptyList())

    val savedSnackbarText = stringResource(R.string.common_saved)

    var isShowingBefore by remember { mutableStateOf(false) }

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

    LaunchedEffect(imageUri) {
        Analytics.logEvent(context, "editor_open")
        viewModel.loadImage(imageUri)
    }

    LaunchedEffect(state.exportedImageUri) {
        if (state.exportedImageUri != null) {
            Analytics.logEvent(context, "editor_export_success")
            snackbarHostState.showSnackbar(message = savedSnackbarText)

            // Optional, capped interstitial only after a natural breakpoint (export complete).
            activity?.let { InterstitialAdHelper.maybeShowAfterExport(it) }
        }
    }

    LaunchedEffect(Unit) {
        RewardedAdHelper.preload(context)
        InterstitialAdHelper.preload(context)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.editor_title)) },
                navigationIcon = {
                    TextButton(
                        onClick = {
                            Analytics.logEvent(context, "editor_back_click")
                            onNavigateBack()
                        },
                    ) {
                        Text(stringResource(R.string.common_back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            Analytics.logEvent(context, "editor_undo_click")
                            viewModel.undo()
                        },
                        enabled = state.canUndo && !state.isProcessing,
                    ) { Text(stringResource(R.string.editor_undo)) }
                    TextButton(
                        onClick = {
                            Analytics.logEvent(context, "editor_redo_click")
                            viewModel.redo()
                        },
                        enabled = state.canRedo && !state.isProcessing,
                    ) { Text(stringResource(R.string.editor_redo)) }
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
            // Preview is always visible; only controls scroll.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 320.dp)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val afterBitmap = state.previewBitmap ?: state.originalBitmap
                    val beforeBitmap = state.originalBitmap
                    val displayBitmap = if (isShowingBefore) beforeBitmap else afterBitmap

                    if (displayBitmap != null) {
                        Image(
                            bitmap = displayBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.common_preview_content_description),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 300.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text(text = stringResource(R.string.editor_preview_none))
                    }

                    if (beforeBitmap != null) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isShowingBefore = true
                                            try {
                                                tryAwaitRelease()
                                            } finally {
                                                isShowingBefore = false
                                            }
                                        },
                                    )
                                },
                            tonalElevation = 2.dp,
                        ) {
                            Text(
                                text = stringResource(R.string.editor_before),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    if (state.isProcessing) {
                        CircularProgressIndicator()
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            Analytics.logEvent(context, "editor_rotate_left")
                            viewModel.rotateLeft()
                        },
                        enabled = state.originalBitmap != null && !state.isProcessing,
                    ) { Text(stringResource(R.string.editor_rotate_left)) }
                    Button(
                        onClick = {
                            Analytics.logEvent(context, "editor_rotate_right")
                            viewModel.rotateRight()
                        },
                        enabled = state.originalBitmap != null && !state.isProcessing,
                    ) { Text(stringResource(R.string.editor_rotate_right)) }
                }

                Text(text = stringResource(R.string.editor_crop))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    @Composable
                    fun AspectButton(label: String, ratio: Float?) {
                        val isSelected = state.cropAspectRatio == ratio
                        val enabled = state.originalBitmap != null && !state.isProcessing
                        if (isSelected) {
                            Button(onClick = { viewModel.setCropAspectRatio(ratio) }, enabled = enabled) { Text(label) }
                        } else {
                            OutlinedButton(onClick = { viewModel.setCropAspectRatio(ratio) }, enabled = enabled) { Text(label) }
                        }
                    }

                    AspectButton(stringResource(R.string.common_original), null)
                    AspectButton("1:1", 1f)
                    AspectButton("4:5", 4f / 5f)
                    AspectButton("16:9", 16f / 9f)
                }

                Text(text = stringResource(R.string.editor_brightness, state.brightness))
                Slider(
                    value = state.brightness,
                    onValueChange = viewModel::setBrightness,
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                )

                Text(text = stringResource(R.string.editor_contrast, state.contrast))
                Slider(
                    value = state.contrast,
                    onValueChange = viewModel::setContrast,
                    valueRange = 0.5f..1.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                )

                Text(text = stringResource(R.string.editor_saturation, state.saturation))
                Slider(
                    value = state.saturation,
                    onValueChange = viewModel::setSaturation,
                    valueRange = 0f..2f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                )

                Text(text = stringResource(R.string.editor_warmth, state.warmth))
                Slider(
                    value = state.warmth,
                    onValueChange = viewModel::setWarmth,
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                )

                Text(text = stringResource(R.string.editor_vignette, state.vignette))
                Slider(
                    value = state.vignette,
                    onValueChange = viewModel::setVignette,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                )

                Text(text = stringResource(R.string.editor_sharpen, state.sharpen))
                Slider(
                    value = state.sharpen,
                    onValueChange = viewModel::setSharpen,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                )

                Text(text = stringResource(R.string.editor_filters))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    @Composable
                    fun FilterButton(label: String, type: FilterType) {
                        val isSelected = state.filterType == type
                        val enabled = !state.isProcessing
                        if (isSelected) {
                            Button(
                                onClick = {
                                    Analytics.logEvent(
                                        context,
                                        "editor_filter_apply",
                                        bundleOf("type" to type.name),
                                    )
                                    viewModel.applyFilter(type)
                                },
                                enabled = enabled,
                            ) { Text(label) }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    Analytics.logEvent(
                                        context,
                                        "editor_filter_apply",
                                        bundleOf("type" to type.name),
                                    )
                                    viewModel.applyFilter(type)
                                },
                                enabled = enabled,
                            ) { Text(label) }
                        }
                    }

                    item { FilterButton(stringResource(R.string.editor_filter_none), FilterType.None) }
                    item { FilterButton(stringResource(R.string.editor_filter_gray), FilterType.Grayscale) }
                    item { FilterButton(stringResource(R.string.editor_filter_sepia), FilterType.Sepia) }
                    item { FilterButton(stringResource(R.string.editor_filter_vintage), FilterType.Vintage) }
                    item { FilterButton(stringResource(R.string.editor_filter_matte), FilterType.Matte) }
                    item { FilterButton(stringResource(R.string.editor_filter_vivid), FilterType.Vivid) }
                    item { FilterButton(stringResource(R.string.editor_filter_cool), FilterType.Cool) }
                    item { FilterButton(stringResource(R.string.editor_filter_warm), FilterType.Warm) }
                    item { FilterButton(stringResource(R.string.editor_filter_noir), FilterType.Noir) }
                    item { FilterButton(stringResource(R.string.editor_filter_rose), FilterType.Rose) }
                    item { FilterButton(stringResource(R.string.editor_filter_ocean), FilterType.Ocean) }
                    item { FilterButton(stringResource(R.string.editor_filter_sunset), FilterType.Sunset) }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            Analytics.logEvent(context, "editor_preset_save")
                            viewModel.savePreset()
                        },
                        enabled = !state.isProcessing,
                    ) { Text(stringResource(R.string.editor_preset_save)) }
                    OutlinedButton(
                        onClick = {
                            Analytics.logEvent(context, "editor_reset")
                            viewModel.reset()
                        },
                        enabled = !state.isProcessing,
                    ) { Text(stringResource(R.string.editor_reset)) }
                }

                if (presets.isNotEmpty()) {
                    Text(text = stringResource(R.string.editor_presets))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(items = presets, key = { it.id }) { preset ->
                            OutlinedButton(
                                onClick = {
                                    Analytics.logEvent(
                                        context,
                                        "editor_preset_apply",
                                        bundleOf("preset_id" to preset.id, "preset_name" to preset.name),
                                    )
                                    viewModel.applyPreset(preset)
                                },
                                enabled = !state.isProcessing,
                            ) {
                                Text(preset.name)
                            }
                        }
                    }
                }
            }

            state.errorMessageResId?.let { messageResId ->
                val message = stringResource(messageResId)
                Text(text = stringResource(R.string.common_error_with_message, message))
            }

            OutlinedButton(
                onClick = {
                    val remoteConfig = FirebaseRemoteConfig.getInstance()
                    val enabled = remoteConfig.getBoolean("ai_enhance_enabled")
                    val endpoint = remoteConfig.getString("ai_enhance_endpoint").trim()

                    val canAttemptOnline = enabled && endpoint.isNotBlank() && activity != null

                    Analytics.logEvent(
                        context,
                        "editor_ai_enhance_click",
                        bundleOf(
                            "rc_enabled" to enabled,
                            "has_endpoint" to endpoint.isNotBlank(),
                            "can_online" to canAttemptOnline,
                        ),
                    )

                    if (!canAttemptOnline) {
                        // No backend configured -> run on-device enhancement.
                        Analytics.logEvent(
                            context,
                            "editor_ai_enhance_run",
                            bundleOf("mode" to "offline", "reason" to "backend_unavailable"),
                        )
                        viewModel.aiEnhance(preferOnline = false)
                        return@OutlinedButton
                    }

                    RewardedAdHelper.show(
                        activity = requireNotNull(activity),
                        onRewardEarned = {
                            Analytics.logEvent(
                                context,
                                "editor_ai_enhance_run",
                                bundleOf("mode" to "online", "reason" to "reward_earned"),
                            )
                            viewModel.aiEnhance(preferOnline = true)
                        },
                        onDismissed = {
                            Analytics.logEvent(
                                context,
                                "editor_ai_enhance_run",
                                bundleOf("mode" to "offline", "reason" to "reward_dismissed"),
                            )
                            viewModel.aiEnhance(preferOnline = false)
                        },
                        onNotAvailable = {
                            Analytics.logEvent(
                                context,
                                "editor_ai_enhance_run",
                                bundleOf("mode" to "offline", "reason" to "reward_not_available"),
                            )
                            viewModel.aiEnhance(preferOnline = false)
                        },
                    )
                },
                enabled = state.previewBitmap != null && !state.isProcessing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.editor_ai_enhance))
            }

            Button(
                onClick = {
                    Analytics.logEvent(context, "editor_export_click")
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
