package com.yavuztech.vividstudio.ui.editor

import android.content.Context
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.annotation.StringRes
import com.yavuztech.vividstudio.crashlytics.CrashlyticsReporter
import com.yavuztech.vividstudio.R
import com.yavuztech.vividstudio.data.preferences.UserPreferences
import com.yavuztech.vividstudio.data.presets.PresetRepository
import com.yavuztech.vividstudio.data.presets.PresetEntity
import com.yavuztech.vividstudio.domain.AiEnhancementClient
import com.yavuztech.vividstudio.domain.MediaStoreImageExporter
import com.yavuztech.vividstudio.domain.ImageProcessor
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@HiltViewModel
class EditorViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val contentResolver: ContentResolver,
    private val imageProcessor: ImageProcessor,
    private val presetRepository: PresetRepository,
    private val userPreferences: UserPreferences,
    private val mediaStoreImageExporter: MediaStoreImageExporter,
    private val aiEnhancementClient: AiEnhancementClient,
    @com.yavuztech.vividstudio.di.IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @com.yavuztech.vividstudio.di.DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private data class EditSnapshot(
        val rotationQuarterTurns: Int,
        val cropAspectRatio: Float?,
        val brightness: Float,
        val contrast: Float,
        val saturation: Float,
        val warmth: Float,
        val vignette: Float,
        val sharpen: Float,
        val filterType: FilterType,
    )

    private val undoStack: ArrayDeque<EditSnapshot> = ArrayDeque()
    private val redoStack: ArrayDeque<EditSnapshot> = ArrayDeque()
    private var pendingHistoryBase: EditSnapshot? = null
    private var historyCommitJob: Job? = null

    private var crashlyticsEditorKeysJob: Job? = null

    private val _state: MutableState<EditorUiState> = mutableStateOf(EditorUiState())
    val state: State<EditorUiState> = _state

    val presets: Flow<List<PresetEntity>> = presetRepository.observePresets()

    private fun currentEdits(): EditSnapshot = EditSnapshot(
        rotationQuarterTurns = _state.value.rotationQuarterTurns,
        cropAspectRatio = _state.value.cropAspectRatio,
        brightness = _state.value.brightness,
        contrast = _state.value.contrast,
        saturation = _state.value.saturation,
        warmth = _state.value.warmth,
        vignette = _state.value.vignette,
        sharpen = _state.value.sharpen,
        filterType = _state.value.filterType,
    )

    private fun applyEdits(edits: EditSnapshot) {
        _state.value = _state.value.copy(
            rotationQuarterTurns = edits.rotationQuarterTurns,
            cropAspectRatio = edits.cropAspectRatio,
            brightness = edits.brightness,
            contrast = edits.contrast,
            saturation = edits.saturation,
            warmth = edits.warmth,
            vignette = edits.vignette,
            sharpen = edits.sharpen,
            filterType = edits.filterType,
            exportedImageUri = null,
            errorMessageResId = null,
        )
    }

    private fun updateHistoryAvailability() {
        _state.value = _state.value.copy(
            canUndo = pendingHistoryBase != null || undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        )
    }

    private fun clearHistory() {
        historyCommitJob?.cancel()
        historyCommitJob = null
        pendingHistoryBase = null
        undoStack.clear()
        redoStack.clear()
        updateHistoryAvailability()
    }

    private fun pushHistoryNow(previous: EditSnapshot) {
        historyCommitJob?.cancel()
        historyCommitJob = null
        pendingHistoryBase = null
        undoStack.addLast(previous)
        redoStack.clear()
        updateHistoryAvailability()
    }

    private fun beginHistoryChange() {
        if (pendingHistoryBase == null) {
            pendingHistoryBase = currentEdits()
        }
        redoStack.clear()
        updateHistoryAvailability()

        historyCommitJob?.cancel()
        historyCommitJob = viewModelScope.launch {
            delay(350)
            pendingHistoryBase?.let { undoStack.addLast(it) }
            pendingHistoryBase = null
            updateHistoryAvailability()
        }
    }

    fun loadImage(uri: Uri) {
        clearHistory()
        _state.value = _state.value.copy(
            isProcessing = true,
            errorMessageResId = null,
            exportedImageUri = null,
            sourceUri = uri,
            brightness = 0f,
            contrast = 1f,
            saturation = 1f,
            warmth = 0f,
            vignette = 0f,
            sharpen = 0f,
            filterType = FilterType.None,
            rotationQuarterTurns = 0,
            cropAspectRatio = null,
        )
        scheduleCrashlyticsEditorKeysUpdate()
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                contentResolver.openInputStream(uri).use { input ->
                    requireNotNull(input) { "InputStream null" }
                    BitmapFactory.decodeStream(input)
                }
            }.onSuccess { bitmap ->
                withContext(Dispatchers.Main) {
                    if (bitmap == null) {
                        _state.value = _state.value.copy(
                            isProcessing = false,
                            errorMessageResId = R.string.error_bitmap_decode_failed,
                        )
                        return@withContext
                    }
                    _state.value = _state.value.copy(
                        isProcessing = false,
                        originalBitmap = bitmap,
                        previewBitmap = bitmap,
                        basePreviewBitmap = bitmap,
                    )
                }
            }.onFailure { e ->
                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(isProcessing = false, errorMessageResId = R.string.error_unexpected)
                }
            }
        }
    }

    fun aiEnhance(preferOnline: Boolean = true) {
        val bitmap = _state.value.previewBitmap ?: _state.value.originalBitmap
        if (bitmap == null) {
            _state.value = _state.value.copy(errorMessageResId = R.string.error_no_images_loaded)
            return
        }

        _state.value = _state.value.copy(isProcessing = true, errorMessageResId = null, exportedImageUri = null)

        viewModelScope.launch(ioDispatcher) {
            val jpegBytes: ByteArray? = runCatching {
                ByteArrayOutputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    out.toByteArray()
                }
            }.getOrNull()

            if (jpegBytes == null || jpegBytes.isEmpty()) {
                withContext(Dispatchers.Main) {
                    _state.value = _state.value.copy(isProcessing = false, errorMessageResId = R.string.error_unexpected)
                }
                return@launch
            }

            val result = aiEnhancementClient.enhanceJpeg(jpegBytes, preferOnline = preferOnline)

            withContext(Dispatchers.Main) {
                result.onSuccess { enhancedBytes ->
                    val enhancedBitmap = BitmapFactory.decodeByteArray(enhancedBytes, 0, enhancedBytes.size)
                    if (enhancedBitmap == null) {
                        _state.value = _state.value.copy(isProcessing = false, errorMessageResId = R.string.error_ai_enhance_failed)
                        return@onSuccess
                    }

                    clearHistory()
                    _state.value = _state.value.copy(
                        isProcessing = false,
                        originalBitmap = enhancedBitmap,
                        basePreviewBitmap = enhancedBitmap,
                        previewBitmap = enhancedBitmap,
                        brightness = 0f,
                        contrast = 1f,
                        saturation = 1f,
                        warmth = 0f,
                        vignette = 0f,
                        sharpen = 0f,
                        filterType = FilterType.None,
                        rotationQuarterTurns = 0,
                        cropAspectRatio = null,
                        exportedImageUri = null,
                        errorMessageResId = null,
                    )
                    scheduleCrashlyticsEditorKeysUpdate()
                }.onFailure {
                    val messageResId = if (it.message?.contains("not configured", ignoreCase = true) == true) {
                        R.string.error_ai_enhance_unavailable
                    } else {
                        R.string.error_ai_enhance_failed
                    }
                    _state.value = _state.value.copy(isProcessing = false, errorMessageResId = messageResId)
                }
            }
        }
    }

    fun setBrightness(value: Float) {
        beginHistoryChange()
        _state.value = _state.value.copy(brightness = value, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun setContrast(value: Float) {
        beginHistoryChange()
        _state.value = _state.value.copy(contrast = value, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun setSaturation(value: Float) {
        beginHistoryChange()
        _state.value = _state.value.copy(saturation = value, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun setWarmth(value: Float) {
        beginHistoryChange()
        _state.value = _state.value.copy(warmth = value, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun setVignette(value: Float) {
        beginHistoryChange()
        _state.value = _state.value.copy(vignette = value, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun setSharpen(value: Float) {
        beginHistoryChange()
        _state.value = _state.value.copy(sharpen = value, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun applyFilter(filterType: FilterType) {
        pushHistoryNow(currentEdits())
        _state.value = _state.value.copy(filterType = filterType, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun reset() {
        clearHistory()
        _state.value = _state.value.copy(
            brightness = 0f,
            contrast = 1f,
            saturation = 1f,
            warmth = 0f,
            vignette = 0f,
            sharpen = 0f,
            filterType = FilterType.None,
            rotationQuarterTurns = 0,
            cropAspectRatio = null,
            errorMessageResId = null,
            exportedImageUri = null,
        )
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun rotateLeft() {
        pushHistoryNow(currentEdits())
        val next = ((_state.value.rotationQuarterTurns - 1) % 4 + 4) % 4
        _state.value = _state.value.copy(rotationQuarterTurns = next, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun rotateRight() {
        pushHistoryNow(currentEdits())
        val next = (_state.value.rotationQuarterTurns + 1) % 4
        _state.value = _state.value.copy(rotationQuarterTurns = next, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun setCropAspectRatio(value: Float?) {
        pushHistoryNow(currentEdits())
        _state.value = _state.value.copy(cropAspectRatio = value, exportedImageUri = null)
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun applyPreset(preset: PresetEntity) {
        pushHistoryNow(currentEdits())
        _state.value = _state.value.copy(
            rotationQuarterTurns = preset.rotationQuarterTurns,
            cropAspectRatio = preset.cropAspectRatio,
            brightness = preset.brightness,
            contrast = preset.contrast,
            saturation = preset.saturation,
            warmth = preset.warmth,
            vignette = preset.vignette,
            sharpen = preset.sharpen,
            filterType = preset.filterType,
            errorMessageResId = null,
            exportedImageUri = null,
        )
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun undo() {
        historyCommitJob?.cancel()
        historyCommitJob = null

        pendingHistoryBase?.let { base ->
            pendingHistoryBase = null
            applyEdits(base)
            updateHistoryAvailability()
            scheduleCrashlyticsEditorKeysUpdate()
            reprocess()
            return
        }

        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(currentEdits())
        applyEdits(previous)
        updateHistoryAvailability()
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    fun redo() {
        historyCommitJob?.cancel()
        historyCommitJob = null

        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(currentEdits())
        applyEdits(next)
        updateHistoryAvailability()
        scheduleCrashlyticsEditorKeysUpdate()
        reprocess()
    }

    private fun scheduleCrashlyticsEditorKeysUpdate() {
        crashlyticsEditorKeysJob?.cancel()
        crashlyticsEditorKeysJob = viewModelScope.launch(defaultDispatcher) {
            delay(250)
            val snapshot = _state.value

            CrashlyticsReporter.setKey("editor_filter", snapshot.filterType.name)
            CrashlyticsReporter.setKey("editor_rotation_quarter_turns", snapshot.rotationQuarterTurns.toLong())
            CrashlyticsReporter.setKey("editor_crop_aspect", snapshot.cropAspectRatio?.toString() ?: "original")

            CrashlyticsReporter.setKey("editor_brightness", String.format("%.2f", snapshot.brightness))
            CrashlyticsReporter.setKey("editor_contrast", String.format("%.2f", snapshot.contrast))
            CrashlyticsReporter.setKey("editor_saturation", String.format("%.2f", snapshot.saturation))
            CrashlyticsReporter.setKey("editor_warmth", String.format("%.2f", snapshot.warmth))
            CrashlyticsReporter.setKey("editor_vignette", String.format("%.2f", snapshot.vignette))
            CrashlyticsReporter.setKey("editor_sharpen", String.format("%.2f", snapshot.sharpen))
        }
    }

    fun savePreset() {
        val snapshot = _state.value
        viewModelScope.launch(ioDispatcher) {
            val presetName = appContext.getString(R.string.preset_default_name, System.currentTimeMillis())
            presetRepository.savePreset(
                name = presetName,
                rotationQuarterTurns = snapshot.rotationQuarterTurns,
                cropAspectRatio = snapshot.cropAspectRatio,
                brightness = snapshot.brightness,
                contrast = snapshot.contrast,
                saturation = snapshot.saturation,
                warmth = snapshot.warmth,
                vignette = snapshot.vignette,
                sharpen = snapshot.sharpen,
                filterType = snapshot.filterType,
            )
        }
    }

    fun exportToGallery() {
        val bitmap = _state.value.previewBitmap ?: _state.value.originalBitmap
        if (bitmap == null) {
            _state.value = _state.value.copy(errorMessageResId = R.string.error_no_image_to_export)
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

    private fun reprocess() {
        val snapshot = _state.value
        val original = snapshot.originalBitmap ?: return

        _state.value = snapshot.copy(isProcessing = true)

        viewModelScope.launch(defaultDispatcher) {
            val processed = runCatching {
                val base = imageProcessor.transform(
                    source = original,
                    rotationQuarterTurns = snapshot.rotationQuarterTurns,
                    cropAspectRatio = snapshot.cropAspectRatio,
                )

                val preview = imageProcessor.apply(
                    source = original,
                    rotationQuarterTurns = snapshot.rotationQuarterTurns,
                    cropAspectRatio = snapshot.cropAspectRatio,
                    brightness = snapshot.brightness,
                    contrast = snapshot.contrast,
                    saturation = snapshot.saturation,
                    warmth = snapshot.warmth,
                    vignette = snapshot.vignette,
                    sharpen = snapshot.sharpen,
                    filterType = snapshot.filterType,
                )

                base to preview
            }

            withContext(Dispatchers.Main) {
                processed.onSuccess { (baseBitmap, previewBitmap) ->
                    _state.value = _state.value.copy(
                        isProcessing = false,
                        basePreviewBitmap = baseBitmap,
                        previewBitmap = previewBitmap,
                        errorMessageResId = null,
                    )
                }.onFailure { e ->
                    _state.value = _state.value.copy(isProcessing = false, errorMessageResId = R.string.error_unexpected)
                }
            }
        }
    }

}
