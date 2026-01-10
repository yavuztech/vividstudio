package com.yavuztech.vividstudio.domain

import android.content.ContentResolver
import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import dagger.hilt.android.scopes.ViewModelScoped
import javax.inject.Inject

@ViewModelScoped
class MediaStoreImageExporter @Inject constructor(
    private val contentResolver: ContentResolver,
) {
    fun exportJpeg(bitmap: Bitmap, quality: Int): android.net.Uri {
        val mimeType = "image/jpeg"
        val fileName = "Edited_${System.currentTimeMillis()}.jpg"
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AndroidPhotoEditor")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = requireNotNull(contentResolver.insert(collection, values)) { "MediaStore insert failed" }

        try {
            contentResolver.openOutputStream(uri).use { output ->
                requireNotNull(output) { "OutputStream null" }
                val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), output)
                check(ok) { "Bitmap compress failed" }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val finalize = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                contentResolver.update(uri, finalize, null, null)
            }

            return uri
        } catch (e: Throwable) {
            runCatching { contentResolver.delete(uri, null, null) }
            throw e
        }
    }
}
