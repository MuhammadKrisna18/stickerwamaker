package com.krisna.stickerwamaker.editor.crop

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.roundToInt

data class CropTransform(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
)

data class CropRect(
    val left: Float,
    val top: Float,
    val size: Float
)

object SquareCropper {

    const val MIN_SCALE = 1f
    const val MAX_SCALE = 5f
    private const val MAX_OUTPUT_SIZE_PX = 1024

    fun computeBaseScale(imageWidth: Int, imageHeight: Int, viewportSize: Float): Float {
        if (imageWidth <= 0 || imageHeight <= 0 || viewportSize <= 0f) return 1f
        return max(viewportSize / imageWidth.toFloat(), viewportSize / imageHeight.toFloat())
    }

    fun clampTransform(
        transform: CropTransform,
        imageWidth: Int,
        imageHeight: Int,
        viewportSize: Float
    ): CropTransform {
        if (imageWidth <= 0 || imageHeight <= 0 || viewportSize <= 0f) {
            return CropTransform()
        }
        val clampedScale = transform.scale.coerceIn(MIN_SCALE, MAX_SCALE)
        val baseScale = computeBaseScale(imageWidth, imageHeight, viewportSize)
        val totalScale = baseScale * clampedScale

        val displayedWidth = imageWidth * totalScale
        val displayedHeight = imageHeight * totalScale

        val maxOffsetX = max(0f, (displayedWidth - viewportSize) / 2f)
        val maxOffsetY = max(0f, (displayedHeight - viewportSize) / 2f)

        return CropTransform(
            scale = clampedScale,
            offsetX = transform.offsetX.coerceIn(-maxOffsetX, maxOffsetX),
            offsetY = transform.offsetY.coerceIn(-maxOffsetY, maxOffsetY)
        )
    }

    fun calculateCropRect(
        imageWidth: Int,
        imageHeight: Int,
        viewportSize: Float,
        transform: CropTransform
    ): CropRect {
        if (imageWidth <= 0 || imageHeight <= 0 || viewportSize <= 0f) {
            val fallbackSize = minOf(imageWidth, imageHeight).coerceAtLeast(1).toFloat()
            return CropRect(0f, 0f, fallbackSize)
        }

        val clamped = clampTransform(transform, imageWidth, imageHeight, viewportSize)
        val baseScale = computeBaseScale(imageWidth, imageHeight, viewportSize)
        val totalScale = baseScale * clamped.scale

        val cropSize = (viewportSize / totalScale).coerceAtMost(minOf(imageWidth, imageHeight).toFloat())
        val rawLeft = (-viewportSize / 2f - clamped.offsetX) / totalScale + imageWidth / 2f
        val rawTop = (-viewportSize / 2f - clamped.offsetY) / totalScale + imageHeight / 2f

        val maxLeft = max(0f, imageWidth - cropSize)
        val maxTop = max(0f, imageHeight - cropSize)

        return CropRect(
            left = rawLeft.coerceIn(0f, maxLeft),
            top = rawTop.coerceIn(0f, maxTop),
            size = cropSize
        )
    }

    fun cropToSquare(
        source: Bitmap,
        viewportSize: Float,
        transform: CropTransform
    ): Bitmap {
        val rect = calculateCropRect(source.width, source.height, viewportSize, transform)
        val srcLeft = rect.left.roundToInt().coerceIn(0, (source.width - 1).coerceAtLeast(0))
        val srcTop = rect.top.roundToInt().coerceIn(0, (source.height - 1).coerceAtLeast(0))
        val srcSize = rect.size.roundToInt()
            .coerceAtLeast(1)
            .coerceAtMost(minOf(source.width - srcLeft, source.height - srcTop).coerceAtLeast(1))

        val outputSize = srcSize.coerceAtMost(MAX_OUTPUT_SIZE_PX)
        val output = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val srcRect = Rect(srcLeft, srcTop, srcLeft + srcSize, srcTop + srcSize)
        val dstRect = RectF(0f, 0f, outputSize.toFloat(), outputSize.toFloat())
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return output
    }
}
