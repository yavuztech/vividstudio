package com.yavuztech.vividstudio.domain

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.yavuztech.vividstudio.R
import com.yavuztech.vividstudio.crashlytics.CrashlyticsReporter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AiEnhancementClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
) {

    companion object {
        private const val KEY_AI_ENHANCE_ENABLED = "ai_enhance_enabled"
        private const val KEY_AI_ENHANCE_ENDPOINT = "ai_enhance_endpoint"
    }

    suspend fun enhanceJpeg(jpegBytes: ByteArray, preferOnline: Boolean = true): Result<ByteArray> {
        if (!isFirebaseAvailable()) {
            return Result.failure(IllegalStateException("Firebase not available"))
        }

        val remoteConfig = FirebaseRemoteConfig.getInstance().apply {
            val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val minFetchSeconds = if (isDebuggable) 0L else 3600L

            setConfigSettingsAsync(
                FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(minFetchSeconds)
                    .build(),
            )
            setDefaultsAsync(R.xml.remote_config_defaults)
        }

        // Best-effort refresh; if it fails we still try cached/default values.
        runCatching { remoteConfig.fetchAndActivate().awaitUnit() }

        val enabled = remoteConfig.getBoolean(KEY_AI_ENHANCE_ENABLED)
        val endpoint = remoteConfig.getString(KEY_AI_ENHANCE_ENDPOINT).trim()

        CrashlyticsReporter.log("AIEnhance: enabled=$enabled endpointSet=${endpoint.isNotBlank()}")

        CrashlyticsReporter.setKey("ai_enhance_enabled", if (enabled) "true" else "false")
        CrashlyticsReporter.setKey("ai_enhance_endpoint_set", if (endpoint.isNotBlank()) "true" else "false")

        if (!enabled) {
            return Result.failure(IllegalStateException("AI enhance not enabled"))
        }

        if (!preferOnline) {
            CrashlyticsReporter.log("AIEnhance: forced on-device mode")
            return enhanceOnDevice(jpegBytes)
        }

        // If no backend is configured, fall back to an on-device enhancement pipeline.
        // This keeps the feature usable without requiring Blaze/billing.
        if (endpoint.isBlank()) {
            CrashlyticsReporter.log("AIEnhance: using on-device fallback (no endpoint)")
            return enhanceOnDevice(jpegBytes)
        }

        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "image",
                "photo.jpg",
                jpegBytes.toRequestBody("image/jpeg".toMediaType()),
            )
            .build()

        val appCheckToken = runCatching {
            FirebaseAppCheck.getInstance()
                .getAppCheckToken(false)
                .awaitResult()
                .token
        }.getOrElse { error ->
            CrashlyticsReporter.recordException(error)
            return Result.failure(IllegalStateException("App Check token not available", error))
        }

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("X-Firebase-AppCheck", appCheckToken)
            .post(body)
            .build()

        return runCatching {
            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("AI enhance failed: HTTP ${response.code}")
                }
                val responseBody = response.body ?: throw IllegalStateException("Empty response")
                responseBody.bytes()
            }
        }
    }

    private fun isFirebaseAvailable(): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
    }

    private fun enhanceOnDevice(jpegBytes: ByteArray): Result<ByteArray> {
        return runCatching {
            val sourceBitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                ?: throw IllegalStateException("Failed to decode image")

            val bitmap = sourceBitmap.copy(Bitmap.Config.ARGB_8888, false)
            val enhancedBitmap = bitmap
                .let { adjustBrightnessContrast(it, brightnessOffset = 6, contrast = 1.06f) }
                .let { adjustSaturation(it, saturation = 1.10f) }
                .let { sharpen3x3(it) }

            val out = java.io.ByteArrayOutputStream()
            enhancedBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            out.toByteArray()
        }
    }

    private fun adjustBrightnessContrast(
        bitmap: Bitmap,
        brightnessOffset: Int,
        contrast: Float,
    ): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF

            val nr = clampToByte(((r - 128) * contrast + 128 + brightnessOffset).toInt())
            val ng = clampToByte(((g - 128) * contrast + 128 + brightnessOffset).toInt())
            val nb = clampToByte(((b - 128) * contrast + 128 + brightnessOffset).toInt())

            pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }

        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun adjustSaturation(bitmap: Bitmap, saturation: Float): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // Luma coefficients
        val lr = 0.2126f
        val lg = 0.7152f
        val lb = 0.0722f

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF

            val gray = r * lr + g * lg + b * lb
            val nr = clampToByte((gray + (r - gray) * saturation).toInt())
            val ng = clampToByte((gray + (g - gray) * saturation).toInt())
            val nb = clampToByte((gray + (b - gray) * saturation).toInt())

            pixels[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
        }

        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun sharpen3x3(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        val inPixels = IntArray(width * height)
        bitmap.getPixels(inPixels, 0, width, 0, 0, width, height)

        val outPixels = IntArray(width * height)
        // Kernel:
        //  0 -1  0
        // -1  5 -1
        //  0 -1  0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val center = inPixels[idx]
                val a = (center ushr 24) and 0xFF

                // Border: keep original
                if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                    outPixels[idx] = center
                    continue
                }

                val up = inPixels[(y - 1) * width + x]
                val down = inPixels[(y + 1) * width + x]
                val left = inPixels[y * width + (x - 1)]
                val right = inPixels[y * width + (x + 1)]

                val cr = (center ushr 16) and 0xFF
                val cg = (center ushr 8) and 0xFF
                val cb = center and 0xFF

                val ur = (up ushr 16) and 0xFF
                val ug = (up ushr 8) and 0xFF
                val ub = up and 0xFF

                val dr = (down ushr 16) and 0xFF
                val dg = (down ushr 8) and 0xFF
                val db = down and 0xFF

                val lr = (left ushr 16) and 0xFF
                val lg = (left ushr 8) and 0xFF
                val lb = left and 0xFF

                val rr = (right ushr 16) and 0xFF
                val rg = (right ushr 8) and 0xFF
                val rb = right and 0xFF

                val nr = clampToByte(5 * cr - ur - dr - lr - rr)
                val ng = clampToByte(5 * cg - ug - dg - lg - rg)
                val nb = clampToByte(5 * cb - ub - db - lb - rb)

                outPixels[idx] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
        }

        return Bitmap.createBitmap(outPixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun clampToByte(value: Int): Int {
        return when {
            value < 0 -> 0
            value > 255 -> 255
            else -> value
        }
    }
}

private suspend fun Task<*>.awaitUnit(): Unit = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { cont.resume(Unit) }
    cont.invokeOnCancellation { }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result -> cont.resume(result) }
    addOnFailureListener { error -> cont.resumeWithException(error) }
    cont.invokeOnCancellation { }
}
