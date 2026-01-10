package com.yavuztech.vividstudio.ui.collage

import android.graphics.Bitmap
import android.net.Uri

enum class CollageLayout {
    Grid2x2,
    Grid2x2Center,
    Row1x2,
    Column2x1,
    Row1x3,
    Column3x1,
}

data class CollageUiState(
    val sourceUris: List<Uri> = emptyList(),
    val previewBitmap: Bitmap? = null,
    val exportedImageUri: Uri? = null,
    val layout: CollageLayout = CollageLayout.Grid2x2,
    val isProcessing: Boolean = false,
    val errorMessageResId: Int? = null,
)
