package com.yavuztech.vividstudio.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min
import javax.inject.Inject

class CollageComposer @Inject constructor() {
    enum class Layout {
        Grid2x2,
        Grid2x2Center,
        Row1x2,
        Column2x1,
        Row1x3,
        Column3x1,
    }

    fun compose(sourceBitmaps: List<Bitmap>, layout: Layout): Bitmap {
        require(sourceBitmaps.isNotEmpty()) { "No bitmaps" }

        val maxCells = when (layout) {
            Layout.Grid2x2 -> 4
            Layout.Grid2x2Center -> 5
            Layout.Row1x2 -> 2
            Layout.Column2x1 -> 2
            Layout.Row1x3 -> 3
            Layout.Column3x1 -> 3
        }

        val safeBitmaps = sourceBitmaps.take(maxCells)

        val columns = when (layout) {
            Layout.Grid2x2 -> 2
            Layout.Grid2x2Center -> 2
            Layout.Row1x2 -> 2
            Layout.Column2x1 -> 1
            Layout.Row1x3 -> max(1, safeBitmaps.size)
            Layout.Column3x1 -> 1
        }

        val rows = when (layout) {
            Layout.Grid2x2 -> 2
            Layout.Grid2x2Center -> 2
            Layout.Row1x2 -> 1
            Layout.Column2x1 -> 2
            Layout.Row1x3 -> 1
            Layout.Column3x1 -> max(1, safeBitmaps.size)
        }

        val cellWidth: Int
        val cellHeight: Int

        if (layout == Layout.Grid2x2 || layout == Layout.Grid2x2Center) {
            val cellSize = safeBitmaps.maxOf { min(it.width, it.height) }.coerceAtLeast(1)
            cellWidth = cellSize
            cellHeight = cellSize
        } else {
            cellWidth = safeBitmaps.maxOf { it.width }
            cellHeight = safeBitmaps.maxOf { it.height }
        }

        val outputWidth = max(1, cellWidth * columns)
        val outputHeight = max(1, cellHeight * rows)

        val output = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        if (layout == Layout.Grid2x2Center && safeBitmaps.size >= 5) {
            val base = safeBitmaps.take(4)
            val center = safeBitmaps[4]

            // Draw base 2x2
            base.forEachIndexed { index, bitmap ->
                val column = index % 2
                val row = index / 2
                val left = column * cellWidth
                val top = row * cellHeight
                val dest = Rect(left, top, left + cellWidth, top + cellHeight)
                canvas.drawCenterCrop(bitmap, dest, paint)
            }

            // Center overlay (square-ish) + frame
            val minCell = min(cellWidth, cellHeight)
            val overlaySize = (minCell * 0.82f).toInt().coerceAtLeast(1)
            val frameThickness = (overlaySize * 0.06f).toInt().coerceAtLeast(6)

            val centerX = outputWidth / 2
            val centerY = outputHeight / 2

            val overlayRect = Rect(
                centerX - overlaySize / 2,
                centerY - overlaySize / 2,
                centerX + overlaySize / 2,
                centerY + overlaySize / 2,
            )

            val frameRect = Rect(
                (overlayRect.left - frameThickness).coerceAtLeast(0),
                (overlayRect.top - frameThickness).coerceAtLeast(0),
                (overlayRect.right + frameThickness).coerceAtMost(outputWidth),
                (overlayRect.bottom + frameThickness).coerceAtMost(outputHeight),
            )

            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawRect(frameRect, framePaint)
            canvas.drawCenterCrop(center, overlayRect, paint)

            return output
        }

        if (layout == Layout.Grid2x2 && safeBitmaps.size == 3) {
            val first = safeBitmaps[0]
            val second = safeBitmaps[1]
            val third = safeBitmaps[2]

            val topLeft = Rect(0, 0, cellWidth, cellHeight)
            val topRight = Rect(cellWidth, 0, cellWidth * 2, cellHeight)
            val bottomFull = Rect(0, cellHeight, cellWidth * 2, cellHeight * 2)

            canvas.drawCenterCrop(first, topLeft, paint)
            canvas.drawCenterCrop(second, topRight, paint)
            // bottom is a 2x1 cell, so keep existing stretch-fit behavior for now
            canvas.drawBitmap(third, null, bottomFull, paint)

            return output
        }

        safeBitmaps.forEachIndexed { index, bitmap ->
            val column = when (layout) {
                Layout.Grid2x2 -> index % 2
                Layout.Grid2x2Center -> index % 2
                Layout.Row1x2 -> index
                Layout.Column2x1 -> 0
                Layout.Row1x3 -> index
                Layout.Column3x1 -> 0
            }

            val row = when (layout) {
                Layout.Grid2x2 -> index / 2
                Layout.Grid2x2Center -> index / 2
                Layout.Row1x2 -> 0
                Layout.Column2x1 -> index
                Layout.Row1x3 -> 0
                Layout.Column3x1 -> index
            }

            val left = column * cellWidth
            val top = row * cellHeight

            val dest = Rect(left, top, left + cellWidth, top + cellHeight)

            if (layout == Layout.Grid2x2 || layout == Layout.Grid2x2Center) {
                canvas.drawCenterCrop(bitmap, dest, paint)
            } else {
                canvas.drawBitmap(bitmap, null, dest, paint)
            }
        }

        return output
    }

    private fun Canvas.drawCenterCrop(bitmap: Bitmap, dest: Rect, paint: Paint) {
        val destW = dest.width().coerceAtLeast(1)
        val destH = dest.height().coerceAtLeast(1)

        val srcW = bitmap.width.coerceAtLeast(1)
        val srcH = bitmap.height.coerceAtLeast(1)

        val destRatio = destW.toFloat() / destH
        val srcRatio = srcW.toFloat() / srcH

        val srcRect = if (srcRatio > destRatio) {
            // Source is wider: crop left/right
            val newW = (srcH * destRatio).toInt().coerceAtMost(srcW)
            val left = ((srcW - newW) / 2).coerceAtLeast(0)
            Rect(left, 0, (left + newW).coerceAtMost(srcW), srcH)
        } else {
            // Source is taller: crop top/bottom
            val newH = (srcW / destRatio).toInt().coerceAtMost(srcH)
            val top = ((srcH - newH) / 2).coerceAtLeast(0)
            Rect(0, top, srcW, (top + newH).coerceAtMost(srcH))
        }

        drawBitmap(bitmap, srcRect, dest, paint)
    }
}
