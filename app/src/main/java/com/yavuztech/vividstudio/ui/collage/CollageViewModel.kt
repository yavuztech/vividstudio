package com.yavuztech.vividstudio.ui.collage

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yavuztech.vividstudio.R
import com.yavuztech.vividstudio.data.preferences.UserPreferences
import com.yavuztech.vividstudio.domain.CollageComposer
import com.yavuztech.vividstudio.domain.MediaStoreImageExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class CollageViewModel @Inject constructor(
    private val contentResolver: ContentResolver,
    private val userPreferences: UserPreferences,
    private val collageComposer: CollageComposer,
    private val mediaStoreImageExporter: MediaStoreImageExporter,
    @com.yavuztech.vividstudio.di.IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @com.yavuztech.vividstudio.di.DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private val _state: MutableState<CollageUiState> = mutableStateOf(CollageUiState())
    val state: State<CollageUiState> = _state

    private var cachedBitmaps: List<Bitmap> = emptyList()

    fun loadImages(uris: List<Uri>) {
        if (uris.isEmpty()) {
            _state.value = _state.value.copy(errorMessageResId = R.string.error_no_images_selected)
            return
        }

        if (uris.size < 2) {
            _state.value = _state.value.copy(errorMessageResId = R.string.error_collage_min_two_images)
            return
        }

        val normalizedLayout = when (uris.size) {
            2 -> if (_state.value.layout == CollageLayout.Row1x2 || _state.value.layout == CollageLayout.Column2x1) {
                _state.value.layout
            } else {
                CollageLayout.Row1x2
            }
            3 -> if (
                _state.value.layout == CollageLayout.Grid2x2 ||
                _state.value.layout == CollageLayout.Grid2x2Center ||
                _state.value.layout == CollageLayout.Row1x3 ||
                _state.value.layout == CollageLayout.Column3x1
            ) {
                _state.value.layout
            } else {
                CollageLayout.Grid2x2
            }
            5 -> CollageLayout.Grid2x2Center
            else -> CollageLayout.Grid2x2
        }

        _state.value = _state.value.copy(
            isProcessing = true,
            errorMessageResId = null,
            exportedImageUri = null,
            sourceUris = uris,
            layout = normalizedLayout,
        )

        viewModelScope.launch(ioDispatcher) {
            val decoded = uris.take(5).mapNotNull { decodeBitmap(it) }
            cachedBitmaps = decoded

            if (decoded.isEmpty()) {
                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(
                        isProcessing = false,
                        errorMessageResId = R.string.error_bitmap_decode_failed,
                    )
                }
                return@launch
            }

            val layout = normalizedLayout
            val composed = withContext(defaultDispatcher) {
                runCatching { collageComposer.compose(decoded, layout.toComposerLayout()) }
            }

            withContext(Dispatchers.Main) {
                composed.onSuccess { bitmap ->
                    _state.value = _state.value.copy(isProcessing = false, previewBitmap = bitmap, errorMessageResId = null)
                }.onFailure { e ->
                    _state.value = _state.value.copy(isProcessing = false, errorMessageResId = R.string.error_unexpected)
                }
            }
        }
    }

    fun setLayout(layout: CollageLayout) {
        val snapshot = _state.value
        if (snapshot.layout == layout) return

        _state.value = snapshot.copy(layout = layout, isProcessing = true, errorMessageResId = null, exportedImageUri = null)

        val bitmaps = cachedBitmaps
        if (bitmaps.isEmpty()) {
            _state.value = _state.value.copy(isProcessing = false, errorMessageResId = R.string.error_no_images_loaded)
            return
        }

        viewModelScope.launch(defaultDispatcher) {
            val composed = runCatching { collageComposer.compose(bitmaps, layout.toComposerLayout()) }
            withContext(Dispatchers.Main) {
                composed.onSuccess { bitmap ->
                    _state.value = _state.value.copy(isProcessing = false, previewBitmap = bitmap, errorMessageResId = null)
                }.onFailure { e ->
                    _state.value = _state.value.copy(isProcessing = false, errorMessageResId = R.string.error_unexpected)
                }
            }
        }
    }

    fun exportToGallery() {
        val bitmap = _state.value.previewBitmap
        if (bitmap == null) {
            _state.value = _state.value.copy(errorMessageResId = R.string.error_no_collage_to_export)
            return
        }

        _state.value = _state.value.copy(isProcessing = true, errorMessageResId = null, exportedImageUri = null)

        viewModelScope.launch(ioDispatcher) {
            val result = runCatching {
                val quality = userPreferences.exportQuality.first()
                mediaStoreImageExporter.exportJpeg(bitmap = bitmap, quality = quality)
            }

            withContext(Dispatchers.Main) {
                result.onSuccess { uri ->
                    _state.value = _state.value.copy(isProcessing = false, exportedImageUri = uri, errorMessageResId = null)
                }.onFailure { e ->
                    _state.value = _state.value.copy(isProcessing = false, errorMessageResId = R.string.error_unexpected)
                }
            }
        }
    }

    fun setErrorMessage(@StringRes messageResId: Int) {
        _state.value = _state.value.copy(errorMessageResId = messageResId)
    }

    private fun decodeBitmap(uri: Uri): Bitmap? = runCatching {
        contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "InputStream null" }
            BitmapFactory.decodeStream(input)
        }
    }.getOrNull()

    private fun CollageLayout.toComposerLayout(): CollageComposer.Layout = when (this) {
        CollageLayout.Grid2x2 -> CollageComposer.Layout.Grid2x2
        CollageLayout.Grid2x2Center -> CollageComposer.Layout.Grid2x2Center
        CollageLayout.Row1x2 -> CollageComposer.Layout.Row1x2
        CollageLayout.Column2x1 -> CollageComposer.Layout.Column2x1
        CollageLayout.Row1x3 -> CollageComposer.Layout.Row1x3
        CollageLayout.Column3x1 -> CollageComposer.Layout.Column3x1
    }
}
