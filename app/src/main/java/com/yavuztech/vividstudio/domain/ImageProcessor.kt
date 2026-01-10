package com.yavuztech.vividstudio.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.yavuztech.vividstudio.ui.editor.FilterType
import kotlin.math.abs
import kotlin.math.roundToInt
import javax.inject.Inject

class ImageProcessor @Inject constructor() {

    fun transform(
        source: Bitmap,
        rotationQuarterTurns: Int,
        cropAspectRatio: Float?,
    ): Bitmap {
        val rotated = rotateQuarterTurns(source, rotationQuarterTurns)
        return cropCenterToAspect(rotated, cropAspectRatio)
    }

    fun apply(
        source: Bitmap,
        rotationQuarterTurns: Int,
        cropAspectRatio: Float?,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        warmth: Float,
        vignette: Float,
        sharpen: Float,
        filterType: FilterType,
    ): Bitmap {
        val transformed = transform(source, rotationQuarterTurns, cropAspectRatio)

        val base = Bitmap.createBitmap(transformed.width, transformed.height, Bitmap.Config.ARGB_8888)
        val baseCanvas = Canvas(base)
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG)

        val colorMatrix = ColorMatrix()

        val contrastScale = contrast
        val translate = (brightness * 255f)

        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrastScale, 0f, 0f, 0f, translate,
                0f, contrastScale, 0f, 0f, translate,
                0f, 0f, contrastScale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )

        val saturationMatrix = ColorMatrix().apply { setSaturation(saturation) }

        val warmthMatrix = createWarmthMatrix(warmth)

        val filterMatrix = createFilterMatrix(filterType)

        colorMatrix.postConcat(saturationMatrix)
        colorMatrix.postConcat(contrastMatrix)
        colorMatrix.postConcat(warmthMatrix)
        colorMatrix.postConcat(filterMatrix)

        basePaint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        baseCanvas.drawBitmap(transformed, 0f, 0f, basePaint)

        val withVignette = applyVignette(base, vignette)
        return applySharpen(withVignette, sharpen)
    }

    private fun createWarmthMatrix(warmth: Float): ColorMatrix {
        // warmth: [-1, 1] -> cooler to warmer
        val t = warmth.coerceIn(-1f, 1f)
        val rScale = (1f + 0.18f * t).coerceIn(0.7f, 1.3f)
        val bScale = (1f - 0.18f * t).coerceIn(0.7f, 1.3f)
        val gScale = 1f
        return ColorMatrix().apply { setScale(rScale, gScale, bScale, 1f) }
    }

    private fun createTranslateMatrix(r: Float, g: Float, b: Float): ColorMatrix {
        return ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, r,
                0f, 1f, 0f, 0f, g,
                0f, 0f, 1f, 0f, b,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    }

    private fun createSepiaMatrix(): ColorMatrix {
        return ColorMatrix(
            floatArrayOf(
                0.393f, 0.769f, 0.189f, 0f, 0f,
                0.349f, 0.686f, 0.168f, 0f, 0f,
                0.272f, 0.534f, 0.131f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    }

    private fun createContrastTranslateMatrix(contrast: Float, brightness: Float): ColorMatrix {
        val c = contrast
        val t = brightness
        return ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    }

    private fun createFilterMatrix(filterType: FilterType): ColorMatrix {
        // Intentionally generic, Instagram-inspired looks without using any trademarked filter names.
        return when (filterType) {
            FilterType.None -> ColorMatrix()
            FilterType.Grayscale -> ColorMatrix().apply { setSaturation(0f) }
            FilterType.Sepia -> createSepiaMatrix()

            FilterType.Vintage -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setSaturation(0.85f) })
                postConcat(ColorMatrix().apply { setScale(1.08f, 1.02f, 0.92f, 1f) })
                postConcat(createContrastTranslateMatrix(1.05f, 6f))
            }

            FilterType.Matte -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setSaturation(0.9f) })
                postConcat(createContrastTranslateMatrix(0.92f, 18f))
            }

            FilterType.Vivid -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setSaturation(1.25f) })
                postConcat(createContrastTranslateMatrix(1.12f, 4f))
            }

            FilterType.Cool -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setScale(0.96f, 1.02f, 1.10f, 1f) })
                postConcat(ColorMatrix().apply { setSaturation(1.05f) })
            }

            FilterType.Warm -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setScale(1.10f, 1.02f, 0.94f, 1f) })
                postConcat(ColorMatrix().apply { setSaturation(1.05f) })
            }

            FilterType.Noir -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setSaturation(0f) })
                postConcat(createContrastTranslateMatrix(1.25f, 0f))
            }

            FilterType.Rose -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setScale(1.08f, 0.98f, 1.04f, 1f) })
                postConcat(createTranslateMatrix(10f, 0f, 6f))
                postConcat(ColorMatrix().apply { setSaturation(1.06f) })
            }

            FilterType.Ocean -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setScale(0.96f, 1.06f, 1.12f, 1f) })
                postConcat(createTranslateMatrix(0f, 2f, 6f))
                postConcat(ColorMatrix().apply { setSaturation(1.08f) })
            }

            FilterType.Sunset -> ColorMatrix().apply {
                postConcat(ColorMatrix().apply { setScale(1.14f, 1.02f, 0.90f, 1f) })
                postConcat(createTranslateMatrix(14f, 2f, 0f))
                postConcat(ColorMatrix().apply { setSaturation(1.1f) })
                postConcat(createContrastTranslateMatrix(1.05f, 2f))
            }
        }
    }

    private fun applyVignette(source: Bitmap, vignette: Float): Bitmap {
        val strength = vignette.coerceIn(0f, 1f)
        if (strength == 0f) return source

        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(source, 0f, 0f, null)

        val cx = source.width / 2f
        val cy = source.height / 2f
        val radius = kotlin.math.hypot(cx.toDouble(), cy.toDouble()).toFloat()

        val edgeAlpha = (strength * 200f).roundToInt().coerceIn(0, 255)
        val shader = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                0x00000000,
                (edgeAlpha shl 24),
            ),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP,
        )

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.drawRect(0f, 0f, source.width.toFloat(), source.height.toFloat(), paint)
        return out
    }

    private fun applySharpen(source: Bitmap, sharpen: Float): Bitmap {
        val normalized = sharpen.coerceIn(0f, 1f)
        // Make the effect more visible: map slider [0,1] -> strength [0,2]
        val strength = normalized * 2f
        if (strength < 0.001f) return source

        val width = source.width
        val height = source.height
        if (width < 3 || height < 3) return source

        val inPixels = IntArray(width * height)
        source.getPixels(inPixels, 0, width, 0, 0, width, height)

        val outPixels = IntArray(width * height)
        inPixels.copyInto(outPixels)

        val s = strength
        val center = 1f + 4f * s
        val side = -s

        fun clampChannel(value: Int): Int = value.coerceIn(0, 255)

        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val i = row + x
                val c = inPixels[i]
                val l = inPixels[i - 1]
                val r = inPixels[i + 1]
                val u = inPixels[i - width]
                val d = inPixels[i + width]

                val a = (c ushr 24) and 0xFF

                val cr = (c ushr 16) and 0xFF
                val cg = (c ushr 8) and 0xFF
                val cb = c and 0xFF

                val lr = (l ushr 16) and 0xFF
                val lg = (l ushr 8) and 0xFF
                val lb = l and 0xFF

                val rr = (r ushr 16) and 0xFF
                val rg = (r ushr 8) and 0xFF
                val rb = r and 0xFF

                val ur = (u ushr 16) and 0xFF
                val ug = (u ushr 8) and 0xFF
                val ub = u and 0xFF

                val dr = (d ushr 16) and 0xFF
                val dg = (d ushr 8) and 0xFF
                val db = d and 0xFF

                val outR = (center * cr + side * (lr + rr + ur + dr)).roundToInt()
                val outG = (center * cg + side * (lg + rg + ug + dg)).roundToInt()
                val outB = (center * cb + side * (lb + rb + ub + db)).roundToInt()

                outPixels[i] = (a shl 24) or
                    (clampChannel(outR) shl 16) or
                    (clampChannel(outG) shl 8) or
                    clampChannel(outB)
            }
        }

        return Bitmap.createBitmap(outPixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun rotateQuarterTurns(source: Bitmap, rotationQuarterTurns: Int): Bitmap {
        val turns = ((rotationQuarterTurns % 4) + 4) % 4
        if (turns == 0) return source

        val degrees = (turns * 90).toFloat()
        val matrix = Matrix().apply { postRotate(degrees) }

        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun cropCenterToAspect(source: Bitmap, cropAspectRatio: Float?): Bitmap {
        if (cropAspectRatio == null) return source
        if (cropAspectRatio <= 0f) return source

        val targetRatio = cropAspectRatio
        val width = source.width
        val height = source.height

        val currentRatio = width.toFloat() / height.toFloat()
        if (abs(currentRatio - targetRatio) < 0.0001f) return source

        val (cropWidth, cropHeight) = if (currentRatio > targetRatio) {
            // too wide
            val newWidth = (height * targetRatio).roundToInt().coerceIn(1, width)
            newWidth to height
        } else {
            // too tall
            val newHeight = (width / targetRatio).roundToInt().coerceIn(1, height)
            width to newHeight
        }

        val left = ((width - cropWidth) / 2).coerceAtLeast(0)
        val top = ((height - cropHeight) / 2).coerceAtLeast(0)

        return Bitmap.createBitmap(source, left, top, cropWidth, cropHeight)
    }
}
