package com.yavuztech.vividstudio.ui.editor

import android.graphics.Bitmap
import android.net.Uri

data class EditorUiState(
    val sourceUri: Uri? = null,
    val originalBitmap: Bitmap? = null,
    val basePreviewBitmap: Bitmap? = null,
    val previewBitmap: Bitmap? = null,
    val exportedImageUri: Uri? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val rotationQuarterTurns: Int = 0,
    val cropAspectRatio: Float? = null,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val warmth: Float = 0f,
    val vignette: Float = 0f,
    val sharpen: Float = 0f,
    val filterType: FilterType = FilterType.None,
    val isProcessing: Boolean = false,
    val errorMessageResId: Int? = null,
)

enum class FilterType {
    None,
    Grayscale,
    Sepia,
    Vintage,
    Matte,
    Vivid,
    Cool,
    Warm,
    Noir,
    Rose,
    Ocean,
    Sunset,
}
